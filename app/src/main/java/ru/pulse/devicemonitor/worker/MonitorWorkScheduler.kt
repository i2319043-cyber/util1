package ru.pulse.devicemonitor.worker

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import ru.pulse.devicemonitor.data.UserSettings
import java.util.concurrent.TimeUnit

object MonitorWorkScheduler {
    private const val UNIQUE_WORK_NAME = "pulse_periodic_monitor"

    fun sync(context: Context, settings: UserSettings) {
        val enabled = settings.saveHistory ||
            settings.lowBatteryAlerts ||
            settings.highTemperatureAlerts
        val workManager = WorkManager.getInstance(context.applicationContext)
        if (!enabled) {
            workManager.cancelUniqueWork(UNIQUE_WORK_NAME)
            return
        }

        val request = PeriodicWorkRequestBuilder<MonitorWorker>(15, TimeUnit.MINUTES)
            .addTag(UNIQUE_WORK_NAME)
            .build()
        workManager.enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }
}
