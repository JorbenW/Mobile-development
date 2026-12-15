package edu.ap.savebite.data

import edu.ap.savebite.data.local.FavoriteStore
import edu.ap.savebite.data.local.FavoriteStoreDao
import kotlinx.coroutines.flow.Flow

/** Favorite stores (K12), only in Room. */
class FavoriteRepository(private val favoriteStoreDao: FavoriteStoreDao) {
    fun observeFavorites(): Flow<List<FavoriteStore>> = favoriteStoreDao.observeAll()

    fun observeIsFavorite(storeId: String): Flow<Boolean> = favoriteStoreDao.observeIsFavorite(storeId)

    suspend fun add(storeId: String, name: String, address: String) =
        favoriteStoreDao.insert(FavoriteStore(storeId, name, address, addedAt = System.currentTimeMillis()))

    suspend fun remove(storeId: String) = favoriteStoreDao.delete(storeId)
}
