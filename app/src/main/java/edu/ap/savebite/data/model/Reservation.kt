package edu.ap.savebite.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp

/**
 * A reservation in Firestore at `reservations/{id}`, with the field names of the assignment.
 * bagTitle, storeName, pickupStart and pickupEnd are copied from the bag, so Bestellingen (K10)
 * does not have to load the bag separately.
 * Default values give the empty constructor that Firestore's toObject() needs.
 */
data class Reservation(
    /** The document id; Firestore fills it in when reading and leaves it out when writing. */
    @DocumentId val id: String = "",
    val bagId: String = "",
    val storeId: String = "",
    val customerId: String = "",
    val quantity: Int = 0,
    /** 6 characters the customer shows in the store (K9). */
    val pickupCode: String = "",
    /** [ReservationStatus.value] */
    val status: String = ReservationStatus.RESERVED.value,
    val bagTitle: String = "",
    val storeName: String = "",
    val pickupStart: Timestamp? = null,
    val pickupEnd: Timestamp? = null,
    /** Filled in by the server on the first save. */
    @ServerTimestamp val createdAt: Timestamp? = null,
)

/** Status of a reservation, stored as [value] in Firestore. */
enum class ReservationStatus(val value: String) {
    RESERVED("reserved"),
    COLLECTED("collected"),
    CANCELLED("cancelled")
}
