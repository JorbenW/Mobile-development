package edu.ap.savebite.ui.discover

import android.graphics.Bitmap
import android.util.Log
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import edu.ap.savebite.R
import edu.ap.savebite.SaveBiteApplication
import edu.ap.savebite.data.BagRepository
import edu.ap.savebite.data.GeocodingRepository
import edu.ap.savebite.data.LocationRepository
import edu.ap.savebite.data.model.Bag
import edu.ap.savebite.data.model.StoreCategory
import edu.ap.savebite.ui.authErrorMessage
import edu.ap.savebite.util.PhotoConverter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.osmdroid.util.GeoPoint
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** One bag in the Ontdekken list, ready to show (K3). */
data class DiscoverItem(
    val id: String,
    val storeName: String,
    val title: String,
    val photo: Bitmap?,
    /** e.g. "€ 3,50" */
    val price: String,
    /** e.g. "€ 12,00", shown struck through */
    val originalValue: String,
    /** e.g. "17:00–18:00" */
    val pickupWindow: String,
    val quantityLeft: Int,
    /** e.g. "1,2" (km) */
    val distance: String,
)

/** What the customer filters on (K6); null means no limit. */
data class DiscoverFilters(
    val maxDistanceKm: Int? = null,
    val category: StoreCategory? = null,
)

data class DiscoverUiState(
    /** "Pakketten in de buurt van {gemeente}" (K2); null while unknown. */
    val municipality: String? = null,
    /** Sorted on distance, nearest first, and only those that match [filters]. */
    val bags: List<DiscoverItem> = emptyList(),
    val filters: DiscoverFilters = DiscoverFilters(),
    /** True when there are bags, but none that match [filters]. */
    val noMatch: Boolean = false,
    /** True until the first list arrived (G3). */
    val isLoading: Boolean = true,
    /** No internet or loading failed (G1). An empty list without error is not an error. */
    @StringRes val errorMessage: Int? = null,
)

/**
 * Ontdekken (K2, K3, K5, K6): available bags near the chosen location, sorted on distance, realtime.
 * Filtering and sorting happen here, not in Firestore (ADR 0005), like MapViewModel.
 */
class DiscoverViewModel(
    private val bagRepository: BagRepository,
    private val locationRepository: LocationRepository,
    private val geocodingRepository: GeocodingRepository,
    private val photoConverter: PhotoConverter,
) : ViewModel() {
    private val _uiState = MutableStateFlow(DiscoverUiState())
    val uiState: StateFlow<DiscoverUiState> = _uiState.asStateFlow()

    /**
     * Decoded photos per bag, so a new snapshot (e.g. one reservation less)
     * does not decode every photo again. The Base64 text tells if the photo changed.
     */
    private val photoCache = mutableMapOf<String, Pair<String, Bitmap?>>()

    private val filters = MutableStateFlow(DiscoverFilters())

    /** Where the customer searches from: the chosen location (K1), or Antwerp until K1 is done. */
    private val searchLocation = locationRepository.chosenLocation.map { it ?: ANTWERP }

    init {
        observeBags()
        observeMunicipality()
    }

    private fun observeBags() {
        viewModelScope.launch {
            combine(
                bagRepository.observeAvailableBagsWithSource(),
                searchLocation,
                // Firestore sends nothing when a pickup window ends, so check the time every minute
                everyMinute(),
                filters
            ) { (bags, fromCache), location, now, filters ->
                val available = withDistance(bags, location, now)
                val matching = available.filter { (bag, meters) -> filters.matches(bag, meters) }
                DiscoverUiState(
                    bags = toItems(matching),
                    filters = filters,
                    noMatch = available.isNotEmpty() && matching.isEmpty(),
                    isLoading = false,
                    // Nothing in the offline cache: no internet, not "no bags" (G1)
                    errorMessage = if (bags.isEmpty() && fromCache) R.string.error_no_internet else null
                )
            }
                .catch { e ->
                    Log.w(TAG, "Loading the bags failed", e)
                    val message = if (e is Exception) authErrorMessage(e, R.string.error_discover_load_failed)
                    else R.string.error_discover_load_failed
                    _uiState.update { it.copy(isLoading = false, errorMessage = message) }
                }
                // The municipality comes from its own coroutine, so keep it
                .collect { new -> _uiState.update { new.copy(municipality = it.municipality) } }
        }
    }

    fun onMaxDistanceChange(km: Int?) = filters.update { it.copy(maxDistanceKm = km) }

    fun onCategoryChange(category: StoreCategory?) = filters.update { it.copy(category = category) }

    fun clearFilters() = filters.update { DiscoverFilters() }

    private fun DiscoverFilters.matches(bag: Bag, meters: Double): Boolean =
        (maxDistanceKm == null || meters <= maxDistanceKm * 1000) &&
            (category == null || StoreCategory.fromValue(bag.category) == category)

    /** The municipality of the search location, again only when the location changes (K2). */
    private fun observeMunicipality() {
        viewModelScope.launch {
            searchLocation.distinctUntilChanged().collectLatest { location ->
                val municipality = try {
                    geocodingRepository.municipality(location.latitude, location.longitude)
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    // Without the municipality the title is simply "Pakketten in de buurt"
                    Log.w(TAG, "Finding the municipality failed", e)
                    null
                }
                _uiState.update { it.copy(municipality = municipality) }
            }
        }
    }

    /** Only bags whose pickup window is not over (ADR 0005), with their distance in meters, nearest first. */
    private fun withDistance(bags: List<Bag>, location: GeoPoint, now: Date): List<Pair<Bag, Double>> =
        bags
            .filter { it.location != null && it.pickupEnd?.toDate()?.after(now) != false }
            // bag.location is a Firestore GeoPoint: make it an OSMDroid GeoPoint for distanceToAsDouble
            .map { it to GeoPoint(it.location!!.latitude, it.location.longitude).distanceToAsDouble(location) }
            .sortedBy { (_, meters) -> meters }

    private suspend fun toItems(bags: List<Pair<Bag, Double>>): List<DiscoverItem> =
        bags.map { (bag, meters) ->
            DiscoverItem(
                id = bag.id,
                storeName = bag.storeName,
                title = bag.title,
                photo = photoFor(bag),
                price = euro.format(bag.price),
                originalValue = euro.format(bag.originalValue),
                pickupWindow = listOfNotNull(bag.pickupStart, bag.pickupEnd)
                    .joinToString("–") { timeFormat.format(it.toDate()) },
                quantityLeft = bag.quantityLeft,
                distance = String.format(BELGIUM, "%.1f", meters / 1000),
            )
        }

    /** Decodes on Dispatchers.Default (in PhotoConverter), not in the composable. */
    private suspend fun photoFor(bag: Bag): Bitmap? {
        photoCache[bag.id]?.let { (base64, bitmap) -> if (base64 == bag.photoBase64) return bitmap }
        val bitmap = photoConverter.fromBase64(bag.photoBase64)
        photoCache[bag.id] = bag.photoBase64 to bitmap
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
        private const val TAG = "DiscoverViewModel"

        /** The distances to choose from (K6). */
        val DISTANCES_KM = listOf(1, 5, 10)

        /** Fallback until the customer chose a location (K1): the Groenplaats in Antwerp. */
        private val ANTWERP = GeoPoint(51.2194, 4.4025)

        private val BELGIUM = Locale.forLanguageTag("nl-BE")
        private val euro = NumberFormat.getCurrencyInstance(BELGIUM)
        private val timeFormat = SimpleDateFormat("HH:mm", BELGIUM)

        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as SaveBiteApplication).container
                DiscoverViewModel(
                    container.bagRepository,
                    container.locationRepository,
                    container.geocodingRepository,
                    container.photoConverter
                )
            }
        }
    }
}
