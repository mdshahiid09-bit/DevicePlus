package com.deviceplus.android.domain.engine

import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.deviceplus.android.data.local.dao.OptimizationLogDao
import com.deviceplus.android.data.local.entity.OptimizationLogEntity
import com.deviceplus.android.data.shizuku.ShizukuManager
import com.deviceplus.android.data.system.AppsNetworkDeviceRepository
import com.deviceplus.android.data.system.PerformanceRepository
import com.deviceplus.android.data.system.ThermalBatteryRepository
import com.deviceplus.android.domain.model.CoolingActionResult
import com.deviceplus.android.domain.model.CoolingActionType
import com.deviceplus.android.domain.model.CoolingExecutionSummary
import com.deviceplus.android.domain.model.CoolingRecommendation
import com.deviceplus.android.domain.model.ShizukuConnectionStatus
import com.deviceplus.android.domain.model.ThermalStatusLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SmartCoolingEngine(
    private val context: Context,
    private val thermalBatteryRepository: ThermalBatteryRepository,
    private val performanceRepository: PerformanceRepository,
    private val appsRepo: AppsNetworkDeviceRepository,
    private val shizukuManager: ShizukuManager,
    private val optimizationLogDao: OptimizationLogDao
) {
    suspend fun analyzeRecommendations(): List<CoolingRecommendation> = withContext(Dispatchers.IO) {
        val thermal = thermalBatteryRepository.readThermalReading()
        val battery = thermalBatteryRepository.readBatterySnapshot()
        val memory = performanceRepository.readMemorySnapshot()
        val shizuku = shizukuManager.refreshState()

        val recommendations = mutableListOf<CoolingRecommendation>()

        if (!battery.isPowerSaveMode) {
            recommendations.add(
                CoolingRecommendation(
                    id = "rec_battery_saver",
                    title = "Enable Battery Saver",
                    description = "Reduces background sync, CPU boost, and visual effects via Android PowerManager settings.",
                    actionType = CoolingActionType.OPEN_BATTERY_SAVER_SETTINGS,
                    requiresShizuku = false,
                    isSupportedOnDevice = true
                )
            )
        }

        recommendations.add(
            CoolingRecommendation(
                id = "rec_brightness",
                title = "Lower Screen Brightness & Timeout",
                description = "Display backlight is a primary heat source. Open Display settings to reduce brightness or screen timeout.",
                actionType = CoolingActionType.OPEN_DISPLAY_BRIGHTNESS_SETTINGS,
                requiresShizuku = false,
                isSupportedOnDevice = true
            )
        )

        val memUsedPercent = if (memory.systemTotalBytes > 0) {
            (memory.systemUsedBytes * 100f / memory.systemTotalBytes).toInt()
        } else 0

        recommendations.add(
            CoolingRecommendation(
                id = "rec_app_usage",
                title = "Review High-Usage Apps (RAM $memUsedPercent%)",
                description = "Inspect battery-heavy or background apps in Android Battery Usage settings.",
                actionType = CoolingActionType.OPEN_APP_USAGE_SETTINGS,
                requiresShizuku = false,
                isSupportedOnDevice = true
            )
        )

        val hasDnd = appsRepo.hasDndPolicyAccess()
        recommendations.add(
            CoolingRecommendation(
                id = "rec_dnd",
                title = "Enable Do Not Disturb",
                description = "Minimizes wakeups from incoming notifications while the device cools down.",
                actionType = CoolingActionType.ENABLE_DND_MODE,
                requiresShizuku = false,
                isSupportedOnDevice = hasDnd,
                unsupportedReason = if (hasDnd) null else "Requires Do Not Disturb Policy access."
            )
        )

        val shizukuReady = shizuku.status == ShizukuConnectionStatus.CONNECTED
        val userApps = if (shizukuReady) {
            appsRepo.getInstalledApps(includeStorageStats = false)
                .filter { !it.isSystemApp && it.packageName != context.packageName && it.isEnabled }
                .take(5)
                .map { it.packageName }
        } else emptyList()

        recommendations.add(
            CoolingRecommendation(
                id = "rec_shizuku_stop",
                title = "Force-Stop Selected Background Apps (Shizuku)",
                description = if (shizukuReady) {
                    "Stop ${userApps.size} non-system background packages via Shizuku ActivityManager."
                } else {
                    "Requires Shizuku connection and permission to force-stop background apps."
                },
                actionType = CoolingActionType.SHIZUKU_FORCE_STOP_APPS,
                requiresShizuku = true,
                isSupportedOnDevice = shizukuReady && userApps.isNotEmpty(),
                unsupportedReason = when {
                    !shizukuReady -> shizuku.compatibilityNote
                    userApps.isEmpty() -> "No eligible user packages selected."
                    else -> null
                },
                targetPackages = userApps,
                selectedByUser = shizukuReady
            )
        )

        if (thermal.isCharging && (thermal.batteryTempCelsius ?: 0f) >= 39.0f) {
            // Keep all recommendations clear and honest
        }

        recommendations
    }

    suspend fun executeApprovedActions(
        approved: List<CoolingRecommendation>
    ): CoolingExecutionSummary = withContext(Dispatchers.IO) {
        val initialThermal = thermalBatteryRepository.readThermalReading()
        val results = mutableListOf<CoolingActionResult>()
        val shizukuConnected = shizukuManager.refreshState().status == ShizukuConnectionStatus.CONNECTED

        for (rec in approved.filter { it.selectedByUser }) {
            val result = when (rec.actionType) {
                CoolingActionType.OPEN_BATTERY_SAVER_SETTINGS -> {
                    val launched = launchSettingsIntent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
                    CoolingActionResult(
                        rec.id,
                        rec.title,
                        attempted = true,
                        succeeded = launched,
                        verifiedDetail = if (launched) "Opened Android Battery Saver settings for user confirmation."
                        else "Battery Saver settings screen unavailable on this device."
                    )
                }
                CoolingActionType.OPEN_DISPLAY_BRIGHTNESS_SETTINGS -> {
                    val launched = launchSettingsIntent(Settings.ACTION_DISPLAY_SETTINGS)
                    CoolingActionResult(
                        rec.id,
                        rec.title,
                        attempted = true,
                        succeeded = launched,
                        verifiedDetail = if (launched) "Opened Display settings to adjust brightness/timeout."
                        else "Display settings screen unavailable."
                    )
                }
                CoolingActionType.OPEN_APP_USAGE_SETTINGS -> {
                    val launched = launchSettingsIntent(Intent.ACTION_POWER_USAGE_SUMMARY)
                        || launchSettingsIntent(Settings.ACTION_APPLICATION_SETTINGS)
                    CoolingActionResult(
                        rec.id,
                        rec.title,
                        attempted = true,
                        succeeded = launched,
                        verifiedDetail = if (launched) "Opened Android Battery/App usage screen."
                        else "Unable to open battery usage settings."
                    )
                }
                CoolingActionType.ENABLE_DND_MODE -> {
                    if (!appsRepo.hasDndPolicyAccess()) {
                        CoolingActionResult(rec.id, rec.title, false, false, "DND Policy access not granted.")
                    } else {
                        val ok = appsRepo.setDndEnabled(true)
                        CoolingActionResult(
                            rec.id,
                            rec.title,
                            attempted = true,
                            succeeded = ok,
                            verifiedDetail = if (ok) "Do Not Disturb enabled via NotificationManager." else "Failed to enable DND."
                        )
                    }
                }
                CoolingActionType.SHIZUKU_FORCE_STOP_APPS -> {
                    if (!shizukuConnected) {
                        CoolingActionResult(rec.id, rec.title, false, false, "Shizuku is not connected.")
                    } else if (rec.targetPackages.isEmpty()) {
                        CoolingActionResult(rec.id, rec.title, false, false, "No target packages specified.")
                    } else {
                        var stoppedCount = 0
                        for (pkg in rec.targetPackages) {
                            if (shizukuManager.forceStopPackage(pkg).succeeded) {
                                stoppedCount++
                            }
                        }
                        CoolingActionResult(
                            rec.id,
                            rec.title,
                            attempted = true,
                            succeeded = stoppedCount > 0,
                            verifiedDetail = "Force-stopped $stoppedCount of ${rec.targetPackages.size} selected packages via Shizuku."
                        )
                    }
                }
                CoolingActionType.SHIZUKU_TRIM_CACHES -> {
                    CoolingActionResult(rec.id, rec.title, false, false, "Unsupported operation on Android 14 without root.")
                }
            }

            results.add(result)
            optimizationLogDao.insert(
                OptimizationLogEntity(
                    timestampMillis = System.currentTimeMillis(),
                    actionTitle = rec.title,
                    modeLabel = if (rec.requiresShizuku) "Advanced (Shizuku)" else "Standard",
                    succeeded = result.succeeded,
                    resultSummary = result.verifiedDetail
                )
            )
        }

        val note = buildString {
            append("Executed ${results.count { it.succeeded }} of ${results.size} selected actions. ")
            if (initialThermal.isCharging && (initialThermal.batteryTempCelsius ?: 0f) >= 39.0f) {
                append("Device is currently charging while warm; unplugging or pausing fast charging helps physical heat dissipation.")
            } else if (initialThermal.thermalStatus == ThermalStatusLevel.NONE) {
                append("Thermal status is currently Normal.")
            } else {
                append("Software actions reduce background load; physical cooling takes several minutes.")
            }
        }

        CoolingExecutionSummary(
            executedAtMillis = System.currentTimeMillis(),
            initialBatteryTempC = initialThermal.batteryTempCelsius,
            initialThermalStatus = initialThermal.thermalStatus,
            results = results,
            note = note
        )
    }

    private fun launchSettingsIntent(action: String): Boolean {
        val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
