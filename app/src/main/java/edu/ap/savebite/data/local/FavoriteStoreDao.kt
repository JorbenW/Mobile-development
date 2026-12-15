package edu.ap.savebite.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteStoreDao {
    /** Last added first; a new list every time the table changes. */
    @Query("SELECT * FROM FavoriteStore ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<FavoriteStore>>

    @Query("SELECT EXISTS(SELECT 1 FROM FavoriteStore WHERE storeId = :storeId)")
    fun observeIsFavorite(storeId: String): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(store: FavoriteStore)

    @Query("DELETE FROM FavoriteStore WHERE storeId = :storeId")
    suspend fun delete(storeId: String)
}
