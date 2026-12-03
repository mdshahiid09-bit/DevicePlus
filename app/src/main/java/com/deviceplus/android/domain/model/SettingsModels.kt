package com.deviceplus.android.domain.model

enum class AppThemeMode(val label: String) {
    SYSTEM("System Default"),
    DARK("Dark Navy"),
    LIGHT("Light")
}

enum class AccentPreset(val label: String, val primaryHex: Long, val secondaryHex: Long) {
    ELECTRIC_BLUE("Electric Blue", 0xFF3B82F6, 0xFF00E5FF),
    CYAN_PULSE("Cyan Pulse", 0xFF00E5FF, 0xFF38BDF8),
    EMERALD_COOL("Emerald Cool", 0xFF10B981, 0xFF06B6D4),
    VIOLET_NEON("Violet Neon", 0xFF8B5CF6, 0xFF38BDF8)
}

enum class TempUnit(val symbol: String) {
    CELSIUS("°C"),
    FAHRENHEIT("°F")
}

data class UserPreferences(
    val onboardingCompleted: Boolean = false,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val accentPreset: AccentPreset = AccentPreset.ELECTRIC_BLUE,
    val tempUnit: TempUnit = TempUnit.CELSIUS,
    val monitoringIntervalMinutes: Int = 30,
    val thermalAlertThresholdC: Float = 42.0f,
    val lowStorageAlertPercent: Int = 90,
    val notificationsEnabled: Boolean = true,
    val chargingAlertEnabled: Boolean = true,
    val batterySaverReminderEnabled: Boolean = true,
    val shizukuAdvancedEnabled: Boolean = true,
    val shizukuForceStopEnabled: Boolean = true,
    val shizukuPackageControlEnabled: Boolean = true,
    val shizukuSystemSettingsEnabled: Boolean = false
)
