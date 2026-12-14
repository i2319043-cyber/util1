package ru.pulse.devicemonitor.ui

import android.text.format.Formatter
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OverviewScreen(
    snapshot: DeviceSnapshot?,
    isRefreshing: Boolean,
    hasRefreshError: Boolean,
    onRefresh: () -> Unit,
    onOpenReport: () -> Unit,
    onOpenBattery: () -> Unit,
    onOpenStorage: () -> Unit,
    onOpenRam: () -> Unit,
    onOpenNetwork: () -> Unit,
    onOpenDevice: () -> Unit,
    onOpenSensors: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(17.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.overview_eyebrow),
                    color = UiPalette.muted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                )
                Text(
                    text = stringResource(R.string.overview_title),
                    modifier = Modifier.padding(top = 3.dp),
                    color = UiPalette.ink,
                    fontSize = 27.sp,
                    lineHeight = 31.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Button(
                onClick = onRefresh,
                enabled = !isRefreshing,
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(
                        if (isRefreshing) R.string.refreshing else R.string.action_refresh,
                    ),
                    maxLines = 1,
                )
            }
        }

        if (hasRefreshError) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
            ) {
                Text(
                    text = stringResource(R.string.refresh_error),
                    modifier = Modifier.padding(14.dp),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    fontSize = 13.sp,
                )
            }
        }

        val currentSnapshot = snapshot
        if (currentSnapshot == null) {
            Card {
                Text(
                    text = stringResource(
                        if (hasRefreshError) R.string.load_failed else R.string.loading,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    color = UiPalette.ink,
                    textAlign = TextAlign.Center,
                )
            }
            if (hasRefreshError) {
                Button(onClick = onRefresh, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.retry))
                }
            }
            return@Column
        }

        BatteryCard(currentSnapshot, onOpenBattery)

        Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
            SectionHeading(
                title = stringResource(R.string.section_resources),
                eyebrow = stringResource(R.string.section_usage),
            )
            Text(
                text = stringResource(R.string.open_details_hint),
                color = UiPalette.muted,
                fontSize = 11.sp,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ResourceCard(
                    modifier = Modifier.weight(1f),
                    icon = { Icon(Icons.Default.Storage, contentDescription = null) },
                    title = stringResource(R.string.storage),
                    total = currentSnapshot.storageTotalBytes,
                    free = currentSnapshot.storageFreeBytes,
                    onClick = onOpenStorage,
                )
                ResourceCard(
                    modifier = Modifier.weight(1f),
                    icon = { Icon(Icons.Default.Memory, contentDescription = null) },
                    title = stringResource(R.string.ram),
                    total = currentSnapshot.ramTotalBytes,
                    free = currentSnapshot.ramAvailableBytes,
                    onClick = onOpenRam,
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
            SectionHeading(
                title = stringResource(R.string.section_device),
                eyebrow = stringResource(R.string.section_details),
            )
            DeviceDetailsCard(
                snapshot = currentSnapshot,
                onOpenNetwork = onOpenNetwork,
                onOpenDevice = onOpenDevice,
                onOpenSensors = onOpenSensors,
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(UiPalette.mint)
                .padding(15.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Default.BatteryChargingFull,
                contentDescription = null,
                tint = UiPalette.accentStrong,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.padding(start = 12.dp)) {
                Text(
                    text = stringResource(R.string.privacy_title),
                    color = UiPalette.ink,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(R.string.privacy_body),
                    modifier = Modifier.padding(top = 3.dp),
                    color = UiPalette.muted,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                )
            }
        }

        OutlinedButton(
            onClick = onOpenReport,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.action_report))
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(R.string.updated_at, formatTime(currentSnapshot.sampledAt)),
                color = UiPalette.muted,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.auto_refresh_note),
                modifier = Modifier.padding(top = 3.dp),
                color = UiPalette.muted,
                fontSize = 10.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BatteryCard(snapshot: DeviceSnapshot, onClick: () -> Unit) {
    val percent = snapshot.batteryPercent
    val displayState = DeviceMetrics.batteryState(percent, snapshot.isCharging)
    val warning = percent != null && percent <= 15

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = UiPalette.hero),
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BatteryRing(percent = percent, warning = warning)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 17.dp),
            ) {
                Text(
                    text = stringResource(R.string.power_status),
                    color = UiPalette.accent,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp,
                )
                Text(
                    text = stringResource(batteryStateString(displayState)),
                    modifier = Modifier.padding(top = 5.dp),
                    color = UiPalette.heroText,
                    fontSize = 19.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 13.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    BatteryFact(
                        modifier = Modifier.weight(1f),
                        label = stringResource(R.string.battery_temperature),
                        value = formatTemperature(snapshot.batteryTemperatureC),
                    )
                    BatteryFact(
                        modifier = Modifier.weight(1f),
                        label = stringResource(R.string.battery_health),
                        value = stringResource(batteryHealthString(snapshot.batteryHealth)),
                    )
                }
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = UiPalette.heroMuted,
            )
        }
    }
}

@Composable
private fun BatteryRing(percent: Int?, warning: Boolean) {
    val progress = (percent ?: 0).coerceIn(0, 100) / 100f
    val ringColor = if (warning) UiPalette.warning else UiPalette.accent
    val trackColor = UiPalette.heroText.copy(alpha = 0.18f)
    Box(
        modifier = Modifier.size(104.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 10.dp.toPx()
            val ringSize = Size(size.width - stroke, size.height - stroke)
            val origin = Offset(stroke / 2f, stroke / 2f)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = origin,
                size = ringSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            if (progress > 0f) {
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    topLeft = origin,
                    size = ringSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
        }
        Text(
            text = percent?.let { "$it%" } ?: stringResource(R.string.sample_unavailable),
            color = UiPalette.heroText,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun BatteryFact(modifier: Modifier, label: String, value: String) {
    Column(modifier = modifier) {
        Text(
            text = label.uppercase(Locale.getDefault()),
            color = UiPalette.heroMuted,
            fontSize = 8.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            modifier = Modifier.padding(top = 3.dp),
            color = UiPalette.heroText,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ResourceCard(
    modifier: Modifier,
    icon: @Composable () -> Unit,
    title: String,
    total: Long,
    free: Long,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val safeTotal = total.coerceAtLeast(0L)
    val safeFree = free.coerceIn(0L, safeTotal)
    val used = DeviceMetrics.usedBytes(safeTotal, safeFree)
    val fraction = DeviceMetrics.usageFraction(safeTotal, safeFree)
    val percent = DeviceMetrics.usagePercent(safeTotal, safeFree)

    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(23.dp),
        colors = CardDefaults.cardColors(containerColor = UiPalette.surface),
    ) {
        Column(Modifier.padding(15.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(UiPalette.mint),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.size(18.dp)) {
                        icon()
                    }
                }
                Text(
                    text = title,
                    modifier = Modifier.weight(1f),
                    color = UiPalette.muted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = UiPalette.muted,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = Formatter.formatFileSize(context, used),
                modifier = Modifier.padding(top = 13.dp),
                color = UiPalette.ink,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.used_of, Formatter.formatFileSize(context, safeTotal)),
                modifier = Modifier.padding(top = 2.dp),
                color = UiPalette.muted,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp)
                    .height(7.dp)
                    .clip(CircleShape)
                    .background(UiPalette.track)
                    .semantics { progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f) },
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(7.dp)
                        .clip(CircleShape)
                        .background(UiPalette.accent),
                )
            }
            Text(
                text = stringResource(R.string.occupied_percent, percent),
                modifier = Modifier.padding(top = 9.dp),
                color = UiPalette.ink,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = stringResource(R.string.free_space, Formatter.formatFileSize(context, safeFree)),
                modifier = Modifier.padding(top = 2.dp),
                color = UiPalette.muted,
                fontSize = 9.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SectionHeading(title: String, eyebrow: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(title, color = UiPalette.ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(
            text = eyebrow,
            color = UiPalette.muted,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.9.sp,
        )
    }
}

@Composable
private fun DeviceDetailsCard(
    snapshot: DeviceSnapshot,
    onOpenNetwork: () -> Unit,
    onOpenDevice: () -> Unit,
    onOpenSensors: () -> Unit,
) {
    val context = LocalContext.current
    val network = stringResource(networkTransportString(snapshot.networkTransport))
    val internet = when (snapshot.internetValidated) {
        true -> stringResource(R.string.internet_validated)
        false -> stringResource(R.string.internet_not_validated)
        null -> stringResource(R.string.internet_unknown)
    }
    val manufacturer = snapshot.manufacturer.trim()
    val model = snapshot.model.trim()
    val fullModel = when {
        model.isBlank() -> manufacturer.ifBlank { stringResource(R.string.unknown_device) }
        manufacturer.isBlank() || model.startsWith(manufacturer, ignoreCase = true) -> model
        else -> "$manufacturer $model"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(23.dp),
        colors = CardDefaults.cardColors(containerColor = UiPalette.surface),
    ) {
        Column(Modifier.padding(horizontal = 17.dp)) {
            DetailRow(
                label = stringResource(R.string.network),
                value = network,
                icon = { Icon(Icons.Default.Wifi, contentDescription = null) },
                onClick = onOpenNetwork,
            )
            Text(
                text = internet,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClick = onOpenNetwork)
                    .padding(start = 36.dp, bottom = 12.dp),
                color = UiPalette.muted,
                fontSize = 10.sp,
                lineHeight = 14.sp,
            )
            DetailDivider()
            DetailRow(
                label = stringResource(R.string.device_model),
                value = fullModel,
                onClick = onOpenDevice,
            )
            DetailDivider()
            DetailRow(
                label = stringResource(R.string.android_label),
                value = stringResource(R.string.android_version, snapshot.androidRelease, snapshot.apiLevel),
                onClick = onOpenDevice,
            )
            DetailDivider()
            DetailRow(
                label = stringResource(R.string.sensor_count),
                value = stringResource(R.string.sensor_count_value, snapshot.sensors.size),
                onClick = onOpenSensors,
            )
        }
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
    icon: @Composable (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    val rowModifier = onClick?.let { Modifier.clickable(role = Role.Button, onClick = it) } ?: Modifier
    Row(
        modifier = rowModifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                icon()
            }
            Spacer(Modifier.width(12.dp))
        }
        Text(
            text = label,
            modifier = Modifier.weight(0.85f),
            color = UiPalette.muted,
            fontSize = 12.sp,
        )
        Text(
            text = value,
            modifier = Modifier.weight(1.15f),
            color = UiPalette.ink,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (onClick != null) {
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = UiPalette.muted,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun DetailDivider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(UiPalette.track))
}

@Composable
private fun formatTemperature(temperatureC: Float?): String = temperatureC?.let {
    stringResource(R.string.temperature_value, it)
} ?: stringResource(R.string.sample_unavailable)

@Composable
private fun batteryStateString(state: BatteryDisplayState): Int = when (state) {
    BatteryDisplayState.CHARGING -> R.string.battery_charging
    BatteryDisplayState.FULL -> R.string.battery_full
    BatteryDisplayState.LOW -> R.string.battery_low
    BatteryDisplayState.ON_BATTERY -> R.string.battery_on
    BatteryDisplayState.UNKNOWN -> R.string.battery_unknown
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

private fun formatTime(timestamp: Long): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestamp))

