package com.deviceplus.android.data.system

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.PowerManager
import com.deviceplus.android.domain.model.BatteryHealthLevel
import com.deviceplus.android.domain.model.BatterySnapshot
import com.deviceplus.android.domain.model.ChargingSource
import com.deviceplus.android.domain.model.ThermalReading
import com.deviceplus.android.domain.model.ThermalStatusLevel
import com.deviceplus.android.domain.model.ThermalZoneInfo
import java.io.File

class ThermalBatteryRepository(private val context: Context) {

    private val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    private val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager

    fun readBatterySnapshot(): BatterySnapshot {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100)
        else batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)

        val tempTenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE) ?: Int.MIN_VALUE
        val tempC = if (tempTenths != Int.MIN_VALUE && tempTenths > -500 && tempTenths < 1500) {
            tempTenths / 10.0f
        } else null

        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
            ?: BatteryManager.BATTERY_STATUS_UNKNOWN
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        val statusLabel = when (status) {
            BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
            BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
            BatteryManager.BATTERY_STATUS_FULL -> "Full"
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not Charging"
            else -> "Unknown"
        }

        val plugged = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val source = when {
            !isCharging && plugged == 0 -> ChargingSource.NONE
            (plugged and BatteryManager.BATTERY_PLUGGED_AC) != 0 -> ChargingSource.AC
            (plugged and BatteryManager.BATTERY_PLUGGED_USB) != 0 -> ChargingSource.USB
            (plugged and BatteryManager.BATTERY_PLUGGED_WIRELESS) != 0 -> ChargingSource.WIRELESS
            (plugged and BatteryManager.BATTERY_PLUGGED_DOCK) != 0 -> ChargingSource.DOCK
            plugged != 0 -> ChargingSource.UNKNOWN
            else -> ChargingSource.NONE
        }

        val voltage = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1)?.takeIf { it > 0 }
        val healthInt = intent?.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)
            ?: BatteryManager.BATTERY_HEALTH_UNKNOWN
        val health = when (healthInt) {
            BatteryManager.BATTERY_HEALTH_GOOD -> BatteryHealthLevel.GOOD
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> BatteryHealthLevel.OVERHEAT
            BatteryManager.BATTERY_HEALTH_DEAD -> BatteryHealthLevel.DEAD
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> BatteryHealthLevel.OVER_VOLTAGE
            BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> BatteryHealthLevel.UNSPECIFIED_FAILURE
            BatteryManager.BATTERY_HEALTH_COLD -> BatteryHealthLevel.COLD
            else -> BatteryHealthLevel.UNKNOWN
        }
        val tech = intent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY)?.takeIf { it.isNotBlank() }
        val currentNow = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
            .takeIf { it != Int.MIN_VALUE && it != 0 }
        val capProp = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            .takeIf { it in 0..100 }

        return BatterySnapshot(
            percentage = pct,
            tempCelsius = tempC,
            isCharging = isCharging,
            statusLabel = statusLabel,
            chargingSource = source,
            voltageMv = voltage,
            health = health,
            technology = tech,
            isPowerSaveMode = powerManager.isPowerSaveMode,
            currentNowMicroAmps = currentNow,
            capacityPercent = capProp,
            timestampMillis = System.currentTimeMillis()
        )
    }

    fun readThermalReading(): ThermalReading {
        val battery = readBatterySnapshot()
        val thermalStatus = mapThermalStatus(powerManager.currentThermalStatus)
        val headroom = runCatching {
            val h = powerManager.getThermalHeadroom(0)
            if (h.isNaN() || h < 0f) null else h
        }.getOrNull()

        return ThermalReading(
            batteryTempCelsius = battery.tempCelsius,
            thermalStatus = thermalStatus,
            thermalHeadroom = headroom,
            isCharging = battery.isCharging,
            hardwareThermalZones = readAccessibleThermalZones(),
            timestampMillis = System.currentTimeMillis()
        )
    }

    private fun mapThermalStatus(status: Int): ThermalStatusLevel = when (status) {
        PowerManager.THERMAL_STATUS_NONE -> ThermalStatusLevel.NONE
        PowerManager.THERMAL_STATUS_LIGHT -> ThermalStatusLevel.LIGHT
        PowerManager.THERMAL_STATUS_MODERATE -> ThermalStatusLevel.MODERATE
        PowerManager.THERMAL_STATUS_SEVERE -> ThermalStatusLevel.SEVERE
        PowerManager.THERMAL_STATUS_CRITICAL -> ThermalStatusLevel.CRITICAL
        PowerManager.THERMAL_STATUS_EMERGENCY -> ThermalStatusLevel.EMERGENCY
        PowerManager.THERMAL_STATUS_SHUTDOWN -> ThermalStatusLevel.SHUTDOWN
        else -> ThermalStatusLevel.UNAVAILABLE
    }

    private fun readAccessibleThermalZones(): List<ThermalZoneInfo> {
        val zones = mutableListOf<ThermalZoneInfo>()
        val root = File("/sys/class/thermal")
        val entries = runCatching { root.listFiles() }.getOrNull() ?: return emptyList()
        for (dir in entries.filter { it.name.startsWith("thermal_zone") }.take(16)) {
            val type = runCatching { File(dir, "type").readText().trim() }.getOrNull() ?: continue
            val rawTemp = runCatching { File(dir, "temp").readText().trim().toFloatOrNull() }.getOrNull() ?: continue
            val celsius = if (rawTemp > 200f) rawTemp / 1000f else rawTemp
            if (celsius in -20f..130f) {
                zones.add(ThermalZoneInfo(name = type, tempCelsius = celsius))
            }
        }
        return zones
    }
}
