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
import ru.pulse.devicemonitor.domain.BatteryPlug
import ru.pulse.devicemonitor.domain.BatteryStatus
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
        val rawStatus = battery?.getIntExtra(
            BatteryManager.EXTRA_STATUS,
            BatteryManager.BATTERY_STATUS_UNKNOWN,
        ) ?: BatteryManager.BATTERY_STATUS_UNKNOWN
        val batteryStatus = batteryStatus(rawStatus)
        val isCharging = batteryStatus == BatteryStatus.CHARGING || batteryStatus == BatteryStatus.FULL
        val rawTemperature = battery?.getIntExtra(
            BatteryManager.EXTRA_TEMPERATURE,
            Int.MIN_VALUE,
        ) ?: Int.MIN_VALUE
        val temperature = rawTemperature.takeIf { it != Int.MIN_VALUE }?.div(10f)
        val health = battery?.getIntExtra(
            BatteryManager.EXTRA_HEALTH,
            BatteryManager.BATTERY_HEALTH_UNKNOWN,
        ) ?: BatteryManager.BATTERY_HEALTH_UNKNOWN
        val plugged = battery?.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1) ?: -1
        val voltage = battery?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1)
            ?.takeIf { it > 0 }
        val technology = battery?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY)
            ?.takeIf { it.isNotBlank() }
        val batteryManager = appContext.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager

        val fileStats = StatFs(Environment.getDataDirectory().absolutePath)
        val storageTotal = fileStats.totalBytes.coerceAtLeast(0L)
        val storageFree = fileStats.availableBytes.coerceIn(0L, storageTotal)

        val activityManager = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(memoryInfo)
        val ramTotal = memoryInfo.totalMem.coerceAtLeast(0L)
        val ramAvailable = memoryInfo.availMem.coerceIn(0L, ramTotal)
        val networkManager = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val networkMetered = if (networkManager?.activeNetwork == null) {
            null
        } else {
            runCatching { networkManager.isActiveNetworkMetered }.getOrNull()
        }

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
            batteryStatus = batteryStatus,
            batteryPlug = batteryPlug(plugged),
            batteryVoltageMillivolts = voltage,
            batteryTechnology = technology,
            batteryChargeCounterMicroAh = readBatteryProperty(
                batteryManager,
                BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER,
            ),
            batteryCurrentNowMicroAmps = readBatteryProperty(
                batteryManager,
                BatteryManager.BATTERY_PROPERTY_CURRENT_NOW,
            ),
            batteryCurrentAverageMicroAmps = readBatteryProperty(
                batteryManager,
                BatteryManager.BATTERY_PROPERTY_CURRENT_AVERAGE,
            ),
            batteryCycleCount = readBatteryCycleCount(batteryManager),
            ramThresholdBytes = memoryInfo.threshold.coerceAtLeast(0L),
            isLowMemory = memoryInfo.lowMemory,
            networkMetered = networkMetered,
            deviceBrand = Build.BRAND.orEmpty(),
            deviceCodeName = Build.DEVICE.orEmpty(),
            androidSecurityPatch = Build.VERSION.SECURITY_PATCH.orEmpty(),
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

    private fun readBatteryProperty(manager: BatteryManager?, property: Int): Int? = runCatching {
        manager?.getIntProperty(property)
    }.getOrNull()?.takeIf { it != Int.MIN_VALUE }

    private fun readBatteryCycleCount(manager: BatteryManager?): Int? {
        manager ?: return null
        val property = runCatching {
            BatteryManager::class.java.getField("BATTERY_PROPERTY_CYCLE_COUNT").getInt(null)
        }.getOrNull() ?: return null
        return readBatteryProperty(manager, property)?.takeIf { it >= 0 }
    }

    private fun batteryStatus(value: Int): BatteryStatus = when (value) {
        BatteryManager.BATTERY_STATUS_CHARGING -> BatteryStatus.CHARGING
        BatteryManager.BATTERY_STATUS_FULL -> BatteryStatus.FULL
        BatteryManager.BATTERY_STATUS_DISCHARGING -> BatteryStatus.DISCHARGING
        BatteryManager.BATTERY_STATUS_NOT_CHARGING -> BatteryStatus.NOT_CHARGING
        else -> BatteryStatus.UNKNOWN
    }

    private fun batteryPlug(value: Int): BatteryPlug = when (value) {
        0 -> BatteryPlug.NOT_CONNECTED
        BatteryManager.BATTERY_PLUGGED_AC -> BatteryPlug.AC
        BatteryManager.BATTERY_PLUGGED_USB -> BatteryPlug.USB
        BatteryManager.BATTERY_PLUGGED_WIRELESS -> BatteryPlug.WIRELESS
        8 -> BatteryPlug.DOCK
        else -> BatteryPlug.UNKNOWN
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
