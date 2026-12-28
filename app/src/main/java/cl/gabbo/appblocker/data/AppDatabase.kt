package cl.gabbo.appblocker.data

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Upsert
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

@Dao
interface DailyUsageDao {
    @Query("SELECT COALESCE(SUM(seconds), 0) FROM daily_usage WHERE epoch_day = :epochDay")
    fun observeTotalSeconds(epochDay: Long): Flow<Long>

    @Query("SELECT * FROM daily_usage WHERE epoch_day = :epochDay ORDER BY seconds DESC")
    fun observeByDay(epochDay: Long): Flow<List<DailyUsageEntity>>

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

@Database(
    entities = [DailyUsageEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dailyUsageDao(): DailyUsageDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "appblocker.db",
                ).build().also { instance = it }
            }
    }
}
