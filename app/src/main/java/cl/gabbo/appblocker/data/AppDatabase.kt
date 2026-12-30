package cl.gabbo.appblocker.data

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Upsert
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "daily_usage",
    primaryKeys = ["package_name", "epoch_day"],
)
data class DailyUsageEntity(
    @ColumnInfo(name = "package_name") val packageName: String,
    @ColumnInfo(name = "epoch_day") val epochDay: Long,
    @ColumnInfo(name = "seconds") val seconds: Long,
)

@Entity(
    tableName = "block_event",
    indices = [
        Index(value = ["timestamp_ms"]),
        Index(value = ["package_name"]),
    ],
)
data class BlockEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "package_name") val packageName: String,
    @ColumnInfo(name = "timestamp_ms") val timestampMs: Long,
    @ColumnInfo(name = "reason") val reason: String,
)

data class DailyUsageDayTotal(
    @ColumnInfo(name = "epoch_day") val epochDay: Long,
    @ColumnInfo(name = "total_seconds") val totalSeconds: Long,
)

data class PackageUsageTotal(
    @ColumnInfo(name = "package_name") val packageName: String,
    @ColumnInfo(name = "total_seconds") val totalSeconds: Long,
)

@Dao
interface DailyUsageDao {
    @Query("SELECT COALESCE(SUM(seconds), 0) FROM daily_usage WHERE epoch_day = :epochDay")
    fun observeTotalSeconds(epochDay: Long): Flow<Long>

    @Query("SELECT * FROM daily_usage WHERE epoch_day = :epochDay ORDER BY seconds DESC")
    fun observeByDay(epochDay: Long): Flow<List<DailyUsageEntity>>

    @Query(
        "SELECT epoch_day, COALESCE(SUM(seconds), 0) AS total_seconds FROM daily_usage " +
            "WHERE epoch_day BETWEEN :startDay AND :endDay " +
            "GROUP BY epoch_day ORDER BY epoch_day ASC"
    )
    fun observeDailyTotals(startDay: Long, endDay: Long): Flow<List<DailyUsageDayTotal>>

    @Query(
        "SELECT package_name, COALESCE(SUM(seconds), 0) AS total_seconds FROM daily_usage " +
            "WHERE epoch_day BETWEEN :startDay AND :endDay " +
            "GROUP BY package_name ORDER BY total_seconds DESC LIMIT :limit"
    )
    fun observeTopPackages(
        startDay: Long,
        endDay: Long,
        limit: Int,
    ): Flow<List<PackageUsageTotal>>

    @Query(
        "SELECT COALESCE(SUM(seconds), 0) FROM daily_usage " +
            "WHERE epoch_day = :epochDay AND package_name = :packageName"
    )
    suspend fun secondsForPackage(packageName: String, epochDay: Long): Long

    @Upsert
    suspend fun upsertAll(rows: List<DailyUsageEntity>)

    @Query("DELETE FROM daily_usage WHERE epoch_day < :epochDay")
    suspend fun deleteBefore(epochDay: Long)
}

@Dao
interface BlockEventDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(event: BlockEventEntity)

    @Query(
        "SELECT * FROM block_event WHERE timestamp_ms >= :startMs AND timestamp_ms < :endMs " +
            "ORDER BY timestamp_ms ASC"
    )
    fun observeInRange(startMs: Long, endMs: Long): Flow<List<BlockEventEntity>>

    @Query(
        "SELECT COUNT(*) FROM block_event WHERE timestamp_ms >= :startMs AND timestamp_ms < :endMs"
    )
    fun observeCountInRange(startMs: Long, endMs: Long): Flow<Int>

    @Query("DELETE FROM block_event WHERE timestamp_ms < :beforeMs")
    suspend fun deleteBefore(beforeMs: Long)
}

@Database(
    entities = [DailyUsageEntity::class, BlockEventEntity::class],
    version = 2,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dailyUsageDao(): DailyUsageDao

    abstract fun blockEventDao(): BlockEventDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `block_event` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`package_name` TEXT NOT NULL, " +
                        "`timestamp_ms` INTEGER NOT NULL, " +
                        "`reason` TEXT NOT NULL)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_block_event_timestamp_ms` " +
                        "ON `block_event` (`timestamp_ms`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_block_event_package_name` " +
                        "ON `block_event` (`package_name`)"
                )
            }
        }

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "appblocker.db",
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
    }
}
