package com.deviceplus.android.worker

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object WorkScheduler {
    private const val UNIQUE_WORK_NAME = "device_plus_periodic_monitor"

    fun schedulePeriodicMonitoring(context: Context, intervalMinutes: Int) {
        val safeMinutes = intervalMinutes.coerceIn(15, 360).toLong()
        val request = PeriodicWorkRequestBuilder<DeviceMonitorWorker>(
            safeMinutes,
            TimeUnit.MINUTES
        ).build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun cancelPeriodicMonitoring(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
    }
}
