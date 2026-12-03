package com.deviceplus.android

import android.app.Application
import com.deviceplus.android.data.local.DevicePlusDatabase
import com.deviceplus.android.data.local.preferences.PreferencesRepository
import com.deviceplus.android.data.shizuku.ShizukuManager
import com.deviceplus.android.data.system.AppsNetworkDeviceRepository
import com.deviceplus.android.data.system.PerformanceRepository
import com.deviceplus.android.data.system.ThermalBatteryRepository
import com.deviceplus.android.domain.engine.SmartCoolingEngine
import com.deviceplus.android.worker.WorkScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AppContainer(app: Application) {
    val database = DevicePlusDatabase.getInstance(app)
    val preferencesRepository = PreferencesRepository(app)
    val shizukuManager = ShizukuManager(app)
    val thermalBatteryRepository = ThermalBatteryRepository(app)
    val performanceRepository = PerformanceRepository(app)
    val appsNetworkDeviceRepository = AppsNetworkDeviceRepository(app, performanceRepository)
    val smartCoolingEngine = SmartCoolingEngine(
        context = app,
        thermalBatteryRepository = thermalBatteryRepository,
        performanceRepository = performanceRepository,
        appsRepo = appsNetworkDeviceRepository,
        shizukuManager = shizukuManager,
        optimizationLogDao = database.optimizationLogDao()
    )
}

class DevicePlusApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.shizukuManager.registerListeners()

        appScope.launch {
            val prefs = container.preferencesRepository.preferencesFlow.first()
            if (prefs.notificationsEnabled) {
                WorkScheduler.schedulePeriodicMonitoring(
                    this@DevicePlusApp,
                    prefs.monitoringIntervalMinutes
                )
            }
        }
    }
}
