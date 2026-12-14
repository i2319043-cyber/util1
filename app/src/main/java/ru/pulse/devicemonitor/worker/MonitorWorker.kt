package ru.pulse.devicemonitor.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.pulse.devicemonitor.R
import ru.pulse.devicemonitor.data.DeviceMonitorRepository
import ru.pulse.devicemonitor.data.HistoryRepository
import ru.pulse.devicemonitor.data.MonitorDatabase
import ru.pulse.devicemonitor.data.SettingsStore
import ru.pulse.devicemonitor.domain.AlertKind

class MonitorWorker(
    context: Context,
    parameters: WorkerParameters,
) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        val settingsStore = SettingsStore(applicationContext)
        val settings = settingsStore.read()
        if (!settings.saveHistory && !settings.lowBatteryAlerts && !settings.highTemperatureAlerts) {
            return Result.success()
        }

        return try {
            val snapshot = withContext(Dispatchers.IO) {
                DeviceMonitorRepository(applicationContext).readSnapshot()
            }
            val historyRepository = HistoryRepository(MonitorDatabase.get(applicationContext))
            historyRepository.pruneExpired(snapshot.sampledAt)
            if (settings.saveHistory) {
                historyRepository.recordIfDue(snapshot)
            }
            sendAlertsIfNeeded(settings, settingsStore, snapshot)
            Result.success()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            Result.retry()
        }
    }

    private fun sendAlertsIfNeeded(
        settings: ru.pulse.devicemonitor.data.UserSettings,
        settingsStore: SettingsStore,
        snapshot: ru.pulse.devicemonitor.domain.DeviceSnapshot,
    ) {
        val now = snapshot.sampledAt
        val battery = snapshot.batteryPercent
        if (settings.lowBatteryAlerts && !snapshot.isCharging &&
            battery != null && battery <= settings.lowBatteryThreshold &&
            settingsStore.canNotify(AlertKind.LOW_BATTERY, now)
        ) {
            val shown = NotificationHelper.show(
                context = applicationContext,
                notificationId = 101,
                title = applicationContext.getString(R.string.alert_low_battery_title),
                body = applicationContext.getString(R.string.alert_low_battery_body, battery),
            )
            if (shown) settingsStore.markNotified(AlertKind.LOW_BATTERY, now)
        }

        val temperature = snapshot.batteryTemperatureC
        if (settings.highTemperatureAlerts && temperature != null &&
            temperature >= settings.highTemperatureThresholdC &&
            settingsStore.canNotify(AlertKind.HIGH_TEMPERATURE, now)
        ) {
            val shown = NotificationHelper.show(
                context = applicationContext,
                notificationId = 102,
                title = applicationContext.getString(R.string.alert_high_temperature_title),
                body = applicationContext.getString(R.string.alert_high_temperature_body, temperature),
            )
            if (shown) settingsStore.markNotified(AlertKind.HIGH_TEMPERATURE, now)
        }
    }
}
