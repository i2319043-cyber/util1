package ru.pulse.devicemonitor.ui

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import ru.pulse.devicemonitor.R
import ru.pulse.devicemonitor.domain.SensorInfo
import java.util.Locale

@Composable
internal fun SensorsScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val sensorManager = remember(context) {
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    }
    val sensors = remember(sensorManager) {
        sensorManager?.getSensorList(Sensor.TYPE_ALL).orEmpty()
    }
    val readings = remember { mutableStateMapOf<String, String>() }
    var activeSensorId by rememberSaveable { mutableStateOf<String?>(null) }
    var sensorError by remember { mutableStateOf<Int?>(null) }

    val listener = remember(sensorManager) {
        object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val id = sensorId(event.sensor)
                readings[id] = event.values.joinToString(" · ") {
                    String.format(Locale.getDefault(), "%.3f", it)
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
    }

    DisposableEffect(sensorManager, listener, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                sensorManager?.unregisterListener(listener)
                activeSensorId = null
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            sensorManager?.unregisterListener(listener)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column {
            Text(
                text = stringResource(R.string.sensors_eyebrow),
                color = UiPalette.muted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.4.sp,
            )
            Text(
                text = stringResource(R.string.sensors_title),
                modifier = Modifier.padding(top = 3.dp),
                color = UiPalette.ink,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        Text(
            text = stringResource(R.string.sensors_intro),
            color = UiPalette.muted,
            fontSize = 13.sp,
            lineHeight = 19.sp,
        )

        if (sensorError != null) {
            Text(
                text = stringResource(sensorError!!),
                color = UiPalette.warning,
                fontSize = 12.sp,
            )
        }

        if (sensors.isEmpty()) {
            Card {
                Text(
                    text = stringResource(R.string.sensors_empty),
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    color = UiPalette.muted,
                )
            }
        } else {
            sensors.forEach { sensor ->
                val info = sensor.toSensorInfo()
                SensorCard(
                    sensor = info,
                    reading = readings[info.id],
                    active = activeSensorId == info.id,
                    onToggle = {
                        sensorError = null
                        if (activeSensorId == info.id) {
                            sensorManager?.unregisterListener(listener, sensor)
                            activeSensorId = null
                        } else {
                            sensorManager?.unregisterListener(listener)
                            activeSensorId = null
                            val started = try {
                                sensorManager?.registerListener(
                                    listener,
                                    sensor,
                                    SensorManager.SENSOR_DELAY_NORMAL,
                                ) == true
                            } catch (_: SecurityException) {
                                sensorError = R.string.sensor_test_denied
                                false
                            } catch (_: RuntimeException) {
                                sensorError = R.string.sensor_test_failed
                                false
                            }
                            if (started) activeSensorId = info.id
                            else if (sensorError == null) sensorError = R.string.sensor_test_failed
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun SensorCard(
    sensor: SensorInfo,
    reading: String?,
    active: Boolean,
    onToggle: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = UiPalette.surface),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Text(sensor.name, color = UiPalette.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(
                text = stringResource(R.string.sensor_vendor, sensor.vendor.ifBlank { "—" }),
                color = UiPalette.muted,
                fontSize = 11.sp,
            )
            Text(
                text = stringResource(R.string.sensor_range, sensor.maximumRange, sensor.resolution),
                color = UiPalette.muted,
                fontSize = 11.sp,
            )
            if (active) {
                Text(
                    text = stringResource(
                        R.string.sensor_value,
                        reading ?: stringResource(R.string.sensor_no_value),
                    ),
                    color = UiPalette.accentStrong,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(onClick = onToggle) {
                    Text(stringResource(if (active) R.string.sensor_stop_test else R.string.sensor_start_test))
                }
            }
        }
    }
}

private fun Sensor.toSensorInfo() = SensorInfo(
    id = sensorId(this),
    name = name,
    vendor = vendor,
    type = type,
    maximumRange = maximumRange,
    resolution = resolution,
)

private fun sensorId(sensor: Sensor): String = "${sensor.type}:${sensor.name}:${sensor.vendor}"
