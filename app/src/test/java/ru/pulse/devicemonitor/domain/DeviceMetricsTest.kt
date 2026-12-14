package ru.pulse.devicemonitor.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeviceMetricsTest {
    @Test
    fun batteryPercentHandlesScaleAndInvalidValues() {
        assertEquals(50, DeviceMetrics.batteryPercent(100, 200))
        assertEquals(100, DeviceMetrics.batteryPercent(255, 200))
        assertNull(DeviceMetrics.batteryPercent(-1, 100))
        assertNull(DeviceMetrics.batteryPercent(10, 0))
    }

    @Test
    fun batteryDisplayStateCoversChargingAndLowCharge() {
        assertEquals(BatteryDisplayState.UNKNOWN, DeviceMetrics.batteryState(null, false))
        assertEquals(BatteryDisplayState.FULL, DeviceMetrics.batteryState(100, true))
        assertEquals(BatteryDisplayState.CHARGING, DeviceMetrics.batteryState(60, true))
        assertEquals(BatteryDisplayState.LOW, DeviceMetrics.batteryState(15, false))
        assertEquals(BatteryDisplayState.ON_BATTERY, DeviceMetrics.batteryState(16, false))
    }

    @Test
    fun usageCalculationsClampUnavailableValues() {
        assertEquals(0.5f, DeviceMetrics.usageFraction(100L, 50L), 0.0001f)
        assertEquals(50, DeviceMetrics.usagePercent(100L, 50L))
        assertEquals(0L, DeviceMetrics.usedBytes(100L, 150L))
        assertEquals(100L, DeviceMetrics.usedBytes(100L, -1L))
        assertEquals(0f, DeviceMetrics.usageFraction(0L, 0L), 0f)
    }
}
