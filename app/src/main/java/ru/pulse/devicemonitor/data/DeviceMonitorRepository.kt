package ru.pulse.devicemonitor.data

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import androidx.core.content.ContextCompat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import ru.pulse.devicemonitor.domain.BatteryHealth
import ru.pulse.devicemonitor.domain.DeviceMetrics
import ru.pulse.devicemonitor.domain.DeviceSnapshot
import ru.pulse.devicemonitor.domain.NetworkTransport
import ru.pulse.devicemonitor.domain.SensorInfo

class DeviceMonitorRepository(context: Context) {
    private val appContext = context.applicationContext

    fun readSnapshot(): DeviceSnapshot {
        val battery = readBatteryIntent()
        val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val batteryPercent = DeviceMetrics.batteryPercent(level, scale)
        val status = battery?.getIntExtra(
            BatteryManager.EXTRA_STATUS,
            BatteryManager.BATTERY_STATUS_UNKNOWN,
        ) ?: BatteryManager.BATTERY_STATUS_UNKNOWN
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val rawTemperature = battery?.getIntExtra(
            BatteryManager.EXTRA_TEMPERATURE,
            Int.MIN_VALUE,
        ) ?: Int.MIN_VALUE
        val temperature = rawTemperature
            .takeIf { it != Int.MIN_VALUE }
            ?.div(10f)
        val health = battery?.getIntExtra(
            BatteryManager.EXTRA_HEALTH,
            BatteryManager.BATTERY_HEALTH_UNKNOWN,
        ) ?: BatteryManager.BATTERY_HEALTH_UNKNOWN

        val fileStats = StatFs(Environment.getDataDirectory().absolutePath)
        val storageTotal = fileStats.totalBytes.coerceAtLeast(0L)
        val storageFree = fileStats.availableBytes.coerceIn(0L, storageTotal)

        val activityManager = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(memoryInfo)
        val ramTotal = memoryInfo.totalMem.coerceAtLeast(0L)
        val ramAvailable = memoryInfo.availMem.coerceIn(0L, ramTotal)

        return DeviceSnapshot(
            batteryPercent = batteryPercent,
            isCharging = isCharging,
            batteryTemperatureC = temperature,
            batteryHealth = batteryHealth(health),
            storageTotalBytes = storageTotal,
            storageFreeBytes = storageFree,
            ramTotalBytes = ramTotal,
            ramAvailableBytes = ramAvailable,
            manufacturer = Build.MANUFACTURER.orEmpty(),
            model = Build.MODEL.orEmpty(),
            androidRelease = Build.VERSION.RELEASE.orEmpty(),
            apiLevel = Build.VERSION.SDK_INT,
            networkTransport = readNetworkTransport(),
            internetValidated = readInternetValidation(),
            sensors = readSensors(),
            sampledAt = System.currentTimeMillis(),
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeSystemChanges(): Flow<Unit> = callbackFlow {
        val batteryReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                trySend(Unit)
            }
        }
        ContextCompat.registerReceiver(
            appContext,
            batteryReceiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )

        val connectivityManager = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val networkCallback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: android.net.Network) {
                trySend(Unit)
            }

            override fun onLost(network: android.net.Network) {
                trySend(Unit)
            }

            override fun onCapabilitiesChanged(
                network: android.net.Network,
                networkCapabilities: NetworkCapabilities,
            ) {
                trySend(Unit)
            }
        }
        var networkCallbackRegistered = false
        if (connectivityManager != null) {
            networkCallbackRegistered = runCatching {
                connectivityManager.registerDefaultNetworkCallback(networkCallback)
                true
            }.getOrDefault(false)
        }
        trySend(Unit)
        awaitClose {
            runCatching { appContext.unregisterReceiver(batteryReceiver) }
            if (networkCallbackRegistered) {
                runCatching { connectivityManager?.unregisterNetworkCallback(networkCallback) }
            }
        }
    }.conflate()

    private fun readBatteryIntent() = try {
        appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    } catch (_: SecurityException) {
        null
    }

    private fun readNetworkCapabilities(): NetworkCapabilities? {
        val manager = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return null
        val network = manager.activeNetwork ?: return null
        return manager.getNetworkCapabilities(network)
    }

    private fun readNetworkTransport(): NetworkTransport {
        val capabilities = readNetworkCapabilities() ?: return NetworkTransport.OFFLINE
        return when {
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkTransport.WIFI
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkTransport.CELLULAR
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkTransport.ETHERNET
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> NetworkTransport.VPN
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH) -> NetworkTransport.BLUETOOTH
            else -> NetworkTransport.OTHER
        }
    }

    private fun readInternetValidation(): Boolean? {
        val capabilities = readNetworkCapabilities() ?: return null
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    private fun readSensors(): List<SensorInfo> {
        val manager = appContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return emptyList()
        return try {
            manager.getSensorList(Sensor.TYPE_ALL).map { sensor ->
                SensorInfo(
                    id = "${sensor.type}:${sensor.name}:${sensor.vendor}",
                    name = sensor.name,
                    vendor = sensor.vendor,
                    type = sensor.type,
                    maximumRange = sensor.maximumRange,
                    resolution = sensor.resolution,
                )
            }
        } catch (_: SecurityException) {
            emptyList()
        }
    }

    private fun batteryHealth(value: Int): BatteryHealth = when (value) {
        BatteryManager.BATTERY_HEALTH_GOOD -> BatteryHealth.GOOD
        BatteryManager.BATTERY_HEALTH_OVERHEAT -> BatteryHealth.OVERHEAT
        BatteryManager.BATTERY_HEALTH_DEAD -> BatteryHealth.DEAD
        BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> BatteryHealth.OVER_VOLTAGE
        BatteryManager.BATTERY_HEALTH_COLD -> BatteryHealth.COLD
        else -> BatteryHealth.UNKNOWN
    }
}
