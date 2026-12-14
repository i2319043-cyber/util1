package ru.pulse.devicemonitor.domain

enum class BatteryHealth {
    GOOD,
    OVERHEAT,
    DEAD,
    OVER_VOLTAGE,
    COLD,
    UNKNOWN,
}

enum class NetworkTransport {
    WIFI,
    CELLULAR,
    ETHERNET,
    VPN,
    BLUETOOTH,
    OTHER,
    OFFLINE,
    UNKNOWN,
}

data class SensorInfo(
    val id: String,
    val name: String,
    val vendor: String,
    val type: Int,
    val maximumRange: Float,
    val resolution: Float,
)

data class DeviceSnapshot(
    val batteryPercent: Int?,
    val isCharging: Boolean,
    val batteryTemperatureC: Float?,
    val batteryHealth: BatteryHealth,
    val storageTotalBytes: Long,
    val storageFreeBytes: Long,
    val ramTotalBytes: Long,
    val ramAvailableBytes: Long,
    val manufacturer: String,
    val model: String,
    val androidRelease: String,
    val apiLevel: Int,
    val networkTransport: NetworkTransport,
    val internetValidated: Boolean?,
    val sensors: List<SensorInfo>,
    val sampledAt: Long,
)

enum class BatteryDisplayState {
    CHARGING,
    FULL,
    LOW,
    ON_BATTERY,
    UNKNOWN,
}

enum class AppTheme {
    SYSTEM,
    LIGHT,
    DARK,
}

enum class AlertKind {
    LOW_BATTERY,
    HIGH_TEMPERATURE,
}
