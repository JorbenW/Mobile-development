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
import edu.ap.savebite.data.LocationRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.osmdroid.util.GeoPoint

data class LocationUiState(
    val isLoading: Boolean = false,
    @StringRes val errorMessage: Int? = null,
)

/**
 * K1: sets the chosen location of the customer, from the device (GPS) or from a pin.
 * The permission itself is asked by the screen; this only runs once it is known.
 */
class LocationViewModel(private val locationRepository: LocationRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(LocationUiState())
    val uiState: StateFlow<LocationUiState> = _uiState.asStateFlow()

    fun hasPermission(): Boolean = locationRepository.hasPermission()

    fun useDeviceLocation() {
        if (_uiState.value.isLoading) return
        _uiState.value = LocationUiState(isLoading = true)
        viewModelScope.launch {
            val location = try {
                locationRepository.currentLocation()
            } catch (e: Exception) {
                Log.w(TAG, "Getting the location failed", e)
                null
            }
            if (location == null) {
                // Location of the device turned off: the customer can still set a pin
                _uiState.value = LocationUiState(errorMessage = R.string.error_location_unavailable)
            } else {
                _uiState.value = LocationUiState()
                locationRepository.chosenLocation.value = GeoPoint(location.latitude, location.longitude)
            }
        }
    }

    fun usePin(lat: Double, lon: Double) {
        viewModelScope.launch { locationRepository.chooseAndRemember(GeoPoint(lat, lon)) }
    }

    companion object {
        private const val TAG = "LocationViewModel"

        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as SaveBiteApplication).container
                LocationViewModel(container.locationRepository)
            }
        }
    }
}
