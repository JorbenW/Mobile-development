package edu.ap.savebite.ui.detail

import android.graphics.Bitmap
import android.util.Log
import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.google.firebase.Timestamp
import edu.ap.savebite.R
import edu.ap.savebite.SaveBiteApplication
import edu.ap.savebite.data.AuthRepository
import edu.ap.savebite.data.BagNotAvailableException
import edu.ap.savebite.data.BagRepository
import edu.ap.savebite.data.FavoriteRepository
import edu.ap.savebite.data.NotEnoughLeftException
import edu.ap.savebite.data.ReservationRepository
import edu.ap.savebite.data.StoreRepository
import edu.ap.savebite.data.model.Bag
import edu.ap.savebite.ui.authErrorMessage
import edu.ap.savebite.util.PhotoConverter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** The bag of the detail screen, ready to show (K7). */
data class BagDetail(
    val storeId: String,
    val storeName: String,
    val title: String,
    val description: String,
    val photo: Bitmap?,
    /** e.g. "€ 3,50" */
    val price: String,
    /** e.g. "€ 12,00", shown struck through */
    val originalValue: String,
    /** e.g. "17:00–18:00" */
    val pickupWindow: String,
    val quantityLeft: Int,
    /** Place of the store on the small map; null when the bag has no location. */
    val storeLat: Double?,
    val storeLon: Double?,
)

data class BagDetailUiState(
    /** Null while loading, or when loading failed. */
    val bag: BagDetail? = null,
    /** "Meir 1, 2000 Antwerpen"; null until the store is loaded. */
    val address: String? = null,
    /** True when the store could not be loaded; the rest of the screen still works (G1). */
    val addressFailed: Boolean = false,
    /** The store is saved with the heart (K12). */
    val isFavorite: Boolean = false,
    /** Why the bag cannot be reserved (any more): offline, pickup over or sold out. */
    @StringRes val unavailableMessage: Int? = null,
    val isLoading: Boolean = true,
    @StringRes val errorMessage: Int? = null,
    /** How many the customer wants, from 1 to what is left (K8). */
    val quantity: Int = 1,
    /** Price of [quantity] bags, e.g. "€ 7,00". */
    val totalPrice: String = "",
    val isReserving: Boolean = false,
    /** Reserving failed, e.g. somebody else was faster. */
    @StringRes val reserveError: Int? = null,
    /** Set after a successful reservation; the screen then shows the pickup code (K9). */
    val confirmation: Confirmation? = null,
)

/** What the customer sees after reserving (K9). A copy, so a later change of the bag does not change it. */
data class Confirmation(
    val pickupCode: String,
    val bagTitle: String,
    val storeName: String,
    val pickupWindow: String,
    val quantity: Int,
    val totalPrice: String,
)

/** Pakketdetail (K7): one bag with its store, realtime, and reserving it (K8, K9). */
class BagDetailViewModel(
    savedStateHandle: SavedStateHandle,
    private val authRepository: AuthRepository,
    private val reservationRepository: ReservationRepository,
    private val bagRepository: BagRepository,
    private val storeRepository: StoreRepository,
    private val favoriteRepository: FavoriteRepository,
    private val photoConverter: PhotoConverter,
) : ViewModel() {
    /** From the route "BagDetail?bagId=…". */
    private val bagId: String = checkNotNull(savedStateHandle[BAG_ID])

    private val _uiState = MutableStateFlow(BagDetailUiState())
    val uiState: StateFlow<BagDetailUiState> = _uiState.asStateFlow()

    /** Price of one bag, to calculate the total. */
    private var unitPrice = 0.0

    /** The decoded photo with its Base64 text, so a new quantityLeft does not decode it again. */
    private var decodedPhoto: Pair<String, Bitmap?>? = null

    /** The store is loaded once: only the bag changes while the customer is looking. */
    private var addressRequested = false

    init {
        viewModelScope.launch {
            // Firestore sends nothing when a pickup window ends, so check the time every minute
            combine(bagRepository.observeBagWithSource(bagId), everyMinute()) { (bag, fromCache), now ->
                Triple(bag, fromCache, now)
            }
                .catch { e ->
                    Log.w(TAG, "Loading the bag failed", e)
                    val message = if (e is Exception) authErrorMessage(e, R.string.error_bag_load_failed)
                    else R.string.error_bag_load_failed
                    _uiState.update { it.copy(isLoading = false, errorMessage = message) }
                }
                .collect { (bag, fromCache, now) -> showBag(bag, fromCache, now) }
        }
    }

    private suspend fun showBag(bag: Bag?, fromCache: Boolean, now: Date) {
        if (bag == null) {
            // Not in the offline cache: no internet, not "does not exist" (G1)
            val error = if (fromCache) R.string.error_no_internet else R.string.error_bag_load_failed
            _uiState.update { it.copy(bag = null, isLoading = false, errorMessage = error) }
            return
        }
        val detail = toDetail(bag)
        unitPrice = bag.price
        _uiState.update {
            // Somebody else reserved: never keep a quantity higher than what is left
            val quantity = it.quantity.coerceIn(1, bag.quantityLeft.coerceAtLeast(1))
            it.copy(
                bag = detail,
                quantity = quantity,
                totalPrice = totalPrice(quantity),
                unavailableMessage = unavailableMessage(bag, now),
                isLoading = false,
                errorMessage = null
            )
        }
        if (!addressRequested) {
            addressRequested = true
            loadAddress(bag.storeId)
            observeFavorite(bag.storeId)
        }
    }

    fun onQuantityChange(quantity: Int) = _uiState.update {
        val left = it.bag?.quantityLeft ?: 1
        val newQuantity = quantity.coerceIn(1, left.coerceAtLeast(1))
        it.copy(quantity = newQuantity, totalPrice = totalPrice(newQuantity), reserveError = null)
    }

    /** Reserves the chosen quantity (K8) and shows the pickup code (K9). */
    fun reserve() {
        val state = _uiState.value
        if (state.bag == null) return
        // A double tap must not reserve twice
        if (state.isReserving || state.confirmation != null) return
        val uid = authRepository.currentUid
        if (uid == null) {
            _uiState.update { it.copy(reserveError = R.string.error_reserve_failed) }
            return
        }
        _uiState.update { it.copy(isReserving = true, reserveError = null) }
        viewModelScope.launch {
            try {
                val reservation = reservationRepository.reserve(bagId, uid, state.quantity)
                val confirmation = Confirmation(
                    pickupCode = reservation.pickupCode,
                    bagTitle = reservation.bagTitle,
                    storeName = reservation.storeName,
                    pickupWindow = pickupWindow(reservation.pickupStart, reservation.pickupEnd),
                    quantity = reservation.quantity,
                    totalPrice = state.totalPrice,
                )
                _uiState.update { it.copy(isReserving = false, confirmation = confirmation) }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.w(TAG, "Reserving failed", e)
                _uiState.update { it.copy(isReserving = false, reserveError = reserveErrorMessage(e)) }
            }
        }
    }

    /** Firestore can wrap an exception from inside the transaction, so look at the cause too. */
    @StringRes
    private fun reserveErrorMessage(e: Exception): Int {
        val causes = listOf(e, e.cause)
        return when {
            causes.any { it is NotEnoughLeftException } -> R.string.error_reserve_not_enough
            causes.any { it is BagNotAvailableException } -> R.string.error_reserve_not_available
            else -> authErrorMessage(e, R.string.error_reserve_failed)
        }
    }

    private fun totalPrice(quantity: Int): String = euro.format(unitPrice * quantity)

    /** The address is not copied into the bag, so it comes from the store. */
    private fun loadAddress(storeId: String) {
        viewModelScope.launch {
            val store = try {
                storeRepository.getStore(storeId)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.w(TAG, "Loading the store failed", e)
                null
            }
            val address = store?.let { "${it.address}, ${it.postalCode} ${it.city}" }
            _uiState.update { it.copy(address = address, addressFailed = address == null) }
        }
    }

    private fun observeFavorite(storeId: String) {
        viewModelScope.launch {
            favoriteRepository.observeIsFavorite(storeId).collect { isFavorite ->
                _uiState.update { it.copy(isFavorite = isFavorite) }
            }
        }
    }

    /** Saves or removes the store (K12); the heart changes when Room sends the new value. */
    fun toggleFavorite() {
        val state = _uiState.value
        val bag = state.bag ?: return
        viewModelScope.launch {
            if (state.isFavorite) favoriteRepository.remove(bag.storeId)
            else favoriteRepository.add(bag.storeId, bag.storeName, state.address.orEmpty())
        }
    }

    @StringRes
    private fun unavailableMessage(bag: Bag, now: Date): Int? = when {
        !bag.active -> R.string.detail_offline
        bag.pickupEnd?.toDate()?.after(now) != true -> R.string.detail_pickup_over
        bag.quantityLeft <= 0 -> R.string.detail_sold_out
        else -> null
    }

    private suspend fun toDetail(bag: Bag) = BagDetail(
        storeId = bag.storeId,
        storeName = bag.storeName,
        title = bag.title,
        description = bag.description,
        photo = photoFor(bag),
        price = euro.format(bag.price),
        originalValue = euro.format(bag.originalValue),
        pickupWindow = pickupWindow(bag.pickupStart, bag.pickupEnd),
        quantityLeft = bag.quantityLeft,
        storeLat = bag.location?.latitude,
        storeLon = bag.location?.longitude,
    )

    /** e.g. "17:00–18:00" */
    private fun pickupWindow(start: Timestamp?, end: Timestamp?): String =
        listOfNotNull(start, end).joinToString("–") { timeFormat.format(it.toDate()) }

    /** Decodes on Dispatchers.Default (in PhotoConverter), not in the composable. */
    private suspend fun photoFor(bag: Bag): Bitmap? {
        decodedPhoto?.let { (base64, bitmap) -> if (base64 == bag.photoBase64) return bitmap }
        val bitmap = photoConverter.fromBase64(bag.photoBase64)
        decodedPhoto = bag.photoBase64 to bitmap
        return bitmap
    }

    /** The current time now, and again every minute. */
    private fun everyMinute() = flow {
        while (true) {
            emit(Date())
            delay(60_000)
        }
    }

    companion object {
        private const val TAG = "BagDetailViewModel"
        const val BAG_ID = "bagId"

        private val BELGIUM = Locale.forLanguageTag("nl-BE")
        private val euro = NumberFormat.getCurrencyInstance(BELGIUM)
        private val timeFormat = SimpleDateFormat("HH:mm", BELGIUM)

        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as SaveBiteApplication).container
                BagDetailViewModel(
                    createSavedStateHandle(),
                    container.authRepository,
                    container.reservationRepository,
                    container.bagRepository,
                    container.storeRepository,
                    container.favoriteRepository,
                    container.photoConverter
                )
            }
        }
    }
}
