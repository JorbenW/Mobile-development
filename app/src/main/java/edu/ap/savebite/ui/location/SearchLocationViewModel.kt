package edu.ap.savebite.ui.location

import android.util.Log
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import edu.ap.savebite.R
import edu.ap.savebite.SaveBiteApplication
import edu.ap.savebite.data.GeocodingRepository
import edu.ap.savebite.data.LocationRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import org.osmdroid.util.GeoPoint
import retrofit2.HttpException
import java.io.IOException

data class SearchLocationUiState(
    /** Position of the pin; null when there is no pin yet. */
    val lat: Double? = null,
    val lon: Double? = null,
    /** Street + house number; may stay empty, a municipality alone is enough to search around. */
    val address: String = "",
    val postalCode: String = "",
    val city: String = "",
    /** The address was typed after the pin was set, so the pin is not on it yet. */
    val isAddressEdited: Boolean = false,
    @StringRes val cityError: Int? = null,
    val isLoading: Boolean = false,
    /** The address or the location could not be found. */
    @StringRes val message: Int? = null,
    /** True once the location is chosen; the screen then goes back. */
    val isChosen: Boolean = false,
)

/**
 * Change where the customer searches (K1), from Profiel. Works like Mijn winkel (H1, H2):
 * the pin fills in the address, and a typed address moves the pin.
 */
class SearchLocationViewModel(
    private val locationRepository: LocationRepository,
    private val geocodingRepository: GeocodingRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(SearchLocationUiState())
    val uiState: StateFlow<SearchLocationUiState> = _uiState.asStateFlow()

    /** The running lookup, cancelled when the pin moves again. */
    private var lookupJob: Job? = null

    init {
        // Start at the location of now, with its address
        locationRepository.chosenLocation.value?.let { onPinMoved(it.latitude, it.longitude) }
    }

    fun onAddressChange(address: String) =
        _uiState.update { it.copy(address = address, isAddressEdited = true, message = null) }

    fun onPostalCodeChange(postalCode: String) =
        _uiState.update { it.copy(postalCode = postalCode, isAddressEdited = true, message = null) }

    fun onCityChange(city: String) =
        _uiState.update { it.copy(city = city, isAddressEdited = true, cityError = null, message = null) }

    /** The pin was placed or released: look up the address. */
    fun onPinMoved(lat: Double, lon: Double) {
        _uiState.update {
            it.copy(
                lat = lat, lon = lon, isAddressEdited = false, cityError = null, isLoading = true, message = null
            )
        }
        startLookup(noInternet = R.string.error_address_no_internet, failed = R.string.error_address_failed) {
            val found = geocodingRepository.reverse(lat, lon)
            _uiState.update {
                it.copy(
                    address = found?.street.orEmpty(),
                    postalCode = found?.postcode.orEmpty(),
                    city = found?.city.orEmpty(),
                    isLoading = false,
                    message = if (found == null) R.string.search_location_no_address else null
                )
            }
        }
    }

    /** Puts the pin on the current location of the device. Only called once the permission is there. */
    fun onUseMyLocation() {
        _uiState.update { it.copy(isLoading = true, message = null) }
        lookupJob?.cancel()
        lookupJob = viewModelScope.launch {
            val location = try {
                withTimeout(LOCATION_TIMEOUT_MS) { locationRepository.currentLocation() }
            } catch (e: TimeoutCancellationException) {
                null
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.w(TAG, "Getting the location failed", e)
                null
            }
            if (location == null) {
                _uiState.update { it.copy(isLoading = false, message = R.string.error_location_unavailable) }
            } else {
                onPinMoved(location.latitude, location.longitude)
            }
        }
    }

    /** The customer typed an address: put the pin there. */
    fun onSearchAddress() = searchAddress(chooseWhenFound = false)

    /** Searches around the pin. A typed address is looked up first, so the old pin is never used by mistake. */
    fun onConfirm() {
        val state = _uiState.value
        if (state.isLoading) return
        if (state.isAddressEdited || state.lat == null || state.lon == null) {
            searchAddress(chooseWhenFound = true)
        } else {
            viewModelScope.launch { choose(state.lat, state.lon) }
        }
    }

    private fun searchAddress(chooseWhenFound: Boolean) {
        val state = _uiState.value
        if (state.city.isBlank()) {
            _uiState.update { it.copy(cityError = R.string.error_store_city_empty) }
            return
        }
        val query = listOf(state.address, "${state.postalCode} ${state.city}")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString(", ")

        _uiState.update { it.copy(isLoading = true, message = null) }
        startLookup(
            noInternet = R.string.error_address_search_no_internet, failed = R.string.error_address_search_failed
        ) {
            val found = geocodingRepository.search(query)
            if (found == null) {
                _uiState.update { it.copy(isLoading = false, message = R.string.address_search_not_found) }
            } else {
                // Street and municipality stay as the customer typed them
                _uiState.update {
                    it.copy(
                        lat = found.lat,
                        lon = found.lon,
                        postalCode = found.address?.postcode ?: it.postalCode,
                        isAddressEdited = false,
                        isLoading = false
                    )
                }
                if (chooseWhenFound) choose(found.lat, found.lon)
            }
        }
    }

    /** Runs one lookup at a time, with a message when it fails. */
    private fun startLookup(@StringRes noInternet: Int, @StringRes failed: Int, lookup: suspend () -> Unit) {
        lookupJob?.cancel()
        lookupJob = viewModelScope.launch {
            try {
                lookup()
            } catch (e: Exception) {
                // Cancelled because the pin moved again: the new lookup takes over
                if (e is CancellationException) throw e
                Log.w(TAG, "Looking up the address failed", e)
                val message = when (e) {
                    is HttpException -> R.string.error_address_server
                    is IOException -> noInternet
                    else -> failed
                }
                _uiState.update { it.copy(isLoading = false, message = message) }
            }
        }
    }

    /** Ontdekken and Kaart both follow this location. First save it, then close: closing stops this ViewModel. */
    private suspend fun choose(lat: Double, lon: Double) {
        locationRepository.chooseAndRemember(GeoPoint(lat, lon))
        _uiState.update { it.copy(isChosen = true) }
    }

    companion object {
        private const val TAG = "SearchLocationViewModel"
        private const val LOCATION_TIMEOUT_MS = 15_000L

        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as SaveBiteApplication).container
                SearchLocationViewModel(container.locationRepository, container.geocodingRepository)
            }
        }
    }
}
