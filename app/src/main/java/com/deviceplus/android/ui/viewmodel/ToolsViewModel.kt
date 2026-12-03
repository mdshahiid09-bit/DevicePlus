package com.deviceplus.android.ui.viewmodel

import android.app.Application
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.deviceplus.android.DevicePlusApp
import com.deviceplus.android.data.local.entity.GameProfileEntity
import com.deviceplus.android.data.local.entity.GamingSessionEntity
import com.deviceplus.android.domain.model.AdvancedControlResult
import com.deviceplus.android.domain.model.DeviceFileItem
import com.deviceplus.android.domain.model.DeviceSpecSummary
import com.deviceplus.android.domain.model.DuplicateGroup
import com.deviceplus.android.domain.model.InstalledAppInfo
import com.deviceplus.android.domain.model.LatencyTestResult
import com.deviceplus.android.domain.model.NetworkSnapshot
import com.deviceplus.android.domain.model.PermissionAuditItem
import com.deviceplus.android.domain.model.SensorReadingItem
import com.deviceplus.android.domain.model.SpeedProbeResult
import com.deviceplus.android.domain.model.StorageOverview
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class ToolsViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as DevicePlusApp).container
    private val perfRepo = container.performanceRepository
    private val appsRepo = container.appsNetworkDeviceRepository
    private val thermalRepo = container.thermalBatteryRepository
    private val shizukuManager = container.shizukuManager
    private val db = container.database
    private val sensorManager = application.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    // Storage
    private val _storageOverview = MutableStateFlow<StorageOverview?>(null)
    val storageOverview: StateFlow<StorageOverview?> = _storageOverview.asStateFlow()

    private val _largeFiles = MutableStateFlow<List<DeviceFileItem>>(emptyList())
    val largeFiles: StateFlow<List<DeviceFileItem>> = _largeFiles.asStateFlow()

    private val _duplicates = MutableStateFlow<List<DuplicateGroup>>(emptyList())
    val duplicates: StateFlow<List<DuplicateGroup>> = _duplicates.asStateFlow()

    private val _isScanningStorage = MutableStateFlow(false)
    val isScanningStorage: StateFlow<Boolean> = _isScanningStorage.asStateFlow()

    // Apps & Games
    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _isLoadingApps = MutableStateFlow(false)
    val isLoadingApps: StateFlow<Boolean> = _isLoadingApps.asStateFlow()

    val gameProfiles: StateFlow<List<GameProfileEntity>> = db.gameProfileDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val gamingSessions: StateFlow<List<GamingSessionEntity>> = db.gamingSessionDao().observeRecent(30)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active Gaming Session
    private val _activeGamePackage = MutableStateFlow<String?>(null)
    val activeGamePackage: StateFlow<String?> = _activeGamePackage.asStateFlow()

    private val _activeGameName = MutableStateFlow<String?>(null)
    val activeGameName: StateFlow<String?> = _activeGameName.asStateFlow()

    private val _activeSessionElapsedMs = MutableStateFlow(0L)
    val activeSessionElapsedMs: StateFlow<Long> = _activeSessionElapsedMs.asStateFlow()

    private var sessionStartMs: Long = 0L
    private var sessionStartBattery: Int = 0
    private var sessionPeakTemp: Float? = null
    private var sessionDndUsed: Boolean = false

    // Network
    private val _networkSnapshot = MutableStateFlow(appsRepo.readNetworkSnapshot())
    val networkSnapshot: StateFlow<NetworkSnapshot> = _networkSnapshot.asStateFlow()

    private val _latencyResult = MutableStateFlow<LatencyTestResult?>(null)
    val latencyResult: StateFlow<LatencyTestResult?> = _latencyResult.asStateFlow()

    private val _speedProbeResult = MutableStateFlow<SpeedProbeResult?>(null)
    val speedProbeResult: StateFlow<SpeedProbeResult?> = _speedProbeResult.asStateFlow()

    private val _isTestingNetwork = MutableStateFlow(false)
    val isTestingNetwork: StateFlow<Boolean> = _isTestingNetwork.asStateFlow()

    // Device Info & Permissions
    private val _deviceSpec = MutableStateFlow(appsRepo.getDeviceSpecSummary())
    val deviceSpec: StateFlow<DeviceSpecSummary> = _deviceSpec.asStateFlow()

    private val _permissionAudit = MutableStateFlow(appsRepo.getPermissionAudit())
    val permissionAudit: StateFlow<List<PermissionAuditItem>> = _permissionAudit.asStateFlow()

    // Sensors
    private val _sensors = MutableStateFlow(appsRepo.getDetectedSensors())
    val sensors: StateFlow<List<SensorReadingItem>> = _sensors.asStateFlow()

    private val _liveSensorValues = MutableStateFlow<Map<Int, List<Float>>>(emptyMap())
    val liveSensorValues: StateFlow<Map<Int, List<Float>>> = _liveSensorValues.asStateFlow()

    private var activeSensorListener: SensorEventListener? = null

    // Shizuku Advanced Results
    private val _advancedResults = MutableStateFlow<List<AdvancedControlResult>>(emptyList())
    val advancedResults: StateFlow<List<AdvancedControlResult>> = _advancedResults.asStateFlow()

    fun loadStorageAndFiles() {
        viewModelScope.launch {
            _isScanningStorage.value = true
            _storageOverview.value = perfRepo.readStorageOverview()
            val files = perfRepo.discoverLargeAndDownloadFiles()
            _largeFiles.value = files
            _duplicates.value = perfRepo.findDuplicateFiles(files.take(60))
            _isScanningStorage.value = false
        }
    }

    fun deleteFile(item: DeviceFileItem) {
        viewModelScope.launch {
            if (perfRepo.deleteUserConfirmedFile(item.uriString)) {
                loadStorageAndFiles()
            }
        }
    }

    fun loadInstalledApps() {
        viewModelScope.launch {
            _isLoadingApps.value = true
            _installedApps.value = appsRepo.getInstalledApps(includeStorageStats = true)
            _isLoadingApps.value = false
        }
    }

    fun launchApp(packageName: String) = appsRepo.launchApp(packageName)
    fun openAppSettings(packageName: String) = appsRepo.openAppSettings(packageName)
    fun uninstallApp(packageName: String) = appsRepo.requestUninstallApp(packageName)

    fun saveGameProfile(profile: GameProfileEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            db.gameProfileDao().upsert(profile)
        }
    }

    fun startGamingSession(packageName: String, gameName: String, enableDnd: Boolean) {
        if (_activeGamePackage.value != null) return
        val bat = thermalRepo.readBatterySnapshot()
        sessionStartMs = System.currentTimeMillis()
        sessionStartBattery = bat.percentage
        sessionPeakTemp = bat.tempCelsius
        sessionDndUsed = if (enableDnd) appsRepo.setDndEnabled(true) else false
        _activeGamePackage.value = packageName
        _activeGameName.value = gameName
        _activeSessionElapsedMs.value = 0L

        viewModelScope.launch {
            while (_activeGamePackage.value != null && isActive) {
                val nowBat = thermalRepo.readBatterySnapshot()
                val curTemp = nowBat.tempCelsius
                if (curTemp != null && (sessionPeakTemp == null || curTemp > sessionPeakTemp!!)) {
                    sessionPeakTemp = curTemp
                }
                _activeSessionElapsedMs.value = System.currentTimeMillis() - sessionStartMs
                delay(1000L)
            }
        }
    }

    fun stopGamingSession() {
        val pkg = _activeGamePackage.value ?: return
        val name = _activeGameName.value ?: pkg
        val endMs = System.currentTimeMillis()
        val endBat = thermalRepo.readBatterySnapshot().percentage
        if (sessionDndUsed) {
            appsRepo.setDndEnabled(false)
        }
        _activeGamePackage.value = null
        _activeGameName.value = null
        _activeSessionElapsedMs.value = 0L

        viewModelScope.launch(Dispatchers.IO) {
            db.gamingSessionDao().insert(
                GamingSessionEntity(
                    packageName = pkg,
                    gameName = name,
                    startTimeMillis = sessionStartMs,
                    endTimeMillis = endMs,
                    startBatteryPercent = sessionStartBattery,
                    endBatteryPercent = endBat,
                    peakBatteryTempC = sessionPeakTemp,
                    dndEnabled = sessionDndUsed
                )
            )
        }
    }

    fun refreshNetwork() {
        _networkSnapshot.value = appsRepo.readNetworkSnapshot()
    }

    fun runNetworkDiagnostics() {
        viewModelScope.launch {
            _isTestingNetwork.value = true
            _networkSnapshot.value = appsRepo.readNetworkSnapshot()
            _latencyResult.value = appsRepo.testTcpLatency()
            _speedProbeResult.value = appsRepo.runDownloadSpeedProbe()
            _isTestingNetwork.value = false
        }
    }

    fun refreshDeviceAndPermissions() {
        _deviceSpec.value = appsRepo.getDeviceSpecSummary()
        _permissionAudit.value = appsRepo.getPermissionAudit()
    }

    fun startSensorMonitoring() {
        stopSensorMonitoring()
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val current = _liveSensorValues.value.toMutableMap()
                current[event.sensor.type] = event.values.take(3)
                _liveSensorValues.value = current
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        activeSensorListener = listener
        val targetTypes = listOf(
            Sensor.TYPE_ACCELEROMETER,
            Sensor.TYPE_GYROSCOPE,
            Sensor.TYPE_PROXIMITY,
            Sensor.TYPE_LIGHT,
            Sensor.TYPE_MAGNETIC_FIELD
        )
        for (type in targetTypes) {
            sensorManager.getDefaultSensor(type)?.let { sensor ->
                sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
            }
        }
    }

    fun stopSensorMonitoring() {
        activeSensorListener?.let { sensorManager.unregisterListener(it) }
        activeSensorListener = null
    }

    fun requestShizukuPermission(): Boolean = shizukuManager.requestPermission()

    fun refreshShizuku() {
        shizukuManager.refreshState()
    }

    fun runShizukuForceStop(packageName: String) {
        viewModelScope.launch {
            val res = shizukuManager.forceStopPackage(packageName)
            _advancedResults.value = listOf(res) + _advancedResults.value.take(19)
        }
    }

    fun runShizukuPackageToggle(packageName: String, enable: Boolean) {
        viewModelScope.launch {
            val res = shizukuManager.setPackageEnabled(packageName, enable)
            _advancedResults.value = listOf(res) + _advancedResults.value.take(19)
            loadInstalledApps()
        }
    }

    fun runShizukuPackageDiagnostics(packageName: String) {
        viewModelScope.launch {
            val res = shizukuManager.getPackageDiagnostics(packageName)
            _advancedResults.value = listOf(res) + _advancedResults.value.take(19)
        }
    }

    fun runShizukuThermalDump() {
        viewModelScope.launch {
            val res = shizukuManager.getSystemThermalDump()
            _advancedResults.value = listOf(res) + _advancedResults.value.take(19)
        }
    }

    fun runShizukuSettingUpdate(key: String, value: String) {
        viewModelScope.launch {
            val res = shizukuManager.putSystemSetting(key, value)
            _advancedResults.value = listOf(res) + _advancedResults.value.take(19)
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopSensorMonitoring()
    }
}
