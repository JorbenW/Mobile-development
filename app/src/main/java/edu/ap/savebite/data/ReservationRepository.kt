package edu.ap.savebite.data

import com.google.firebase.firestore.FirebaseFirestore
import edu.ap.savebite.data.model.Bag
import edu.ap.savebite.data.model.Reservation
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom
import java.util.Date

/** Thrown when the customer wants more bags than there are left. */
class NotEnoughLeftException(val left: Int) : Exception()

/** Thrown when the bag is offline or its pickup window is over. */
class BagNotAvailableException : Exception()

class ReservationRepository(private val firestore: FirebaseFirestore) {
    private val bags = firestore.collection("bags")
    private val reservations = firestore.collection("reservations")
    private val random = SecureRandom()

    /**
     * Reserves [quantity] bags (K8) and returns the reservation with its pickup code (K9).
     * In a transaction: when two customers reserve the last bag at the same moment, Firestore
     * runs the second one again with the new quantityLeft, so a bag is never sold twice.
     * A transaction needs internet, so it fails offline.
     */
    suspend fun reserve(bagId: String, customerId: String, quantity: Int): Reservation {
        val bagRef = bags.document(bagId)
        val reservationRef = reservations.document()
        val pickupCode = newPickupCode()
        return firestore.runTransaction { transaction ->
            val bag = transaction.get(bagRef).toObject(Bag::class.java) ?: throw BagNotAvailableException()
            if (!bag.active || bag.pickupEnd?.toDate()?.after(Date()) != true) throw BagNotAvailableException()
            if (quantity > bag.quantityLeft) throw NotEnoughLeftException(bag.quantityLeft)

            val reservation = Reservation(
                id = reservationRef.id,
                bagId = bagId,
                storeId = bag.storeId,
                customerId = customerId,
                quantity = quantity,
                pickupCode = pickupCode,
                bagTitle = bag.title,
                storeName = bag.storeName,
                pickupStart = bag.pickupStart,
                pickupEnd = bag.pickupEnd,
            )
            // Both or nothing: firestore.rules checks that quantityLeft drops by exactly quantity
            transaction.update(bagRef, "quantityLeft", bag.quantityLeft - quantity)
            transaction.set(reservationRef, reservation)
            reservation
        }.await()
    }

    private fun newPickupCode(): String =
        (1..CODE_LENGTH).map { CODE_CHARS[random.nextInt(CODE_CHARS.length)] }.joinToString("")

    companion object {
        private const val CODE_LENGTH = 6

        /** Without 0/O and 1/I, which look the same when the merchant types the code. */
        private const val CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    }
}
