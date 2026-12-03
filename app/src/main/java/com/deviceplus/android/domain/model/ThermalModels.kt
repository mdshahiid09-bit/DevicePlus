package com.deviceplus.android.domain.model

enum class ThermalStatusLevel(val label: String, val severityRank: Int) {
    NONE("Normal", 0),
    LIGHT("Light Warmth", 1),
    MODERATE("Moderate Heat", 2),
    SEVERE("Severe Heat", 3),
    CRITICAL("Critical Thermal", 4),
    EMERGENCY("Emergency", 5),
    SHUTDOWN("Thermal Shutdown", 6),
    UNAVAILABLE("Unavailable", -1)
}

data class ThermalReading(
    val batteryTempCelsius: Float?,
    val thermalStatus: ThermalStatusLevel,
    val thermalHeadroom: Float?,
    val isCharging: Boolean,
    val hardwareThermalZones: List<ThermalZoneInfo>,
    val timestampMillis: Long
)

data class ThermalZoneInfo(
    val name: String,
    val tempCelsius: Float
)

enum class CoolingActionType {
    OPEN_BATTERY_SAVER_SETTINGS,
    OPEN_DISPLAY_BRIGHTNESS_SETTINGS,
    OPEN_APP_USAGE_SETTINGS,
    ENABLE_DND_MODE,
    SHIZUKU_FORCE_STOP_APPS,
    SHIZUKU_TRIM_CACHES
}

data class CoolingRecommendation(
    val id: String,
    val title: String,
    val description: String,
    val actionType: CoolingActionType,
    val requiresShizuku: Boolean,
    val isSupportedOnDevice: Boolean,
    val unsupportedReason: String? = null,
    val targetPackages: List<String> = emptyList(),
    val selectedByUser: Boolean = true
)

data class CoolingActionResult(
    val recommendationId: String,
    val title: String,
    val attempted: Boolean,
    val succeeded: Boolean,
    val verifiedDetail: String
)

data class CoolingExecutionSummary(
    val executedAtMillis: Long,
    val initialBatteryTempC: Float?,
    val initialThermalStatus: ThermalStatusLevel,
    val results: List<CoolingActionResult>,
    val note: String
)
