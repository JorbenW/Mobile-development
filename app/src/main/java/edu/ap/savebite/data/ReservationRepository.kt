package edu.ap.savebite.data

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import edu.ap.savebite.data.local.CachedReservation
import edu.ap.savebite.data.local.CachedReservationDao
import edu.ap.savebite.data.model.Bag
import edu.ap.savebite.data.model.Reservation
import edu.ap.savebite.data.model.ReservationStatus
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom
import java.util.Date
import kotlin.random.Random

/** Thrown when the customer wants more bags than there are left. */
class NotEnoughLeftException(val left: Int) : Exception()

/** Thrown when the bag is offline or its pickup window is over. */
class BagNotAvailableException : Exception()

/** Thrown when the reservation is no longer reserved, or its pickup window has started (K11). */
class CannotCancelException : Exception()

/** Thrown when the reservation is no longer reserved, e.g. the customer cancelled it just now (H6). */
class CannotCollectException : Exception()

class ReservationRepository(
    private val firestore: FirebaseFirestore,
    private val cachedReservationDao: CachedReservationDao,
) {
    private val bags = firestore.collection("bags")
    private val reservations = firestore.collection("reservations")
    private val secureRandom = SecureRandom()

    /** The reservations of a customer from Room (K10): also without internet and after a restart. */
    fun observeMyReservations(customerId: String): Flow<List<CachedReservation>> =
        cachedReservationDao.observeForCustomer(customerId)

    /**
     * Follows the reservations of a customer in Firestore and writes every change to Room.
     * Runs until the caller's coroutine stops.
     * Only snapshots from the server are written: offline Firestore gives its (often empty or
     * incomplete) cache, and that must not overwrite what Room already knows.
     * MetadataChanges.INCLUDE: also a new value when only the source changes, e.g. when the internet comes back.
     */
    suspend fun syncMyReservations(customerId: String) {
        reservations.whereEqualTo("customerId", customerId)
            .snapshots(MetadataChanges.INCLUDE)
            .collect { snapshot ->
                if (snapshot.metadata.isFromCache) return@collect
                cachedReservationDao.insertAll(snapshot.toObjects(Reservation::class.java).map { it.toCached() })
            }
    }

    private fun Reservation.toCached() = CachedReservation(
        id = id,
        customerId = customerId,
        bagTitle = bagTitle,
        storeName = storeName,
        quantity = quantity,
        pickupCode = pickupCode,
        pickupStart = pickupStart?.toDate()?.time,
        pickupEnd = pickupEnd?.toDate()?.time,
        status = status,
    )

    /**
     * Reserves [quantity] bags (K8) and returns the reservation with its pickup code (K9).
     *
     * When two customers reserve at the same moment, the second one still has the old quantityLeft.
     * firestore.rules then refuses it with PERMISSION_DENIED, and Firestore does not retry that by itself.
     * So try again: the new attempt reads the new quantityLeft and succeeds, or says there are not enough left.
     */
    suspend fun reserve(bagId: String, customerId: String, quantity: Int): Reservation {
        repeat(MAX_RETRIES) {
            try {
                return tryReserve(bagId, customerId, quantity)
            } catch (e: FirebaseFirestoreException) {
                if (e.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) throw e
            }
            // A random pause, so the same customers do not collide again
            delay(Random.nextLong(100, 600))
        }
        return tryReserve(bagId, customerId, quantity)
    }

    /**
     * One attempt, in a transaction: lowering quantityLeft and creating the reservation both happen,
     * or neither. A transaction needs internet, so it fails offline.
     */
    private suspend fun tryReserve(bagId: String, customerId: String, quantity: Int): Reservation {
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
            // Both or nothing: firestore.rules checks that quantityLeft drops by exactly quantity,
            // and with lastReservationId that every drop belongs to one new reservation
            transaction.update(
                bagRef,
                mapOf(
                    "quantityLeft" to bag.quantityLeft - quantity,
                    "lastReservationId" to reservationRef.id,
                )
            )
            transaction.set(reservationRef, reservation)
            reservation
        }.await()
    }

    /**
     * Cancels a reservation of the customer (K11): the status becomes cancelled and the bags are available again.
     * Retried like [reserve]: when somebody reserves the same bag at the same moment,
     * firestore.rules refuses the transaction with PERMISSION_DENIED.
     */
    suspend fun cancel(reservationId: String) {
        repeat(MAX_RETRIES) {
            try {
                return tryCancel(reservationId)
            } catch (e: FirebaseFirestoreException) {
                if (e.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) throw e
            }
            delay(Random.nextLong(100, 600))
        }
        tryCancel(reservationId)
    }

    private suspend fun tryCancel(reservationId: String) {
        val reservationRef = reservations.document(reservationId)
        firestore.runTransaction { transaction ->
            val reservation = transaction.get(reservationRef).toObject(Reservation::class.java)
                ?: throw CannotCancelException()
            if (reservation.status != ReservationStatus.RESERVED.value) throw CannotCancelException()
            if (reservation.pickupStart?.toDate()?.after(Date()) != true) throw CannotCancelException()

            val bagRef = bags.document(reservation.bagId)
            val bag = transaction.get(bagRef).toObject(Bag::class.java) ?: throw CannotCancelException()
            // Both or nothing. lastReservationId lets firestore.rules check that quantityLeft rises by exactly
            // the quantity of this reservation, and only once
            transaction.update(
                bagRef,
                mapOf(
                    "quantityLeft" to bag.quantityLeft + reservation.quantity,
                    "lastReservationId" to reservationId,
                )
            )
            transaction.update(reservationRef, "status", ReservationStatus.CANCELLED.value)
        }.await()
    }

    /** The number of bags customers collected at this store, realtime; null while only an empty cache is known. */
    fun observeCollectedAtStore(storeId: String): Flow<Int?> =
        reservations
            .whereEqualTo("storeId", storeId)
            .whereEqualTo("status", ReservationStatus.COLLECTED.value)
            .snapshots(MetadataChanges.INCLUDE)
            .map { snapshot ->
                if (snapshot.isEmpty && snapshot.metadata.isFromCache) null
                else snapshot.toObjects(Reservation::class.java).sumOf { it.quantity }
            }

    /**
     * The reservation of this store with this pickup code, or null (H6).
     * Codes are not unique (K9), so a reserved one comes before an old collected or cancelled one.
     * Source.SERVER: offline the cache would wrongly say the code does not exist; now it fails with UNAVAILABLE.
     */
    suspend fun findByCode(storeId: String, pickupCode: String): Reservation? {
        val found = reservations
            .whereEqualTo("storeId", storeId)
            .whereEqualTo("pickupCode", pickupCode)
            .get(Source.SERVER)
            .await()
            .toObjects(Reservation::class.java)
        return found.firstOrNull { it.status == ReservationStatus.RESERVED.value } ?: found.firstOrNull()
    }

    /**
     * The merchant marks a reservation as collected (H6). quantityLeft does not change.
     * A transaction, so it fails offline instead of waiting, and sees a cancel of the same moment.
     */
    suspend fun markCollected(reservationId: String) {
        val reservationRef = reservations.document(reservationId)
        firestore.runTransaction { transaction ->
            val status = transaction.get(reservationRef).getString("status")
            if (status != ReservationStatus.RESERVED.value) throw CannotCollectException()
            transaction.update(reservationRef, "status", ReservationStatus.COLLECTED.value)
        }.await()
    }

    private fun newPickupCode(): String =
        (1..CODE_LENGTH).map { CODE_CHARS[secureRandom.nextInt(CODE_CHARS.length)] }.joinToString("")

    companion object {
        private const val MAX_RETRIES = 5
        private const val CODE_LENGTH = 6

        /** Without 0/O and 1/I, which look the same when the merchant types the code. */
        private const val CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    }
}
