package edu.ap.savebite.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A store the customer saved with the heart (K12). Only on this device, for everybody who uses it. */
@Entity
data class FavoriteStore(
    @PrimaryKey val storeId: String,
    val name: String,
    /** "Meir 1, 2000 Antwerpen"; empty when it could not be loaded. */
    val address: String,
    /** Milliseconds since 1970. */
    val addedAt: Long,
)
