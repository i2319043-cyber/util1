package ru.pulse.devicemonitor.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.pulse.devicemonitor.R
import ru.pulse.devicemonitor.data.UserSettings
import ru.pulse.devicemonitor.domain.AlertKind
import ru.pulse.devicemonitor.domain.AppTheme

@Composable
internal fun SettingsScreen(
    settings: UserSettings,
    notificationDenied: Boolean,
    onSettingsChange: (UserSettings) -> Unit,
    onToggleAlert: (AlertKind, Boolean) -> Unit,
    onClearHistory: () -> Unit,
) {
    var showHistoryConsent by rememberSaveable { mutableStateOf(false) }
    var showDeleteConfirmation by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(15.dp),
    ) {
        Column {
            Text(
                text = stringResource(R.string.settings_eyebrow),
                color = UiPalette.muted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.4.sp,
            )
            Text(
                text = stringResource(R.string.settings_title),
                modifier = Modifier.padding(top = 3.dp),
                color = UiPalette.ink,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        SettingsCard(title = stringResource(R.string.theme_title)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppTheme.entries.forEach { theme ->
                    val label = when (theme) {
                        AppTheme.SYSTEM -> stringResource(R.string.theme_system)
                        AppTheme.LIGHT -> stringResource(R.string.theme_light)
                        AppTheme.DARK -> stringResource(R.string.theme_dark)
                    }
                    FilterChip(
                        selected = settings.theme == theme,
                        onClick = { onSettingsChange(settings.copy(theme = theme)) },
                        label = { Text(label) },
                    )
                }
            }
        }

        SettingsCard(title = stringResource(R.string.history_settings_title)) {
            SwitchRow(
                title = stringResource(R.string.history_switch_label),
                summary = stringResource(R.string.history_settings_body),
                checked = settings.saveHistory,
                onCheckedChange = { enabled ->
                    if (enabled) showHistoryConsent = true
                    else onSettingsChange(settings.copy(saveHistory = false))
                },
            )
            Button(
                onClick = { showDeleteConfirmation = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Text(stringResource(R.string.action_delete_history))
            }
        }

        SettingsCard(
            title = stringResource(R.string.alerts_title),
            description = stringResource(R.string.background_work_note),
        ) {
            SwitchRow(
                title = stringResource(R.string.low_battery_alert),
                summary = stringResource(R.string.low_battery_alert_body, settings.lowBatteryThreshold),
                checked = settings.lowBatteryAlerts,
                onCheckedChange = { onToggleAlert(AlertKind.LOW_BATTERY, it) },
            )
            Text(
                text = stringResource(R.string.alert_threshold_battery, settings.lowBatteryThreshold),
                color = UiPalette.muted,
                fontSize = 12.sp,
            )
            ThresholdSlider(
                value = settings.lowBatteryThreshold,
                valueRange = 5f..50f,
                steps = 8,
                enabled = settings.lowBatteryAlerts,
                onValueChangeFinished = { value ->
                    onSettingsChange(settings.copy(lowBatteryThreshold = value))
                },
            )

            SwitchRow(
                title = stringResource(R.string.high_temperature_alert),
                summary = stringResource(
                    R.string.high_temperature_alert_body,
                    settings.highTemperatureThresholdC.toFloat(),
                ),
                checked = settings.highTemperatureAlerts,
                onCheckedChange = { onToggleAlert(AlertKind.HIGH_TEMPERATURE, it) },
            )
            Text(
                text = stringResource(R.string.alert_threshold_temperature, settings.highTemperatureThresholdC),
                color = UiPalette.muted,
                fontSize = 12.sp,
            )
            ThresholdSlider(
                value = settings.highTemperatureThresholdC,
                valueRange = 35f..65f,
                steps = 5,
                enabled = settings.highTemperatureAlerts,
                onValueChangeFinished = { value ->
                    onSettingsChange(settings.copy(highTemperatureThresholdC = value))
                },
            )

            if (notificationDenied) {
                Text(
                    text = stringResource(R.string.notification_permission_denied),
                    color = UiPalette.warning,
                    fontSize = 12.sp,
                )
            }
        }

        SettingsCard(title = stringResource(R.string.privacy_title)) {
            Text(
                text = stringResource(R.string.about_privacy),
                color = UiPalette.muted,
                fontSize = 13.sp,
                lineHeight = 19.sp,
            )
        }
    }

    if (showHistoryConsent) {
        AlertDialog(
            onDismissRequest = { showHistoryConsent = false },
            title = { Text(stringResource(R.string.history_enable_title)) },
            text = { Text(stringResource(R.string.history_enable_body)) },
            confirmButton = {
                TextButton(onClick = {
                    showHistoryConsent = false
                    onSettingsChange(settings.copy(saveHistory = true))
                }) {
                    Text(stringResource(R.string.action_enable))
                }
            },
            dismissButton = {
                TextButton(onClick = { showHistoryConsent = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text(stringResource(R.string.delete_history_title)) },
            text = { Text(stringResource(R.string.delete_history_body)) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirmation = false
                    onClearHistory()
                }) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    description: String? = null,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = UiPalette.surface),
    ) {
        Column(
            modifier = Modifier.padding(17.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(title, color = UiPalette.ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            if (description != null) {
                Text(description, color = UiPalette.muted, fontSize = 12.sp, lineHeight = 17.sp)
            }
            content()
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    summary: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, color = UiPalette.ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(
                text = summary,
                modifier = Modifier.padding(top = 2.dp),
                color = UiPalette.muted,
                fontSize = 11.sp,
                lineHeight = 15.sp,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ThresholdSlider(
    value: Int,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    enabled: Boolean,
    onValueChangeFinished: (Int) -> Unit,
) {
    var sliderValue by remember(value) { mutableFloatStateOf(value.toFloat()) }
    Slider(
        value = sliderValue,
        onValueChange = { sliderValue = it },
        onValueChangeFinished = { onValueChangeFinished(sliderValue.toInt()) },
        valueRange = valueRange,
        steps = steps,
        enabled = enabled,
    )
}
