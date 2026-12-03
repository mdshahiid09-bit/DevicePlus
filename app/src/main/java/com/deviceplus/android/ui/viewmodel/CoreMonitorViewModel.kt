package com.deviceplus.android.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.deviceplus.android.DevicePlusApp
import com.deviceplus.android.data.local.entity.BatteryLogEntity
import com.deviceplus.android.data.local.entity.MemoryLogEntity
import com.deviceplus.android.data.local.entity.OptimizationLogEntity
import com.deviceplus.android.data.local.entity.ThermalLogEntity
import com.deviceplus.android.domain.model.AccentPreset
import com.deviceplus.android.domain.model.AppThemeMode
import com.deviceplus.android.domain.model.BatterySnapshot
import com.deviceplus.android.domain.model.CoolingExecutionSummary
import com.deviceplus.android.domain.model.CoolingRecommendation
import com.deviceplus.android.domain.model.CpuInfo
import com.deviceplus.android.domain.model.MemorySnapshot
import com.deviceplus.android.domain.model.ShizukuState
import com.deviceplus.android.domain.model.TempUnit
import com.deviceplus.android.domain.model.ThermalReading
import com.deviceplus.android.domain.model.UserPreferences
import com.deviceplus.android.util.Formatters
import com.deviceplus.android.worker.WorkScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class CoreMonitorViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as DevicePlusApp).container
    private val thermalBatteryRepo = container.thermalBatteryRepository
    private val perfRepo = container.performanceRepository
    private val prefsRepo = container.preferencesRepository
    private val coolingEngine = container.smartCoolingEngine
    private val db = container.database

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val shizukuState: StateFlow<ShizukuState> = container.shizukuManager.state

    private val _thermalReading = MutableStateFlow(thermalBatteryRepo.readThermalReading())
    val thermalReading: StateFlow<ThermalReading> = _thermalReading.asStateFlow()

    private val _batterySnapshot = MutableStateFlow(thermalBatteryRepo.readBatterySnapshot())
    val batterySnapshot: StateFlow<BatterySnapshot> = _batterySnapshot.asStateFlow()

    private val _cpuInfo = MutableStateFlow(perfRepo.readCpuInfo())
    val cpuInfo: StateFlow<CpuInfo> = _cpuInfo.asStateFlow()

    private val _memorySnapshot = MutableStateFlow(perfRepo.readMemorySnapshot())
    val memorySnapshot: StateFlow<MemorySnapshot> = _memorySnapshot.asStateFlow()

    private val _coolingRecommendations = MutableStateFlow<List<CoolingRecommendation>>(emptyList())
    val coolingRecommendations: StateFlow<List<CoolingRecommendation>> = _coolingRecommendations.asStateFlow()

    private val _coolingSummary = MutableStateFlow<CoolingExecutionSummary?>(null)
    val coolingSummary: StateFlow<CoolingExecutionSummary?> = _coolingSummary.asStateFlow()

    private val _isCoolingRunning = MutableStateFlow(false)
    val isCoolingRunning: StateFlow<Boolean> = _isCoolingRunning.asStateFlow()

    val thermalHistory: StateFlow<List<ThermalLogEntity>> = db.thermalLogDao().observeRecent(60)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val batteryHistory: StateFlow<List<BatteryLogEntity>> = db.batteryLogDao().observeRecent(60)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val memoryHistory: StateFlow<List<MemoryLogEntity>> = db.memoryLogDao().observeRecent(60)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val optimizationHistory: StateFlow<List<OptimizationLogEntity>> = db.optimizationLogDao().observeRecent(60)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        startLiveTelemetryLoop()
    }

    private fun startLiveTelemetryLoop() {
        viewModelScope.launch(Dispatchers.IO) {
            while (isActive) {
                refreshLiveReadings()
                delay(3000L)
            }
        }
    }

    fun refreshLiveReadings() {
        viewModelScope.launch(Dispatchers.IO) {
            _thermalReading.value = thermalBatteryRepo.readThermalReading()
            _batterySnapshot.value = thermalBatteryRepo.readBatterySnapshot()
            _cpuInfo.value = perfRepo.readCpuInfo()
            _memorySnapshot.value = perfRepo.readMemorySnapshot()
            container.shizukuManager.refreshState()
        }
    }

    fun recordCurrentSnapshotToHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            val t = thermalBatteryRepo.readThermalReading()
            val b = thermalBatteryRepo.readBatterySnapshot()
            val m = perfRepo.readMemorySnapshot()
            db.thermalLogDao().insert(
                ThermalLogEntity(
                    timestampMillis = t.timestampMillis,
                    batteryTempC = t.batteryTempCelsius,
                    thermalStatusLabel = t.thermalStatus.label,
                    thermalStatusRank = t.thermalStatus.severityRank,
                    isCharging = t.isCharging
                )
            )
            db.batteryLogDao().insert(
                BatteryLogEntity(
                    timestampMillis = b.timestampMillis,
                    percentage = b.percentage,
                    tempCelsius = b.tempCelsius,
                    isCharging = b.isCharging,
                    chargingSource = b.chargingSource.label,
                    voltageMv = b.voltageMv
                )
            )
            db.memoryLogDao().insert(
                MemoryLogEntity(
                    timestampMillis = m.timestampMillis,
                    totalBytes = m.systemTotalBytes,
                    availableBytes = m.systemAvailableBytes,
                    usedBytes = m.systemUsedBytes,
                    isLowMemory = m.isLowMemory
                )
            )
        }
    }

    fun loadCoolingRecommendations() {
        viewModelScope.launch {
            _coolingSummary.value = null
            _coolingRecommendations.value = coolingEngine.analyzeRecommendations()
        }
    }

    fun toggleCoolingRecommendation(id: String) {
        _coolingRecommendations.value = _coolingRecommendations.value.map {
            if (it.id == id && it.isSupportedOnDevice) it.copy(selectedByUser = !it.selectedByUser) else it
        }
    }

    fun runSmartCooling() {
        viewModelScope.launch {
            _isCoolingRunning.value = true
            _coolingSummary.value = coolingEngine.executeApprovedActions(_coolingRecommendations.value)
            refreshLiveReadings()
            _isCoolingRunning.value = false
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch { prefsRepo.setOnboardingCompleted(true) }
    }

    fun updateThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun updateAccentPreset(preset: AccentPreset) {
        viewModelScope.launch { prefsRepo.setAccentPreset(preset) }
    }

    fun updateTempUnit(unit: TempUnit) {
        viewModelScope.launch { prefsRepo.setTempUnit(unit) }
    }

    fun updateMonitoringInterval(minutes: Int) {
        viewModelScope.launch {
            prefsRepo.setMonitoringIntervalMinutes(minutes)
            if (preferences.value.notificationsEnabled) {
                WorkScheduler.schedulePeriodicMonitoring(getApplication(), minutes)
            }
        }
    }

    fun updateThermalThreshold(celsius: Float) {
        viewModelScope.launch { prefsRepo.setThermalAlertThresholdC(celsius) }
    }

    fun updateLowStorageThreshold(percent: Int) {
        viewModelScope.launch { prefsRepo.setLowStorageAlertPercent(percent) }
    }

    fun updateNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setNotificationsEnabled(enabled)
            if (enabled) {
                WorkScheduler.schedulePeriodicMonitoring(
                    getApplication(),
                    preferences.value.monitoringIntervalMinutes
                )
            } else {
                WorkScheduler.cancelPeriodicMonitoring(getApplication())
            }
        }
    }

    fun updateChargingAlert(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setChargingAlertEnabled(enabled) }
    }

    fun updateBatterySaverReminder(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setBatterySaverReminderEnabled(enabled) }
    }

    fun updateShizukuAdvancedEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setShizukuAdvancedEnabled(enabled) }
    }

    fun updateShizukuToggles(forceStop: Boolean? = null, pkgControl: Boolean? = null, sysSettings: Boolean? = null) {
        viewModelScope.launch { prefsRepo.setShizukuFeatureToggles(forceStop, pkgControl, sysSettings) }
    }

    fun clearAllHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            db.thermalLogDao().clearAll()
            db.batteryLogDao().clearAll()
            db.memoryLogDao().clearAll()
            db.gamingSessionDao().clearAll()
            db.optimizationLogDao().clearAll()
        }
    }

    suspend fun exportSettingsJson(): String = prefsRepo.exportSettingsJson()

    suspend fun restoreSettingsJson(json: String): Result<Unit> = prefsRepo.restoreSettingsFromJson(json)

    suspend fun buildDiagnosticReportMarkdown(): String {
        val t = thermalBatteryRepo.readThermalReading()
        val b = thermalBatteryRepo.readBatterySnapshot()
        val c = perfRepo.readCpuInfo()
        val m = perfRepo.readMemorySnapshot()
        val d = container.appsNetworkDeviceRepository.getDeviceSpecSummary()
        val n = container.appsNetworkDeviceRepository.readNetworkSnapshot()
        val s = container.shizukuManager.refreshState()
        val unit = preferences.value.tempUnit

        return buildString {
            appendLine("# Device Plus Diagnostic Report")
            appendLine("Generated: ${Formatters.formatTimestamp(System.currentTimeMillis())}")
            appendLine()
            appendLine("## Device")
            appendLine("- Model: ${d.manufacturer} ${d.model} (${d.device})")
            appendLine("- Android: ${d.androidVersion} (SDK ${d.sdkInt}, Patch ${d.securityPatch})")
            appendLine("- Uptime: ${Formatters.formatDuration(d.uptimeMillis)}")
            appendLine()
            appendLine("## Thermal & Battery")
            appendLine("- Battery Temp: ${Formatters.formatTemp(t.batteryTempCelsius, unit)}")
            appendLine("- Thermal Status: ${t.thermalStatus.label}")
            appendLine("- Battery Level: ${b.percentage}% (${b.statusLabel}, ${b.chargingSource.label})")
            appendLine("- Battery Health: ${b.health.label}")
            appendLine("- Voltage: ${b.voltageMv?.let { "${it} mV" } ?: "Unavailable"}")
            appendLine()
            appendLine("## CPU & Memory")
            appendLine("- Processor: ${c.processorName} (${c.coreCount} cores, ${c.architecture})")
            appendLine("- System RAM Used: ${Formatters.formatBytes(m.systemUsedBytes)} / ${Formatters.formatBytes(m.systemTotalBytes)}")
            appendLine("- App PSS Memory: ${m.appPssKb} KB")
            appendLine()
            appendLine("## Network & Mode")
            appendLine("- Transport: ${n.transportType} (Validated: ${n.hasValidatedInternet})")
            appendLine("- Shizuku Status: ${s.status.label}")
        }
    }
}
