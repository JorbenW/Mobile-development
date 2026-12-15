package edu.ap.savebite.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import org.osmdroid.util.GeoPoint

/**
 * The current location of the device, for the ViewModels (analysis §4: FusedLocationProviderClient).
 * Used by Mijn winkel now, and by the customer screens (K1) later.
 */
class LocationRepository(context: Context, private val settingsRepository: SettingsRepository) {
    private val appContext = context.applicationContext
    private val client = LocationServices.getFusedLocationProviderClient(appContext)

    /**
     * Where the customer searches from (K1): the device location, or a pin they placed when they
     * refused the permission. Null until one of the two is set. Discover and Map both read it.
     * Starts with the place the customer chose an earlier time, see [chooseAndRemember].
     */
    val chosenLocation = MutableStateFlow<GeoPoint?>(null)

    init {
        // Lives as long as the app, like this repository
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            // compareAndSet: never overwrite a location that was chosen in the meantime
            settingsRepository.searchLocation()?.let { chosenLocation.compareAndSet(null, it) }
        }
    }

    /**
     * A place the customer chose on purpose (a pin or an address): also used after a restart of the app.
     * The device location of Kaart is not kept, because the customer may be somewhere else next time.
     */
    suspend fun chooseAndRemember(location: GeoPoint) {
        chosenLocation.value = location
        settingsRepository.setSearchLocation(location)
    }

    /** True when the user allowed at least the approximate location. */
    fun hasPermission(): Boolean =
        listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION).any {
            ContextCompat.checkSelfPermission(appContext, it) == PackageManager.PERMISSION_GRANTED
        }

    /**
     * Asks the device for a fresh location; falls back on the last known one.
     * Returns null without permission, or when the location of the device is turned off.
     */
    @SuppressLint("MissingPermission") // checked by hasPermission()
    suspend fun currentLocation(): Location? {
        if (!hasPermission()) return null
        val cancellation = CancellationTokenSource()
        return try {
            client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cancellation.token).await()
                ?: client.lastLocation.await()
        } finally {
            cancellation.cancel()
        }
    }
}
