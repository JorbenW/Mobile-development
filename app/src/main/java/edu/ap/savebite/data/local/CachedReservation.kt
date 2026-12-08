package edu.ap.savebite.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Copy of a reservation, so Bestellingen (K10) also works without internet.
 * [customerId] is kept so a second customer on the same device does not see the orders of the first.
 * Times are milliseconds since 1970, Room cannot store a Firebase Timestamp.
 */
@Entity
data class CachedReservation(
    @PrimaryKey val id: String,
    val customerId: String,
    val bagTitle: String,
    val storeName: String,
    val quantity: Int,
    val pickupCode: String,
    val pickupStart: Long?,
    val pickupEnd: Long?,
    /** ReservationStatus.value */
    val status: String,
)
