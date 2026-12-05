package com.fleur.store.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Upsert

@Entity(tableName = "http_cache")
data class CacheEntry(
    @PrimaryKey val url: String,
    val etag: String?,
    val body: String,
    val fetchedAt: Long,
)

@Dao
interface CacheDao {
    @Query("SELECT * FROM http_cache WHERE url = :url LIMIT 1")
    suspend fun get(url: String): CacheEntry?

    @Upsert
    suspend fun put(entry: CacheEntry)

    @Query("DELETE FROM http_cache")
    suspend fun clear()

    @Query("DELETE FROM http_cache WHERE fetchedAt < :cutoff")
    suspend fun deleteOlderThan(cutoff: Long)
}

@Database(entities = [CacheEntry::class], version = 1, exportSchema = false)
abstract class FleurDatabase : RoomDatabase() {
    abstract fun cacheDao(): CacheDao

    companion object {
        fun build(context: Context): FleurDatabase =
            Room.databaseBuilder(context, FleurDatabase::class.java, "fleur-store.db").build()
    }
}