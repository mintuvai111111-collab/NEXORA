package com.nexoraradar.ai.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "watchlist")
data class WatchlistEntity(
    @PrimaryKey val symbol: String,
    val addedAtMs: Long,
    val sortOrder: Int
)

@Entity(tableName = "analysis_history")
data class AnalysisHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val symbol: String,
    val timeframeCode: String,
    val classification: String,
    val feedType: String,
    val latestPrice: Double,
    val rsi14: Double,
    val adx14: Double,
    val explanationEn: String,
    val explanationBn: String,
    val marketDataTimestampMs: Long,
    val completedTimestampMs: Long
)

@Entity(tableName = "cached_candles", primaryKeys = ["symbol", "timeframeCode", "timestampMs"])
data class CachedCandleEntity(
    val symbol: String,
    val timeframeCode: String,
    val timestampMs: Long,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Double
)

@Dao
interface WatchlistDao {
    @Query("SELECT * FROM watchlist ORDER BY sortOrder ASC")
    fun observeWatchlist(): Flow<List<WatchlistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: WatchlistEntity)

    @Query("DELETE FROM watchlist WHERE symbol = :symbol")
    suspend fun delete(symbol: String)
}

@Dao
interface AnalysisHistoryDao {
    @Query("SELECT * FROM analysis_history ORDER BY completedTimestampMs DESC LIMIT 100")
    fun observeHistory(): Flow<List<AnalysisHistoryEntity>>

    @Insert
    suspend fun insert(entry: AnalysisHistoryEntity)

    @Query("DELETE FROM analysis_history")
    suspend fun clearAll()
}

@Dao
interface CachedCandleDao {
    @Query("SELECT * FROM cached_candles WHERE symbol = :symbol AND timeframeCode = :tf ORDER BY timestampMs ASC")
    suspend fun getCandles(symbol: String, tf: String): List<CachedCandleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(candles: List<CachedCandleEntity>)
}

@Database(
    entities = [WatchlistEntity::class, AnalysisHistoryEntity::class, CachedCandleEntity::class],
    version = 1,
    exportSchema = false
)
abstract class NexoraDatabase : RoomDatabase() {
    abstract fun watchlistDao(): WatchlistDao
    abstract fun historyDao(): AnalysisHistoryDao
    abstract fun cachedCandleDao(): CachedCandleDao

    companion object {
        @Volatile
        private var INSTANCE: NexoraDatabase? = null

        fun getInstance(context: Context): NexoraDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NexoraDatabase::class.java,
                    "nexora_radar_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
