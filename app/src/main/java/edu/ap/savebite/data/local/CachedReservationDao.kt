package edu.ap.savebite.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CachedReservationDao {
    /** Newest pickup first; a new list every time the table changes. */
    @Query("SELECT * FROM CachedReservation WHERE customerId = :customerId ORDER BY pickupStart DESC")
    fun observeForCustomer(customerId: String): Flow<List<CachedReservation>>

    // REPLACE: a new status from Firestore overwrites the old one.
    // Reservations are never deleted in Firestore, so nothing has to be deleted here either.
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(reservations: List<CachedReservation>)
}
