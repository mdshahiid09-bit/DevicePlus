package com.deviceplus.android.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "thermal_logs")
data class ThermalLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMillis: Long,
    val batteryTempC: Float?,
    val thermalStatusLabel: String,
    val thermalStatusRank: Int,
    val isCharging: Boolean
)

@Entity(tableName = "battery_logs")
data class BatteryLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMillis: Long,
    val percentage: Int,
    val tempCelsius: Float?,
    val isCharging: Boolean,
    val chargingSource: String,
    val voltageMv: Int?
)

@Entity(tableName = "memory_logs")
data class MemoryLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMillis: Long,
    val totalBytes: Long,
    val availableBytes: Long,
    val usedBytes: Long,
    val isLowMemory: Boolean
)

@Entity(tableName = "gaming_sessions")
data class GamingSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val gameName: String,
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val startBatteryPercent: Int,
    val endBatteryPercent: Int,
    val peakBatteryTempC: Float?,
    val dndEnabled: Boolean
)

@Entity(tableName = "game_profiles")
data class GameProfileEntity(
    @PrimaryKey val packageName: String,
    val gameName: String,
    val enableDndOnLaunch: Boolean = false,
    val thermalWarningThresholdC: Float = 41.0f,
    val notes: String = ""
)

@Entity(tableName = "optimization_logs")
data class OptimizationLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMillis: Long,
    val actionTitle: String,
    val modeLabel: String,
    val succeeded: Boolean,
    val resultSummary: String
)
