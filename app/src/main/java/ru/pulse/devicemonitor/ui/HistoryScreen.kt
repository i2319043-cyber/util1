package ru.pulse.devicemonitor.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.pulse.devicemonitor.R
import ru.pulse.devicemonitor.data.DeviceSample
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

private enum class HistoryMetric {
    CHARGE,
    TEMPERATURE,
}

@Composable
internal fun HistoryScreen(
    enabled: Boolean,
    samples: List<DeviceSample>,
    onOpenSettings: () -> Unit,
) {
    val context = LocalContext.current
    var selectedDays by rememberSaveable { mutableIntStateOf(1) }
    var selectedMetric by rememberSaveable { mutableStateOf(HistoryMetric.CHARGE) }
    val filteredSamples = remember(samples, selectedDays) {
        val cutoff = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(selectedDays.toLong())
        samples.filter { it.timestamp >= cutoff }
    }
    val recentSamples = filteredSamples.asReversed().take(12)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column {
            Text(
                text = stringResource(R.string.history_eyebrow),
                color = UiPalette.muted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.4.sp,
            )
            Text(
                text = stringResource(R.string.history_title),
                modifier = Modifier.padding(top = 3.dp),
                color = UiPalette.ink,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        if (!enabled) {
            HistoryMessage(
                title = stringResource(R.string.history_disabled),
                body = stringResource(R.string.history_disabled_body),
                actionLabel = stringResource(R.string.action_open_settings),
                onAction = onOpenSettings,
            )
        } else if (filteredSamples.isEmpty()) {
            HistoryMessage(
                title = stringResource(R.string.history_empty),
                body = stringResource(R.string.history_empty_body),
                actionLabel = null,
                onAction = null,
            )
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = selectedDays == 1,
                    onClick = { selectedDays = 1 },
                    label = { Text(stringResource(R.string.range_day)) },
                )
                FilterChip(
                    selected = selectedDays == 7,
                    onClick = { selectedDays = 7 },
                    label = { Text(stringResource(R.string.range_week)) },
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = selectedMetric == HistoryMetric.CHARGE,
                    onClick = { selectedMetric = HistoryMetric.CHARGE },
                    label = { Text(stringResource(R.string.metric_charge)) },
                )
                FilterChip(
                    selected = selectedMetric == HistoryMetric.TEMPERATURE,
                    onClick = { selectedMetric = HistoryMetric.TEMPERATURE },
                    label = { Text(stringResource(R.string.metric_temperature)) },
                )
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = UiPalette.surface),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.history_samples, filteredSamples.size),
                        color = UiPalette.muted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    HistoryChart(
                        samples = filteredSamples,
                        metric = selectedMetric,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                            .height(170.dp),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = formatSampleTime(filteredSamples.first().timestamp),
                            color = UiPalette.muted,
                            fontSize = 10.sp,
                        )
                        Text(
                            text = formatSampleTime(filteredSamples.last().timestamp),
                            color = UiPalette.muted,
                            fontSize = 10.sp,
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.history_recent),
                color = UiPalette.ink,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = UiPalette.surface),
            ) {
                Column(Modifier.padding(horizontal = 15.dp)) {
                    recentSamples.forEachIndexed { index, sample ->
                        val charge = sample.batteryPercent?.let { "$it%" }
                            ?: stringResource(R.string.sample_unavailable)
                        val temperature = sample.batteryTemperatureC?.let {
                            stringResource(R.string.temperature_value, it)
                        } ?: stringResource(R.string.sample_unavailable)
                        Text(
                            text = stringResource(
                                R.string.history_sample_row,
                                formatSampleTime(sample.timestamp),
                                charge,
                                temperature,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            color = UiPalette.ink,
                            fontSize = 12.sp,
                        )
                        if (index != recentSamples.lastIndex) {
                            HorizontalDivider(color = UiPalette.track)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryMessage(
    title: String,
    body: String,
    actionLabel: String?,
    onAction: (() -> Unit)?,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = UiPalette.surface),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(title, color = UiPalette.ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(body, color = UiPalette.muted, fontSize = 13.sp, lineHeight = 19.sp)
            if (actionLabel != null && onAction != null) {
                Button(onClick = onAction) { Text(actionLabel) }
            }
        }
    }
}

@Composable
private fun HistoryChart(
    samples: List<DeviceSample>,
    metric: HistoryMetric,
    modifier: Modifier,
) {
    val entries = remember(samples, metric) {
        samples.mapNotNull { sample ->
            val value = when (metric) {
                HistoryMetric.CHARGE -> sample.batteryPercent?.toFloat()
                HistoryMetric.TEMPERATURE -> sample.batteryTemperatureC
            }
            value?.let { sample.timestamp to it }
        }
    }
    val lineColor = UiPalette.accentStrong
    val gridColor = UiPalette.track
    val description = stringResource(R.string.chart_description)

    Canvas(modifier.semantics { contentDescription = description }) {
        val horizontalInset = 10.dp.toPx()
        val verticalInset = 10.dp.toPx()
        val chartWidth = (size.width - horizontalInset * 2).coerceAtLeast(1f)
        val chartHeight = (size.height - verticalInset * 2).coerceAtLeast(1f)
        for (line in 0..3) {
            val y = verticalInset + chartHeight * line / 3f
            drawLine(
                color = gridColor,
                start = Offset(horizontalInset, y),
                end = Offset(size.width - horizontalInset, y),
                strokeWidth = 1.dp.toPx(),
            )
        }
        if (entries.isEmpty()) return@Canvas

        val minValue = if (metric == HistoryMetric.CHARGE) 0f else 15f
        val maxValue = if (metric == HistoryMetric.CHARGE) 100f else 60f
        val firstTime = entries.first().first
        val timeRange = (entries.last().first - firstTime).toFloat().coerceAtLeast(1f)
        val path = Path()
        entries.forEachIndexed { index, (timestamp, value) ->
            val x = horizontalInset + ((timestamp - firstTime).toFloat() / timeRange) * chartWidth
            val normalized = ((value - minValue) / (maxValue - minValue)).coerceIn(0f, 1f)
            val y = verticalInset + (1f - normalized) * chartHeight
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        if (entries.size == 1) {
            val (timestamp, value) = entries.single()
            val x = horizontalInset + ((timestamp - firstTime).toFloat() / timeRange) * chartWidth
            val normalized = ((value - minValue) / (maxValue - minValue)).coerceIn(0f, 1f)
            val y = verticalInset + (1f - normalized) * chartHeight
            drawCircle(lineColor, radius = 5.dp.toPx(), center = Offset(x, y))
        } else {
            drawPath(path, color = lineColor, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
        }
    }
}

private fun formatSampleTime(timestamp: Long): String =
    SimpleDateFormat("dd.MM HH:mm", Locale.getDefault()).format(Date(timestamp))
