package ru.pulse.devicemonitor.data

import android.content.Context
import ru.pulse.devicemonitor.domain.AlertKind
import ru.pulse.devicemonitor.domain.AppTheme


data class UserSettings(
    val saveHistory: Boolean = false,
    val lowBatteryAlerts: Boolean = false,
    val highTemperatureAlerts: Boolean = false,
    val lowBatteryThreshold: Int = 20,
    val highTemperatureThresholdC: Int = 45,
    val theme: AppTheme = AppTheme.SYSTEM,
)

class SettingsStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE,
    )

    fun read(): UserSettings = UserSettings(
        saveHistory = preferences.getBoolean(KEY_HISTORY, false),
        lowBatteryAlerts = preferences.getBoolean(KEY_LOW_BATTERY_ALERTS, false),
        highTemperatureAlerts = preferences.getBoolean(KEY_HIGH_TEMPERATURE_ALERTS, false),
        lowBatteryThreshold = preferences.getInt(KEY_LOW_BATTERY_THRESHOLD, 20).coerceIn(5, 50),
        highTemperatureThresholdC = preferences.getInt(KEY_HIGH_TEMPERATURE_THRESHOLD, 45).coerceIn(35, 65),
        theme = runCatching {
            AppTheme.valueOf(preferences.getString(KEY_THEME, AppTheme.SYSTEM.name) ?: AppTheme.SYSTEM.name)
        }.getOrDefault(AppTheme.SYSTEM),
    )

    fun write(settings: UserSettings) {
        preferences.edit()
            .putBoolean(KEY_HISTORY, settings.saveHistory)
            .putBoolean(KEY_LOW_BATTERY_ALERTS, settings.lowBatteryAlerts)
            .putBoolean(KEY_HIGH_TEMPERATURE_ALERTS, settings.highTemperatureAlerts)
            .putInt(KEY_LOW_BATTERY_THRESHOLD, settings.lowBatteryThreshold.coerceIn(5, 50))
            .putInt(KEY_HIGH_TEMPERATURE_THRESHOLD, settings.highTemperatureThresholdC.coerceIn(35, 65))
            .putString(KEY_THEME, settings.theme.name)
            .apply()
    }

    fun canNotify(kind: AlertKind, now: Long): Boolean =
        now - preferences.getLong(alertTimestampKey(kind), 0L) >= ALERT_COOLDOWN_MS

    fun markNotified(kind: AlertKind, now: Long) {
        preferences.edit().putLong(alertTimestampKey(kind), now).apply()
    }

    private fun alertTimestampKey(kind: AlertKind): String = when (kind) {
        AlertKind.LOW_BATTERY -> KEY_LAST_LOW_BATTERY_ALERT
        AlertKind.HIGH_TEMPERATURE -> KEY_LAST_HIGH_TEMPERATURE_ALERT
    }

    private companion object {
        const val PREFERENCES_NAME = "pulse_settings"
        const val KEY_HISTORY = "save_history"
        const val KEY_LOW_BATTERY_ALERTS = "low_battery_alerts"
        const val KEY_HIGH_TEMPERATURE_ALERTS = "high_temperature_alerts"
        const val KEY_LOW_BATTERY_THRESHOLD = "low_battery_threshold"
        const val KEY_HIGH_TEMPERATURE_THRESHOLD = "high_temperature_threshold"
        const val KEY_THEME = "theme"
        const val KEY_LAST_LOW_BATTERY_ALERT = "last_low_battery_alert"
        const val KEY_LAST_HIGH_TEMPERATURE_ALERT = "last_high_temperature_alert"
        const val ALERT_COOLDOWN_MS = 4 * 60 * 60 * 1000L
    }
}
