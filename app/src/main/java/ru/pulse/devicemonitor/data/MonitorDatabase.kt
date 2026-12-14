package ru.pulse.devicemonitor.data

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
import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import ru.pulse.devicemonitor.domain.DeviceSnapshot
import ru.pulse.devicemonitor.domain.DeviceMetrics
import java.util.concurrent.TimeUnit

@Entity(tableName = "device_samples")
data class DeviceSample(
    @PrimaryKey val timestamp: Long,
    val batteryPercent: Int?,
    val batteryTemperatureC: Float?,
    val ramUsedBytes: Long,
    val ramTotalBytes: Long,
    val storageUsedBytes: Long,
    val storageTotalBytes: Long,
)

@Dao
interface DeviceSampleDao {
    @Query("SELECT * FROM device_samples WHERE timestamp >= :from ORDER BY timestamp ASC")
    fun observeSince(from: Long): Flow<List<DeviceSample>>

    @Query("SELECT * FROM device_samples ORDER BY timestamp DESC LIMIT 1")
    suspend fun latest(): DeviceSample?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(sample: DeviceSample)

    @Query("DELETE FROM device_samples WHERE timestamp < :cutoff")
    suspend fun deleteOlderThan(cutoff: Long)

    @Query("DELETE FROM device_samples")
    suspend fun clear()

}

@Database(
    entities = [DeviceSample::class],
    version = 1,
    exportSchema = false,
)
abstract class MonitorDatabase : RoomDatabase() {
    abstract fun sampleDao(): DeviceSampleDao

    companion object {
        @Volatile
        private var instance: MonitorDatabase? = null

        fun get(context: Context): MonitorDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                MonitorDatabase::class.java,
                "pulse_monitor.db",
            ).build().also { instance = it }
        }
    }
}

class HistoryRepository(private val database: MonitorDatabase) {
    private val dao = database.sampleDao()

    fun observeRecent(): Flow<List<DeviceSample>> {
        val thirtyDaysAgo = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(30)
        return dao.observeSince(thirtyDaysAgo)
    }

    suspend fun pruneExpired(now: Long = System.currentTimeMillis()) {
        dao.deleteOlderThan(now - TimeUnit.DAYS.toMillis(30))
    }

    suspend fun recordIfDue(snapshot: DeviceSnapshot) {
        val now = snapshot.sampledAt
        val sample = DeviceSample(
            timestamp = now,
            batteryPercent = snapshot.batteryPercent,
            batteryTemperatureC = snapshot.batteryTemperatureC,
            ramUsedBytes = DeviceMetrics.usedBytes(snapshot.ramTotalBytes, snapshot.ramAvailableBytes),
            ramTotalBytes = snapshot.ramTotalBytes,
            storageUsedBytes = DeviceMetrics.usedBytes(snapshot.storageTotalBytes, snapshot.storageFreeBytes),
            storageTotalBytes = snapshot.storageTotalBytes,
        )
        database.withTransaction {
            val latestSample = dao.latest()
            val sampleInterval = TimeUnit.MINUTES.toMillis(15)
            if (latestSample == null || now - latestSample.timestamp >= sampleInterval) {
                dao.insert(sample)
            }
            dao.deleteOlderThan(now - TimeUnit.DAYS.toMillis(30))
        }
    }

    suspend fun clear() = dao.clear()
}
