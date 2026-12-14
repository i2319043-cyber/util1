package ru.pulse.devicemonitor.ui

import android.content.Context
import android.content.Intent
import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.pulse.devicemonitor.R
import ru.pulse.devicemonitor.domain.BatteryDisplayState
import ru.pulse.devicemonitor.domain.BatteryHealth
import ru.pulse.devicemonitor.domain.DeviceMetrics
import ru.pulse.devicemonitor.domain.DeviceSnapshot
import ru.pulse.devicemonitor.domain.NetworkTransport
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun DiagnosticReportDialog(
    snapshot: DeviceSnapshot,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var includeBattery by rememberSaveable { mutableStateOf(true) }
    var includeResources by rememberSaveable { mutableStateOf(true) }
    var includeDevice by rememberSaveable { mutableStateOf(true) }
    var includeNetwork by rememberSaveable { mutableStateOf(true) }
    var includeSensors by rememberSaveable { mutableStateOf(false) }
    val anySelected = includeBattery || includeResources || includeDevice || includeNetwork || includeSensors

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.report_dialog_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.report_dialog_body),
                    modifier = Modifier.padding(bottom = 8.dp),
                    color = UiPalette.muted,
                    fontSize = 13.sp,
                )
                ReportCheckbox(stringResource(R.string.report_include_battery), includeBattery) {
                    includeBattery = it
                }
                ReportCheckbox(stringResource(R.string.report_include_resources), includeResources) {
                    includeResources = it
                }
                ReportCheckbox(stringResource(R.string.report_include_device), includeDevice) {
                    includeDevice = it
                }
                ReportCheckbox(stringResource(R.string.report_include_network), includeNetwork) {
                    includeNetwork = it
                }
                ReportCheckbox(stringResource(R.string.report_include_sensors), includeSensors) {
                    includeSensors = it
                }
                if (!anySelected) {
                    Text(
                        text = stringResource(R.string.report_empty),
                        modifier = Modifier.padding(top = 6.dp),
                        color = UiPalette.warning,
                        fontSize = 12.sp,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = anySelected,
                onClick = {
                    shareReport(context, snapshot, includeBattery, includeResources, includeDevice, includeNetwork, includeSensors)
                    onDismiss()
                },
            ) {
                Text(stringResource(R.string.report_share))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun ReportCheckbox(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Text(label, modifier = Modifier.padding(start = 7.dp), color = UiPalette.ink, fontSize = 13.sp)
    }
}

private fun shareReport(
    context: Context,
    snapshot: DeviceSnapshot,
    includeBattery: Boolean,
    includeResources: Boolean,
    includeDevice: Boolean,
    includeNetwork: Boolean,
    includeSensors: Boolean,
) {
    val report = buildString {
        appendLine(context.getString(R.string.report_title))
        appendLine(context.getString(R.string.report_generated, formatTimestamp(snapshot.sampledAt)))
        if (includeBattery) {
            val percent = snapshot.batteryPercent?.let { "$it%" }
                ?: context.getString(R.string.sample_unavailable)
            val temperature = snapshot.batteryTemperatureC?.let {
                context.getString(R.string.temperature_value, it)
            } ?: context.getString(R.string.sample_unavailable)
            val state = context.getString(
                batteryStateString(DeviceMetrics.batteryState(snapshot.batteryPercent, snapshot.isCharging)),
            )
            val health = context.getString(batteryHealthString(snapshot.batteryHealth))
            appendLine(context.getString(R.string.report_battery, percent, temperature, "$state / $health"))
        }
        if (includeResources) {
            val ramUsed = DeviceMetrics.usedBytes(snapshot.ramTotalBytes, snapshot.ramAvailableBytes)
            val storageUsed = DeviceMetrics.usedBytes(snapshot.storageTotalBytes, snapshot.storageFreeBytes)
            appendLine(
                context.getString(
                    R.string.report_resources,
                    Formatter.formatFileSize(context, ramUsed),
                    Formatter.formatFileSize(context, snapshot.ramTotalBytes),
                    Formatter.formatFileSize(context, storageUsed),
                    Formatter.formatFileSize(context, snapshot.storageTotalBytes),
                ),
            )
        }
        if (includeDevice) {
            appendLine(
                context.getString(
                    R.string.report_device,
                    snapshot.manufacturer,
                    snapshot.model,
                    snapshot.androidRelease,
                    snapshot.apiLevel,
                ),
            )
        }
        if (includeNetwork) {
            val internet = when (snapshot.internetValidated) {
                true -> context.getString(R.string.internet_validated)
                false -> context.getString(R.string.internet_not_validated)
                null -> context.getString(R.string.internet_unknown)
            }
            appendLine(
                context.getString(
                    R.string.report_network,
                    context.getString(networkTransportString(snapshot.networkTransport)),
                    internet,
                ),
            )
        }
        if (includeSensors) {
            val names = snapshot.sensors.take(100).joinToString(", ") { it.name }
            appendLine(context.getString(R.string.report_sensors, snapshot.sensors.size, names))
        }
    }

    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, report)
    }
    context.startActivity(Intent.createChooser(shareIntent, context.getString(R.string.report_share_chooser)))
}

private fun formatTimestamp(timestamp: Long): String =
    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(timestamp))

private fun batteryStateString(state: BatteryDisplayState): Int = when (state) {
    BatteryDisplayState.CHARGING -> R.string.battery_charging
    BatteryDisplayState.FULL -> R.string.battery_full
    BatteryDisplayState.LOW -> R.string.battery_low
    BatteryDisplayState.ON_BATTERY -> R.string.battery_on
    BatteryDisplayState.UNKNOWN -> R.string.battery_unknown
}

private fun batteryHealthString(health: BatteryHealth): Int = when (health) {
    BatteryHealth.GOOD -> R.string.health_good
    BatteryHealth.OVERHEAT -> R.string.health_overheat
    BatteryHealth.DEAD -> R.string.health_dead
    BatteryHealth.OVER_VOLTAGE -> R.string.health_over_voltage
    BatteryHealth.COLD -> R.string.health_cold
    BatteryHealth.UNKNOWN -> R.string.health_unknown
}

private fun networkTransportString(transport: NetworkTransport): Int = when (transport) {
    NetworkTransport.WIFI -> R.string.network_wifi
    NetworkTransport.CELLULAR -> R.string.network_cellular
    NetworkTransport.ETHERNET -> R.string.network_ethernet
    NetworkTransport.VPN -> R.string.network_vpn
    NetworkTransport.BLUETOOTH -> R.string.network_bluetooth
    NetworkTransport.OTHER -> R.string.network_other
    NetworkTransport.OFFLINE -> R.string.network_offline
    NetworkTransport.UNKNOWN -> R.string.network_unknown
}
