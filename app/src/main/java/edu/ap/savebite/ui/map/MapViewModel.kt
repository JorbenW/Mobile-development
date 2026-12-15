package edu.ap.savebite.ui.map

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
import edu.ap.savebite.data.LocationRepository
import edu.ap.savebite.data.model.Bag
import edu.ap.savebite.data.model.StoreCategory
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.osmdroid.util.GeoPoint
import java.text.NumberFormat
import java.util.Date
import java.util.Locale

/** An available bag of a store, to choose from in the store card. */
data class StoreBag(
    val id: String,
    val title: String,
    /** e.g. "€ 3,50" */
    val price: String,
)

/** One marker on the map: a store with at least one available bag. */
data class StoreMarker(
    val storeId: String,
    val storeName: String,
    /** Decides the icon of the marker (X2). */
    val category: StoreCategory,
    val position: GeoPoint,
    val bags: List<StoreBag>,
)

data class MapUiState(
    /** The chosen location (K1); null means Kaart shows the location screen first. */
    val location: GeoPoint? = null,
    val stores: List<StoreMarker> = emptyList(),
    val isLoading: Boolean = true,
    @StringRes val errorMessage: Int? = null,
)

/** Kaart (K4): the chosen location and one marker per store with available bags, realtime (K5). */
class MapViewModel(
    locationRepository: LocationRepository,
    private val bagRepository: BagRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(MapUiState())
    val uiState: StateFlow<MapUiState> = _uiState.asStateFlow()

    /** The last list from Firestore, filtered again every minute for pickup windows that end. */
    private var lastBags: List<Bag> = emptyList()

    init {
        viewModelScope.launch {
            locationRepository.chosenLocation.collect { location -> _uiState.update { it.copy(location = location) } }
        }
        observeBags()
    }

    private fun observeBags() {
        viewModelScope.launch {
            bagRepository.observeAvailableBagsWithSource()
                .catch { e ->
                    Log.w(TAG, "Loading the bags failed", e)
                    _uiState.update { it.copy(isLoading = false, errorMessage = R.string.error_map_load_failed) }
                }
                // Same flow as Ontdekken: a sold-out bag disappears here without reloading (K5)
                .collect { (bags, fromCache) ->
                    lastBags = bags
                    // Nothing in the offline cache: no internet, not "no bags" (G1)
                    val error = if (bags.isEmpty() && fromCache) R.string.error_no_internet else null
                    _uiState.update { it.copy(stores = toMarkers(bags), isLoading = false, errorMessage = error) }
                }
        }
        // Firestore sends nothing when a pickup window ends, so check the time ourselves
        viewModelScope.launch {
            while (true) {
                delay(60_000)
                _uiState.update { it.copy(stores = toMarkers(lastBags)) }
            }
        }
    }

    /** Only bags whose pickup window is not over (ADR 0005), one marker per store. */
    private fun toMarkers(bags: List<Bag>): List<StoreMarker> {
        val now = Date()
        return bags
            .filter { it.location != null && it.pickupEnd?.toDate()?.after(now) != false }
            .groupBy { it.storeId }
            .map { (storeId, storeBags) ->
                val bag = storeBags.first()
                StoreMarker(
                    storeId = storeId,
                    storeName = bag.storeName,
                    category = StoreCategory.fromValue(bag.category),
                    position = GeoPoint(bag.location!!.latitude, bag.location.longitude),
                    bags = storeBags.map { StoreBag(it.id, it.title, euro.format(it.price)) }
                )
            }
    }

    companion object {
        private const val TAG = "MapViewModel"

        private val euro = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("nl-BE"))

        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as SaveBiteApplication).container
                MapViewModel(container.locationRepository, container.bagRepository)
            }
        }
    }
}
