package ru.pulse.devicemonitor.domain

import kotlin.math.roundToInt

object DeviceMetrics {
    fun batteryPercent(level: Int, scale: Int): Int? {
        if (level < 0 || scale <= 0) return null
        return (level * 100f / scale).roundToInt().coerceIn(0, 100)
    }

    fun batteryState(percent: Int?, isCharging: Boolean): BatteryDisplayState = when {
        percent == null -> BatteryDisplayState.UNKNOWN
        isCharging && percent >= 100 -> BatteryDisplayState.FULL
        isCharging -> BatteryDisplayState.CHARGING
        percent <= 15 -> BatteryDisplayState.LOW
        else -> BatteryDisplayState.ON_BATTERY
    }

    fun usedBytes(total: Long, free: Long): Long {
        val safeTotal = total.coerceAtLeast(0L)
        return safeTotal - free.coerceIn(0L, safeTotal)
    }

    fun usageFraction(total: Long, free: Long): Float {
        val safeTotal = total.coerceAtLeast(0L)
        if (safeTotal == 0L) return 0f
        return (usedBytes(safeTotal, free).toDouble() / safeTotal.toDouble())
            .toFloat()
            .coerceIn(0f, 1f)
    }

    fun usagePercent(total: Long, free: Long): Int =
        (usageFraction(total, free) * 100).roundToInt()
}
