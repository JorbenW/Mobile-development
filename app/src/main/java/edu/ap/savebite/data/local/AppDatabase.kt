package edu.ap.savebite.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * The only Room database of the app, as a singleton (lab Room).
 * Version 2 adds CachedReservation, version 3 FavoriteStore; the destructive migration empties the caches once.
 */
@Database(
    entities = [CachedAddress::class, CachedReservation::class, FavoriteStore::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun cachedAddressDao(): CachedAddressDao
    abstract fun cachedReservationDao(): CachedReservationDao
    abstract fun favoriteStoreDao(): FavoriteStoreDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "savebite.db"
                )
                    // Room codelab: while developing, a new version simply starts with an empty database
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
    }
}
