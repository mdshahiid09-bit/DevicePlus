package com.deviceplus.android.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.deviceplus.android.R
import com.deviceplus.android.data.local.DevicePlusDatabase
import com.deviceplus.android.data.local.entity.BatteryLogEntity
import com.deviceplus.android.data.local.entity.MemoryLogEntity
import com.deviceplus.android.data.local.entity.ThermalLogEntity
import com.deviceplus.android.data.local.preferences.PreferencesRepository
import com.deviceplus.android.data.system.PerformanceRepository
import com.deviceplus.android.data.system.ThermalBatteryRepository
import kotlinx.coroutines.flow.first

class DeviceMonitorWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    companion object {
        const val CHANNEL_ID = "device_plus_alerts"
        private const val NOTIF_THERMAL_ID = 2001
        private const val NOTIF_STORAGE_ID = 2002
        private const val NOTIF_CHARGING_ID = 2003
    }

    override suspend fun doWork(): Result {
        val db = DevicePlusDatabase.getInstance(applicationContext)
        val prefsRepo = PreferencesRepository(applicationContext)
        val prefs = prefsRepo.preferencesFlow.first()

        val thermalRepo = ThermalBatteryRepository(applicationContext)
        val perfRepo = PerformanceRepository(applicationContext)

        val thermal = thermalRepo.readThermalReading()
        val battery = thermalRepo.readBatterySnapshot()
        val memory = perfRepo.readMemorySnapshot()

        db.thermalLogDao().insert(
            ThermalLogEntity(
                timestampMillis = thermal.timestampMillis,
                batteryTempC = thermal.batteryTempCelsius,
                thermalStatusLabel = thermal.thermalStatus.label,
                thermalStatusRank = thermal.thermalStatus.severityRank,
                isCharging = thermal.isCharging
            )
        )
        db.batteryLogDao().insert(
            BatteryLogEntity(
                timestampMillis = battery.timestampMillis,
                percentage = battery.percentage,
                tempCelsius = battery.tempCelsius,
                isCharging = battery.isCharging,
                chargingSource = battery.chargingSource.label,
                voltageMv = battery.voltageMv
            )
        )
        db.memoryLogDao().insert(
            MemoryLogEntity(
                timestampMillis = memory.timestampMillis,
                totalBytes = memory.systemTotalBytes,
                availableBytes = memory.systemAvailableBytes,
                usedBytes = memory.systemUsedBytes,
                isLowMemory = memory.isLowMemory
            )
        )

        if (prefs.notificationsEnabled) {
            val tempC = thermal.batteryTempCelsius
            if (tempC != null && tempC >= prefs.thermalAlertThresholdC) {
                sendAlertNotification(
                    NOTIF_THERMAL_ID,
                    "High Device Temperature (${"%.1f".format(tempC)}°C)",
                    "Thermal status: ${thermal.thermalStatus.label}. Open Smart Cooling to review recommendations."
                )
            }
            if (prefs.chargingAlertEnabled && battery.isCharging && battery.percentage >= 95) {
                sendAlertNotification(
                    NOTIF_CHARGING_ID,
                    "Battery Almost Full (${battery.percentage}%)",
                    "Consider unplugging your ${battery.chargingSource.label} charger."
                )
            }
            val storage = perfRepo.readStorageOverview()
            if (storage.totalBytes > 0L) {
                val usedPct = ((storage.usedBytes * 100.0) / storage.totalBytes).toInt()
                if (usedPct >= prefs.lowStorageAlertPercent) {
                    sendAlertNotification(
                        NOTIF_STORAGE_ID,
                        "Low Internal Storage ($usedPct% used)",
                        "Open Storage Manager to review large or duplicate files."
                    )
                }
            }
        }

        return Result.success()
    }

    private fun sendAlertNotification(id: Int, title: String, body: String) {
        if (ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return

        val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            applicationContext.getString(R.string.channel_alerts_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = applicationContext.getString(R.string.channel_alerts_desc)
        }
        nm.createNotificationChannel(channel)

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_thermostat)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .build()
        nm.notify(id, notification)
    }
}
