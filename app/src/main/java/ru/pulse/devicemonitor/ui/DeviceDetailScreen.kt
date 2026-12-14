package ru.pulse.devicemonitor.ui

import android.text.format.Formatter
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.pulse.devicemonitor.R
import ru.pulse.devicemonitor.domain.BatteryHealth
import ru.pulse.devicemonitor.domain.BatteryPlug
import ru.pulse.devicemonitor.domain.BatteryStatus
import ru.pulse.devicemonitor.domain.DeviceMetrics
import ru.pulse.devicemonitor.domain.DeviceSnapshot
import ru.pulse.devicemonitor.domain.MediaCategoryUsage
import ru.pulse.devicemonitor.domain.NetworkTransport

internal enum class DeviceDetail {
    BATTERY,
    STORAGE,
    RAM,
    NETWORK,
    DEVICE,
}

@Composable
internal fun DeviceDetailScreen(
    detail: DeviceDetail,
    snapshot: DeviceSnapshot,
    mediaUsage: MediaUsageUiState,
    isRefreshing: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onRequestMediaAccess: () -> Unit,
    onRefreshMediaUsage: () -> Unit,
    onOpenApplicationSettings: () -> Unit,
    onOpenNetworkSettings: () -> Unit,
) {
    val title = when (detail) {
        DeviceDetail.BATTERY -> R.string.battery_detail_title
        DeviceDetail.STORAGE -> R.string.storage_detail_title
        DeviceDetail.RAM -> R.string.ram_detail_title
        DeviceDetail.NETWORK -> R.string.network_detail_title
        DeviceDetail.DEVICE -> R.string.device_detail_title
    }
    val eyebrow = when (detail) {
        DeviceDetail.BATTERY -> R.string.battery_detail_eyebrow
        DeviceDetail.STORAGE -> R.string.storage_detail_eyebrow
        DeviceDetail.RAM -> R.string.ram_detail_eyebrow
        DeviceDetail.NETWORK -> R.string.network_detail_eyebrow
        DeviceDetail.DEVICE -> R.string.device_detail_eyebrow
    }
    val maximumSheetHeight = LocalConfiguration.current.screenHeightDp.dp * 0.88f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = maximumSheetHeight)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                Text(stringResource(R.string.action_back), modifier = Modifier.padding(start = 5.dp))
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onRefresh, enabled = !isRefreshing) {
                Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.action_refresh))
            }
        }
        Column {
            Text(
                text = stringResource(eyebrow),
                color = UiPalette.muted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.4.sp,
            )
            Text(
                text = stringResource(title),
                modifier = Modifier.padding(top = 3.dp),
                color = UiPalette.ink,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        when (detail) {
            DeviceDetail.BATTERY -> BatteryDetails(snapshot)
            DeviceDetail.STORAGE -> StorageDetails(
                snapshot = snapshot,
                mediaUsage = mediaUsage,
                onRequestMediaAccess = onRequestMediaAccess,
                onRefreshMediaUsage = onRefreshMediaUsage,
            )
            DeviceDetail.RAM -> RamDetails(
                snapshot = snapshot,
                onOpenApplicationSettings = onOpenApplicationSettings,
            )
            DeviceDetail.NETWORK -> NetworkDetails(
                snapshot = snapshot,
                onOpenNetworkSettings = onOpenNetworkSettings,
            )
            DeviceDetail.DEVICE -> DeviceDetails(snapshot)
        }
    }
}

@Composable
private fun BatteryDetails(snapshot: DeviceSnapshot) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val percent = snapshot.batteryPercent
    val currentNow = snapshot.batteryCurrentNowMicroAmps?.div(1000f)
    val currentAverage = snapshot.batteryCurrentAverageMicroAmps?.div(1000f)
    val chargeCounter = snapshot.batteryChargeCounterMicroAh?.div(1000f)
    val voltage = snapshot.batteryVoltageMillivolts?.div(1000f)

    DetailCard {
        Text(
            text = percent?.let { "$it%" } ?: stringResource(R.string.sample_unavailable),
            color = UiPalette.ink,
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = stringResource(R.string.battery_percentage),
            color = UiPalette.muted,
            fontSize = 12.sp,
        )
        LinearProgressIndicator(
            progress = { (percent ?: 0).coerceIn(0, 100) / 100f },
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            color = UiPalette.accentStrong,
            trackColor = UiPalette.track,
        )
        DetailDivider()
        DetailInfoRow(stringResource(R.string.battery_status_label), stringResource(batteryStatusString(snapshot.batteryStatus)))
        DetailInfoRow(
            stringResource(R.string.battery_temperature),
            snapshot.batteryTemperatureC?.let { stringResource(R.string.temperature_value, it) }
                ?: stringResource(R.string.sample_unavailable),
        )
        DetailInfoRow(stringResource(R.string.battery_health), stringResource(batteryHealthString(snapshot.batteryHealth)))
        DetailInfoRow(
            stringResource(R.string.battery_voltage),
            voltage?.let { stringResource(R.string.battery_voltage_value, it) }
                ?: stringResource(R.string.sample_unavailable),
        )
        DetailInfoRow(
            stringResource(R.string.battery_power_source),
            stringResource(batteryPlugString(snapshot.batteryPlug)),
        )
        DetailInfoRow(
            stringResource(R.string.battery_technology),
            snapshot.batteryTechnology ?: stringResource(R.string.sample_unavailable),
        )
        DetailInfoRow(
            stringResource(R.string.battery_charge_counter),
            chargeCounter?.let { stringResource(R.string.battery_capacity_value, it) }
                ?: stringResource(R.string.sample_unavailable),
        )
        DetailInfoRow(
            stringResource(R.string.battery_current_now),
            currentNow?.let { stringResource(R.string.battery_current_value, it) }
                ?: stringResource(R.string.sample_unavailable),
        )
        DetailInfoRow(
            stringResource(R.string.battery_current_average),
            currentAverage?.let { stringResource(R.string.battery_current_value, it) }
                ?: stringResource(R.string.sample_unavailable),
        )
        DetailInfoRow(
            stringResource(R.string.battery_cycle_count),
            snapshot.batteryCycleCount?.let { stringResource(R.string.battery_cycle_count_value, it) }
                ?: stringResource(R.string.sample_unavailable),
        )
        Text(
            text = stringResource(R.string.battery_data_note),
            modifier = Modifier.padding(top = 4.dp),
            color = UiPalette.muted,
            fontSize = 11.sp,
            lineHeight = 16.sp,
        )
    }
}

@Composable
private fun StorageDetails(
    snapshot: DeviceSnapshot,
    mediaUsage: MediaUsageUiState,
    onRequestMediaAccess: () -> Unit,
    onRefreshMediaUsage: () -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val used = DeviceMetrics.usedBytes(snapshot.storageTotalBytes, snapshot.storageFreeBytes)
    val percent = DeviceMetrics.usagePercent(snapshot.storageTotalBytes, snapshot.storageFreeBytes)

    DetailCard {
        Text(
            text = stringResource(R.string.storage_overall_usage),
            color = UiPalette.ink,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = stringResource(
                R.string.storage_used_value,
                Formatter.formatFileSize(context, used),
                Formatter.formatFileSize(context, snapshot.storageTotalBytes),
            ),
            modifier = Modifier.padding(top = 8.dp),
            color = UiPalette.ink,
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
        )
        LinearProgressIndicator(
            progress = { percent / 100f },
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            color = UiPalette.accentStrong,
            trackColor = UiPalette.track,
        )
        DetailInfoRow(stringResource(R.string.storage_occupied_label), stringResource(R.string.occupied_percent, percent))
        DetailInfoRow(stringResource(R.string.storage_free_label), Formatter.formatFileSize(context, snapshot.storageFreeBytes))
    }

    DetailCard {
        Text(
            text = stringResource(R.string.media_breakdown_title),
            color = UiPalette.ink,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = stringResource(R.string.media_breakdown_intro),
            modifier = Modifier.padding(top = 5.dp),
            color = UiPalette.muted,
            fontSize = 12.sp,
            lineHeight = 17.sp,
        )
        if (mediaUsage.isLoading && mediaUsage.summary == null) {
            CircularProgressIndicator(
                modifier = Modifier.padding(top = 14.dp).size(24.dp),
                color = UiPalette.accentStrong,
            )
        }
        mediaUsage.summary?.let { summary ->
            MediaCategoryRow(stringResource(R.string.media_category_photos), summary.photos)
            MediaCategoryRow(stringResource(R.string.media_category_videos), summary.videos)
            MediaCategoryRow(stringResource(R.string.media_category_audio), summary.audio)
            if (summary.visualAccessLimited) {
                Text(
                    text = stringResource(R.string.media_partial_access_note),
                    modifier = Modifier.padding(top = 8.dp),
                    color = UiPalette.warning,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                )
            }
        }
        if (mediaUsage.hasError) {
            Text(
                text = stringResource(R.string.media_read_error),
                modifier = Modifier.padding(top = 8.dp),
                color = UiPalette.warning,
                fontSize = 12.sp,
            )
        }
        Text(
            text = stringResource(R.string.media_permission_rationale),
            modifier = Modifier.padding(top = 10.dp),
            color = UiPalette.muted,
            fontSize = 11.sp,
            lineHeight = 16.sp,
        )
        val canRefresh = mediaUsage.summary?.let { it.hasAllAccess && !it.visualAccessLimited } == true
        Button(
            onClick = if (canRefresh) onRefreshMediaUsage else onRequestMediaAccess,
            enabled = !mediaUsage.isLoading,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        ) {
            Text(
                stringResource(
                    if (mediaUsage.isLoading) R.string.media_refreshing
                    else if (canRefresh) R.string.media_refresh
                    else R.string.media_request_access,
                ),
            )
        }
        Text(
            text = stringResource(R.string.media_scope_note),
            modifier = Modifier.padding(top = 7.dp),
            color = UiPalette.muted,
            fontSize = 10.sp,
            lineHeight = 15.sp,
        )
    }
}

@Composable
private fun MediaCategoryRow(title: String, usage: MediaCategoryUsage) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val value = if (usage.hasAccess) {
        stringResource(
            R.string.media_category_value,
            usage.itemCount,
            Formatter.formatFileSize(context, usage.sizeBytes),
        )
    } else {
        stringResource(R.string.media_access_missing)
    }
    DetailInfoRow(title, value)
}

@Composable
private fun RamDetails(
    snapshot: DeviceSnapshot,
    onOpenApplicationSettings: () -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val used = DeviceMetrics.usedBytes(snapshot.ramTotalBytes, snapshot.ramAvailableBytes)
    val percent = DeviceMetrics.usagePercent(snapshot.ramTotalBytes, snapshot.ramAvailableBytes)

    DetailCard {
        Text(
            text = Formatter.formatFileSize(context, used),
            color = UiPalette.ink,
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = stringResource(R.string.ram_used_label),
            color = UiPalette.muted,
            fontSize = 12.sp,
        )
        LinearProgressIndicator(
            progress = { percent / 100f },
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            color = UiPalette.accentStrong,
            trackColor = UiPalette.track,
        )
        DetailInfoRow(
            stringResource(R.string.ram_total_label),
            Formatter.formatFileSize(context, snapshot.ramTotalBytes),
        )
        DetailInfoRow(
            stringResource(R.string.ram_available_label),
            Formatter.formatFileSize(context, snapshot.ramAvailableBytes),
        )
        DetailInfoRow(
            stringResource(R.string.ram_low_memory_threshold),
            if (snapshot.ramThresholdBytes > 0L) Formatter.formatFileSize(context, snapshot.ramThresholdBytes)
            else stringResource(R.string.sample_unavailable),
        )
        Text(
            text = stringResource(if (snapshot.isLowMemory) R.string.ram_low_memory_warning else R.string.ram_normal_state),
            modifier = Modifier.padding(top = 8.dp),
            color = if (snapshot.isLowMemory) UiPalette.warning else UiPalette.muted,
            fontSize = 12.sp,
            lineHeight = 17.sp,
        )
    }

    DetailCard {
        Text(
            text = stringResource(R.string.ram_management_title),
            color = UiPalette.ink,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = stringResource(R.string.ram_management_note),
            modifier = Modifier.padding(top = 6.dp),
            color = UiPalette.muted,
            fontSize = 12.sp,
            lineHeight = 18.sp,
        )
        Button(
            onClick = onOpenApplicationSettings,
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
        ) {
            Text(stringResource(R.string.ram_open_app_settings))
        }
    }
}

@Composable
private fun NetworkDetails(
    snapshot: DeviceSnapshot,
    onOpenNetworkSettings: () -> Unit,
) {
    val metered = when (snapshot.networkMetered) {
        true -> R.string.network_metered
        false -> R.string.network_unmetered
        null -> R.string.network_unknown
    }
    val validated = when (snapshot.internetValidated) {
        true -> R.string.internet_validated
        false -> R.string.internet_not_validated
        null -> R.string.internet_unknown
    }

    DetailCard {
        DetailInfoRow(
            stringResource(R.string.network),
            stringResource(networkTransportString(snapshot.networkTransport)),
        )
        DetailInfoRow(stringResource(R.string.network_internet_status), stringResource(validated))
        DetailInfoRow(stringResource(R.string.network_billing_status), stringResource(metered))
        Text(
            text = stringResource(R.string.network_validation_note),
            modifier = Modifier.padding(top = 6.dp),
            color = UiPalette.muted,
            fontSize = 11.sp,
            lineHeight = 16.sp,
        )
        Button(
            onClick = onOpenNetworkSettings,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        ) {
            Text(stringResource(R.string.network_open_settings))
        }
    }
}

@Composable
private fun DeviceDetails(snapshot: DeviceSnapshot) {
    DetailCard {
        DetailInfoRow(stringResource(R.string.device_manufacturer), snapshot.manufacturer.ifBlank { "—" })
        DetailInfoRow(stringResource(R.string.device_model), snapshot.model.ifBlank { "—" })
        DetailInfoRow(stringResource(R.string.device_brand), snapshot.deviceBrand.ifBlank { "—" })
        DetailInfoRow(stringResource(R.string.device_code_name), snapshot.deviceCodeName.ifBlank { "—" })
        DetailInfoRow(
            stringResource(R.string.android_label),
            stringResource(R.string.android_version, snapshot.androidRelease, snapshot.apiLevel),
        )
        DetailInfoRow(
            stringResource(R.string.device_security_patch),
            snapshot.androidSecurityPatch.ifBlank { stringResource(R.string.sample_unavailable) },
        )
        DetailInfoRow(stringResource(R.string.sensor_count), stringResource(R.string.sensor_count_value, snapshot.sensors.size))
    }
}

@Composable
private fun DetailCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(23.dp),
        colors = CardDefaults.cardColors(containerColor = UiPalette.surface),
    ) {
        Column(
            modifier = Modifier.padding(17.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            content()
        }
    }
}

@Composable
private fun DetailInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 42.dp)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            color = UiPalette.muted,
            fontSize = 12.sp,
        )
        Text(
            text = value,
            modifier = Modifier.weight(1.2f),
            color = UiPalette.ink,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End,
        )
    }
}

@Composable
private fun DetailDivider() {
    Box(Modifier.fillMaxWidth().height(1.dp).clip(CircleShape).background(UiPalette.track))
}

@Composable
private fun batteryStatusString(status: BatteryStatus): Int = when (status) {
    BatteryStatus.CHARGING -> R.string.battery_status_charging
    BatteryStatus.FULL -> R.string.battery_status_full
    BatteryStatus.DISCHARGING -> R.string.battery_status_discharging
    BatteryStatus.NOT_CHARGING -> R.string.battery_status_not_charging
    BatteryStatus.UNKNOWN -> R.string.battery_status_unknown
}

@Composable
private fun batteryHealthString(health: BatteryHealth): Int = when (health) {
    BatteryHealth.GOOD -> R.string.health_good
    BatteryHealth.OVERHEAT -> R.string.health_overheat
    BatteryHealth.DEAD -> R.string.health_dead
    BatteryHealth.OVER_VOLTAGE -> R.string.health_over_voltage
    BatteryHealth.COLD -> R.string.health_cold
    BatteryHealth.UNKNOWN -> R.string.health_unknown
}

@Composable
private fun batteryPlugString(plug: BatteryPlug): Int = when (plug) {
    BatteryPlug.NOT_CONNECTED -> R.string.battery_plug_not_connected
    BatteryPlug.AC -> R.string.battery_plug_ac
    BatteryPlug.USB -> R.string.battery_plug_usb
    BatteryPlug.WIRELESS -> R.string.battery_plug_wireless
    BatteryPlug.DOCK -> R.string.battery_plug_dock
    BatteryPlug.UNKNOWN -> R.string.sample_unavailable
}

@Composable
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
