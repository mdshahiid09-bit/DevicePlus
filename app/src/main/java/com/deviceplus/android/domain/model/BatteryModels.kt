package com.deviceplus.android.domain.model

enum class ChargingSource(val label: String) {
    NONE("Discharging"),
    AC("AC Adapter"),
    USB("USB Port"),
    WIRELESS("Wireless"),
    DOCK("Dock"),
    UNKNOWN("Connected (Unknown)")
}

enum class BatteryHealthLevel(val label: String) {
    GOOD("Good"),
    OVERHEAT("Overheating"),
    DEAD("Dead"),
    OVER_VOLTAGE("Over Voltage"),
    UNSPECIFIED_FAILURE("Unspecified Failure"),
    COLD("Cold"),
    UNKNOWN("Unavailable")
}

data class BatterySnapshot(
    val percentage: Int,
    val tempCelsius: Float?,
    val isCharging: Boolean,
    val statusLabel: String,
    val chargingSource: ChargingSource,
    val voltageMv: Int?,
    val health: BatteryHealthLevel,
    val technology: String?,
    val isPowerSaveMode: Boolean,
    val currentNowMicroAmps: Int?,
    val capacityPercent: Int?,
    val timestampMillis: Long
)
