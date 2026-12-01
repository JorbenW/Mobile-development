package edu.ap.savebite.data

import edu.ap.savebite.data.local.CachedAddress
import edu.ap.savebite.data.local.CachedAddressDao
import edu.ap.savebite.data.remote.NominatimService
import edu.ap.savebite.data.remote.SearchResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.Locale

/**
 * Geocoding with Nominatim. Coordinates → address goes first to the Room cache.
 * Network errors (IOException, HttpException) go up to the ViewModel, like in lab OSM.
 */
class GeocodingRepository(
    private val nominatim: NominatimService,
    private val cache: CachedAddressDao,
) {
    // Nominatim allows at most 1 request per second, for reverse and search together
    private val mutex = Mutex()
    private var lastRequestAt = 0L

    /**
     * Coordinates → address. Returns null when Nominatim finds no address at this place.
     * @param zoom 18 = building, street + number (H2); 10 = municipality (K2)
     */
    suspend fun reverse(lat: Double, lon: Double, zoom: Int = ZOOM_ADDRESS): CachedAddress? {
        // The zoom is part of the key: the same place gives another answer at zoom 10 than at 18
        val key = cacheKey(lat, lon, zoom)
        cache.get(key)?.let { return it }

        val result = throttled { nominatim.reverse(lat, lon, zoom) }
        if (result.error != null || result.displayName == null) return null

        val address = CachedAddress(
            key = key,
            displayName = result.displayName,
            road = result.address?.street,
            houseNumber = result.address?.houseNumber,
            postcode = result.address?.postcode,
            city = result.address?.municipality,
            fetchedAt = System.currentTimeMillis(),
        )
        cache.insert(address)
        return address
    }

    /**
     * The municipality at this place, for "Pakketten in de buurt van {gemeente}" (K2).
     * Uses zoom 10 and the same cache. Returns null when Nominatim finds no municipality.
     */
    suspend fun municipality(lat: Double, lon: Double): String? = reverse(lat, lon, ZOOM_MUNICIPALITY)?.city

    /** Address → coordinates, e.g. "Meir 1, 2000 Antwerpen". Returns null when nothing is found. */
    suspend fun search(address: String): SearchResult? =
        throttled { nominatim.search(address) }.firstOrNull()

    /** Waits until at least 1 second has passed since the previous request, then runs [request]. */
    private suspend fun <T> throttled(request: suspend () -> T): T = mutex.withLock {
        val wait = lastRequestAt + MIN_INTERVAL_MS - System.currentTimeMillis()
        if (wait > 0) delay(wait)
        try {
            request()
        } finally {
            lastRequestAt = System.currentTimeMillis()
        }
    }

    private companion object {
        const val MIN_INTERVAL_MS = 1_000L
        const val ZOOM_ADDRESS = 18
        const val ZOOM_MUNICIPALITY = 10

        /**
         * Latitude and longitude rounded to 4 decimals (about 10 m), plus the zoom: "51.2194,4.4025,z10".
         * Locale.US: a Belgian device would otherwise write a comma as decimal separator.
         * Keys from before the zoom (without ",z") are simply no longer read; the Room schema stays the same.
         */
        fun cacheKey(lat: Double, lon: Double, zoom: Int) = String.format(Locale.US, "%.4f,%.4f,z%d", lat, lon, zoom)
    }
}
