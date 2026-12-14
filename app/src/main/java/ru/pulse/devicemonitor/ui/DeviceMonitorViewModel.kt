package ru.pulse.devicemonitor.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import ru.pulse.devicemonitor.data.DeviceMonitorRepository
import ru.pulse.devicemonitor.data.DeviceSample
import ru.pulse.devicemonitor.data.HistoryRepository
import ru.pulse.devicemonitor.data.MediaStorageRepository
import ru.pulse.devicemonitor.data.MonitorDatabase
import ru.pulse.devicemonitor.data.SettingsStore
import ru.pulse.devicemonitor.data.UserSettings
import ru.pulse.devicemonitor.domain.DeviceSnapshot
import ru.pulse.devicemonitor.domain.MediaStorageSummary
import ru.pulse.devicemonitor.worker.MonitorWorkScheduler


data class MonitorUiState(
    val snapshot: DeviceSnapshot? = null,
    val settings: UserSettings = UserSettings(),
    val isRefreshing: Boolean = false,
    val hasRefreshError: Boolean = false,
)

data class MediaUsageUiState(
    val summary: MediaStorageSummary? = null,
    val isLoading: Boolean = false,
    val hasError: Boolean = false,
)

class DeviceMonitorViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val repository = DeviceMonitorRepository(appContext)
    val systemChanges: Flow<Unit> = repository.observeSystemChanges()
    private val settingsStore = SettingsStore(appContext)
    private val database = MonitorDatabase.get(appContext)
    private val historyRepository = HistoryRepository(database)
    private val mediaStorageRepository = MediaStorageRepository(appContext)
    private val refreshMutex = Mutex()
    private val mediaRefreshMutex = Mutex()

    private val _uiState = MutableStateFlow(
        MonitorUiState(settings = settingsStore.read()),
    )
    val uiState: StateFlow<MonitorUiState> = _uiState.asStateFlow()
    private val _mediaUsage = MutableStateFlow(MediaUsageUiState())
    val mediaUsage: StateFlow<MediaUsageUiState> = _mediaUsage.asStateFlow()

    val historySamples: StateFlow<List<DeviceSample>> = historyRepository.observeRecent()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        MonitorWorkScheduler.sync(appContext, _uiState.value.settings)
        viewModelScope.launch(Dispatchers.IO) { historyRepository.pruneExpired() }
    }

    suspend fun refresh() = refreshMutex.withLock {
        _uiState.value = _uiState.value.copy(isRefreshing = true, hasRefreshError = false)
        try {
            val freshSnapshot = withContext(Dispatchers.IO) { repository.readSnapshot() }
            _uiState.value = _uiState.value.copy(
                snapshot = freshSnapshot,
                hasRefreshError = false,
            )
            if (_uiState.value.settings.saveHistory) {
                withContext(Dispatchers.IO) { historyRepository.recordIfDue(freshSnapshot) }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            _uiState.value = _uiState.value.copy(hasRefreshError = true)
        } finally {
            _uiState.value = _uiState.value.copy(isRefreshing = false)
        }
    }

    fun updateSettings(settings: UserSettings) {
        val previous = _uiState.value.settings
        val safeSettings = settings.copy(
            lowBatteryThreshold = settings.lowBatteryThreshold.coerceIn(5, 50),
            highTemperatureThresholdC = settings.highTemperatureThresholdC.coerceIn(35, 65),
        )
        settingsStore.write(safeSettings)
        _uiState.value = _uiState.value.copy(settings = safeSettings)
        val wasMonitoringEnabled = previous.saveHistory || previous.lowBatteryAlerts || previous.highTemperatureAlerts
        val isMonitoringEnabled = safeSettings.saveHistory || safeSettings.lowBatteryAlerts || safeSettings.highTemperatureAlerts
        if (wasMonitoringEnabled != isMonitoringEnabled) {
            viewModelScope.launch(Dispatchers.IO) {
                MonitorWorkScheduler.sync(appContext, safeSettings)
            }
        }
        if (!previous.saveHistory && safeSettings.saveHistory) {
            viewModelScope.launch { refresh() }
        }
    }

    fun refreshMediaUsage() {
        viewModelScope.launch {
            mediaRefreshMutex.withLock {
                _mediaUsage.value = _mediaUsage.value.copy(isLoading = true, hasError = false)
                try {
                    val summary = withContext(Dispatchers.IO) { mediaStorageRepository.readSummary() }
                    _mediaUsage.value = MediaUsageUiState(summary = summary)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    _mediaUsage.value = _mediaUsage.value.copy(isLoading = false, hasError = true)
                }
            }
        }
    }

    suspend fun clearHistory() = withContext(Dispatchers.IO) {
        historyRepository.clear()
    }
}
