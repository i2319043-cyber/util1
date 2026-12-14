package ru.pulse.devicemonitor.domain

enum class BatteryHealth {
    GOOD,
    OVERHEAT,
    DEAD,
    OVER_VOLTAGE,
    COLD,
    UNKNOWN,
}

enum class BatteryStatus {
    CHARGING,
    FULL,
    DISCHARGING,
    NOT_CHARGING,
    UNKNOWN,
}

enum class BatteryPlug {
    NOT_CONNECTED,
    AC,
    USB,
    WIRELESS,
    DOCK,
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

data class MediaCategoryUsage(
    val hasAccess: Boolean = false,
    val itemCount: Int = 0,
    val sizeBytes: Long = 0L,
)

data class MediaStorageSummary(
    val photos: MediaCategoryUsage = MediaCategoryUsage(),
    val videos: MediaCategoryUsage = MediaCategoryUsage(),
    val audio: MediaCategoryUsage = MediaCategoryUsage(),
    val visualAccessLimited: Boolean = false,
) {
    val hasAnyAccess: Boolean
        get() = photos.hasAccess || videos.hasAccess || audio.hasAccess

    val hasAllAccess: Boolean
        get() = photos.hasAccess && videos.hasAccess && audio.hasAccess
}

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
    val batteryStatus: BatteryStatus = BatteryStatus.UNKNOWN,
    val batteryPlug: BatteryPlug = BatteryPlug.UNKNOWN,
    val batteryVoltageMillivolts: Int? = null,
    val batteryTechnology: String? = null,
    val batteryChargeCounterMicroAh: Int? = null,
    val batteryCurrentNowMicroAmps: Int? = null,
    val batteryCurrentAverageMicroAmps: Int? = null,
    val batteryCycleCount: Int? = null,
    val ramThresholdBytes: Long = 0L,
    val isLowMemory: Boolean = false,
    val networkMetered: Boolean? = null,
    val deviceBrand: String = "",
    val deviceCodeName: String = "",
    val androidSecurityPatch: String = "",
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
