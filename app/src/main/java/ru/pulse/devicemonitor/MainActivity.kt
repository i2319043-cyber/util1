package ru.pulse.devicemonitor

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import ru.pulse.devicemonitor.data.MediaStoragePermissions
import ru.pulse.devicemonitor.data.UserSettings
import ru.pulse.devicemonitor.domain.AlertKind
import ru.pulse.devicemonitor.domain.AppTheme
import ru.pulse.devicemonitor.ui.DeviceDetail
import ru.pulse.devicemonitor.ui.DeviceDetailScreen
import ru.pulse.devicemonitor.ui.DeviceMonitorViewModel
import ru.pulse.devicemonitor.ui.DiagnosticReportDialog
import ru.pulse.devicemonitor.ui.HistoryScreen
import ru.pulse.devicemonitor.ui.OverviewScreen
import ru.pulse.devicemonitor.ui.SensorsScreen
import ru.pulse.devicemonitor.ui.SettingsScreen
import ru.pulse.devicemonitor.ui.UiPalette

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { PulseApp() }
    }
}

private enum class AppScreen {
    OVERVIEW,
    HISTORY,
    SENSORS,
    SETTINGS,
}

private data class NavigationDestination(
    val screen: AppScreen,
    val labelResource: Int,
    val icon: ImageVector,
)

private val destinations = listOf(
    NavigationDestination(AppScreen.OVERVIEW, R.string.tab_overview, Icons.Default.Dashboard),
    NavigationDestination(AppScreen.HISTORY, R.string.tab_history, Icons.Default.History),
    NavigationDestination(AppScreen.SENSORS, R.string.tab_sensors, Icons.Default.Sensors),
    NavigationDestination(AppScreen.SETTINGS, R.string.tab_settings, Icons.Default.Settings),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PulseApp(monitorViewModel: DeviceMonitorViewModel = viewModel()) {
    val uiState by monitorViewModel.uiState.collectAsStateWithLifecycle()
    val samples by monitorViewModel.historySamples.collectAsStateWithLifecycle()
    val mediaUsage by monitorViewModel.mediaUsage.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var currentScreen by rememberSaveable { mutableStateOf(AppScreen.OVERVIEW) }
    var selectedDetail by rememberSaveable { mutableStateOf<DeviceDetail?>(null) }
    var showReport by rememberSaveable { mutableStateOf(false) }
    var pendingAlert by remember { mutableStateOf<AlertKind?>(null) }
    var notificationDenied by rememberSaveable { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val alert = pendingAlert
        if (granted && alert != null) {
            monitorViewModel.updateSettings(withAlert(uiState.settings, alert, enabled = true))
            notificationDenied = false
        } else if (!granted) {
            notificationDenied = true
        }
        pendingAlert = null
    }
    val mediaPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        monitorViewModel.refreshMediaUsage()
    }

    fun openDetail(detail: DeviceDetail) {
        selectedDetail = detail
        if (detail == DeviceDetail.STORAGE) monitorViewModel.refreshMediaUsage()
    }

    fun requestMediaAccess() {
        mediaPermissionLauncher.launch(MediaStoragePermissions.requestedPermissions())
    }

    fun openSystemSettings(action: String) {
        try {
            context.startActivity(Intent(action))
        } catch (_: ActivityNotFoundException) {
            context.startActivity(Intent(Settings.ACTION_SETTINGS))
        }
    }

    fun toggleAlert(alert: AlertKind, enabled: Boolean) {
        if (!enabled) {
            monitorViewModel.updateSettings(withAlert(uiState.settings, alert, enabled = false))
            notificationDenied = false
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            pendingAlert = alert
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            monitorViewModel.updateSettings(withAlert(uiState.settings, alert, enabled = true))
            notificationDenied = false
        }
    }

    LaunchedEffect(lifecycleOwner, monitorViewModel) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            coroutineScope {
                launch {
                    monitorViewModel.systemChanges.collect { monitorViewModel.refresh() }
                }
                launch {
                    monitorViewModel.refresh()
                    while (true) {
                        delay(5 * 60_000L)
                        monitorViewModel.refresh()
                    }
                }
            }
        }
    }

    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    val darkMode = when (uiState.settings.theme) {
        AppTheme.SYSTEM -> systemDark
        AppTheme.LIGHT -> false
        AppTheme.DARK -> true
    }
    val colorScheme = if (darkMode) {
        darkColorScheme(
            primary = Color(0xFFB7F36C),
            onPrimary = Color(0xFF172923),
            secondary = Color(0xFFB7F36C),
            background = Color(0xFF101713),
            surface = Color(0xFF1B2720),
            onSurface = Color(0xFFE8F0E9),
            surfaceVariant = Color(0xFF2A382F),
            onSurfaceVariant = Color(0xFFB5C1B8),
            primaryContainer = Color(0xFF20372C),
            onPrimaryContainer = Color(0xFFF4F8F4),
            secondaryContainer = Color(0xFF293A2D),
            onSecondaryContainer = Color(0xFFE6F0E3),
            error = Color(0xFFFF8B74),
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF4B6C35),
            onPrimary = Color(0xFFFFFFFF),
            secondary = Color(0xFF8DBA51),
            background = Color(0xFFF3F5F0),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF172923),
            surfaceVariant = Color(0xFFE6EBE3),
            onSurfaceVariant = Color(0xFF75827B),
            primaryContainer = Color(0xFF172923),
            onPrimaryContainer = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFE7F0DD),
            onSecondaryContainer = Color(0xFF172923),
            error = Color(0xFFB3261E),
        )
    }

    SideEffect {
        val activity = view.context as? Activity
        val window = activity?.window
        if (window != null) {
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkMode
                isAppearanceLightNavigationBars = !darkMode
            }
        }
    }

    MaterialTheme(colorScheme = colorScheme) {
        Surface(modifier = Modifier.fillMaxSize(), color = UiPalette.canvas) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    NavigationBar {
                        destinations.forEach { destination ->
                            NavigationBarItem(
                                selected = currentScreen == destination.screen,
                                onClick = {
                                    selectedDetail = null
                                    currentScreen = destination.screen
                                },
                                icon = {
                                    androidx.compose.material3.Icon(
                                        imageVector = destination.icon,
                                        contentDescription = null,
                                    )
                                },
                                label = { androidx.compose.material3.Text(stringResource(destination.labelResource)) },
                                alwaysShowLabel = true,
                            )
                        }
                    }
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    when (currentScreen) {
                        AppScreen.OVERVIEW -> {
                            OverviewScreen(
                                snapshot = uiState.snapshot,
                                isRefreshing = uiState.isRefreshing,
                                hasRefreshError = uiState.hasRefreshError,
                                onRefresh = { coroutineScope.launch { monitorViewModel.refresh() } },
                                onOpenReport = { showReport = true },
                                onOpenBattery = { openDetail(DeviceDetail.BATTERY) },
                                onOpenStorage = { openDetail(DeviceDetail.STORAGE) },
                                onOpenRam = { openDetail(DeviceDetail.RAM) },
                                onOpenNetwork = { openDetail(DeviceDetail.NETWORK) },
                                onOpenDevice = { openDetail(DeviceDetail.DEVICE) },
                                onOpenSensors = {
                                    selectedDetail = null
                                    currentScreen = AppScreen.SENSORS
                                },
                            )
                            val detail = selectedDetail
                            val snapshot = uiState.snapshot
                            if (detail != null && snapshot != null) {
                                ModalBottomSheet(
                                    onDismissRequest = { selectedDetail = null },
                                    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                                    containerColor = UiPalette.canvas,
                                ) {
                                    DeviceDetailScreen(
                                        detail = detail,
                                        snapshot = snapshot,
                                        mediaUsage = mediaUsage,
                                        isRefreshing = uiState.isRefreshing,
                                        onBack = { selectedDetail = null },
                                        onRefresh = { coroutineScope.launch { monitorViewModel.refresh() } },
                                        onRequestMediaAccess = ::requestMediaAccess,
                                        onRefreshMediaUsage = monitorViewModel::refreshMediaUsage,
                                        onOpenApplicationSettings = {
                                            openSystemSettings(Settings.ACTION_APPLICATION_SETTINGS)
                                        },
                                        onOpenNetworkSettings = {
                                            openSystemSettings(Settings.ACTION_WIFI_SETTINGS)
                                        },
                                    )
                                }
                            }
                        }

                        AppScreen.HISTORY -> HistoryScreen(
                            enabled = uiState.settings.saveHistory,
                            samples = samples,
                            onOpenSettings = { currentScreen = AppScreen.SETTINGS },
                        )

                        AppScreen.SENSORS -> SensorsScreen()

                        AppScreen.SETTINGS -> SettingsScreen(
                            settings = uiState.settings,
                            notificationDenied = notificationDenied,
                            onSettingsChange = monitorViewModel::updateSettings,
                            onToggleAlert = ::toggleAlert,
                            onClearHistory = {
                                coroutineScope.launch {
                                    monitorViewModel.clearHistory()
                                    snackbarHostState.showSnackbar(context.getString(R.string.history_deleted))
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    val reportSnapshot = uiState.snapshot
    if (showReport && reportSnapshot != null) {
        DiagnosticReportDialog(
            snapshot = reportSnapshot,
            onDismiss = { showReport = false },
        )
    }
}

private fun withAlert(settings: UserSettings, alert: AlertKind, enabled: Boolean): UserSettings = when (alert) {
    AlertKind.LOW_BATTERY -> settings.copy(lowBatteryAlerts = enabled)
    AlertKind.HIGH_TEMPERATURE -> settings.copy(highTemperatureAlerts = enabled)
}
