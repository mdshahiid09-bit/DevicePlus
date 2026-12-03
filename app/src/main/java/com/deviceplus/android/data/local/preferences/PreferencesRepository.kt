package com.deviceplus.android.data.local.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.deviceplus.android.domain.model.AccentPreset
import com.deviceplus.android.domain.model.AppThemeMode
import com.deviceplus.android.domain.model.TempUnit
import com.deviceplus.android.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "device_plus_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val TEMP_UNIT = stringPreferencesKey("temp_unit")
        val MONITORING_INTERVAL_MIN = intPreferencesKey("monitoring_interval_min")
        val THERMAL_THRESHOLD_C = floatPreferencesKey("thermal_threshold_c")
        val LOW_STORAGE_PERCENT = intPreferencesKey("low_storage_percent")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val CHARGING_ALERT_ENABLED = booleanPreferencesKey("charging_alert_enabled")
        val BATTERY_SAVER_REMINDER = booleanPreferencesKey("battery_saver_reminder")
        val SHIZUKU_ADVANCED_ENABLED = booleanPreferencesKey("shizuku_advanced_enabled")
        val SHIZUKU_FORCE_STOP = booleanPreferencesKey("shizuku_force_stop")
        val SHIZUKU_PACKAGE_CONTROL = booleanPreferencesKey("shizuku_package_control")
        val SHIZUKU_SYSTEM_SETTINGS = booleanPreferencesKey("shizuku_system_settings")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            themeMode = runCatching {
                AppThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: AppThemeMode.DARK.name)
            }.getOrDefault(AppThemeMode.DARK),
            accentPreset = runCatching {
                AccentPreset.valueOf(prefs[Keys.ACCENT_PRESET] ?: AccentPreset.ELECTRIC_BLUE.name)
            }.getOrDefault(AccentPreset.ELECTRIC_BLUE),
            tempUnit = runCatching {
                TempUnit.valueOf(prefs[Keys.TEMP_UNIT] ?: TempUnit.CELSIUS.name)
            }.getOrDefault(TempUnit.CELSIUS),
            monitoringIntervalMinutes = (prefs[Keys.MONITORING_INTERVAL_MIN] ?: 30).coerceIn(15, 360),
            thermalAlertThresholdC = (prefs[Keys.THERMAL_THRESHOLD_C] ?: 42.0f).coerceIn(35.0f, 55.0f),
            lowStorageAlertPercent = (prefs[Keys.LOW_STORAGE_PERCENT] ?: 90).coerceIn(70, 98),
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            chargingAlertEnabled = prefs[Keys.CHARGING_ALERT_ENABLED] ?: true,
            batterySaverReminderEnabled = prefs[Keys.BATTERY_SAVER_REMINDER] ?: true,
            shizukuAdvancedEnabled = prefs[Keys.SHIZUKU_ADVANCED_ENABLED] ?: true,
            shizukuForceStopEnabled = prefs[Keys.SHIZUKU_FORCE_STOP] ?: true,
            shizukuPackageControlEnabled = prefs[Keys.SHIZUKU_PACKAGE_CONTROL] ?: true,
            shizukuSystemSettingsEnabled = prefs[Keys.SHIZUKU_SYSTEM_SETTINGS] ?: false
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAccentPreset(preset: AccentPreset) {
        context.dataStore.edit { it[Keys.ACCENT_PRESET] = preset.name }
    }

    suspend fun setTempUnit(unit: TempUnit) {
        context.dataStore.edit { it[Keys.TEMP_UNIT] = unit.name }
    }

    suspend fun setMonitoringIntervalMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.MONITORING_INTERVAL_MIN] = minutes.coerceIn(15, 360) }
    }

    suspend fun setThermalAlertThresholdC(thresholdC: Float) {
        context.dataStore.edit { it[Keys.THERMAL_THRESHOLD_C] = thresholdC.coerceIn(35.0f, 55.0f) }
    }

    suspend fun setLowStorageAlertPercent(percent: Int) {
        context.dataStore.edit { it[Keys.LOW_STORAGE_PERCENT] = percent.coerceIn(70, 98) }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setChargingAlertEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.CHARGING_ALERT_ENABLED] = enabled }
    }

    suspend fun setBatterySaverReminderEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BATTERY_SAVER_REMINDER] = enabled }
    }

    suspend fun setShizukuAdvancedEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SHIZUKU_ADVANCED_ENABLED] = enabled }
    }

    suspend fun setShizukuFeatureToggles(
        forceStop: Boolean? = null,
        packageControl: Boolean? = null,
        systemSettings: Boolean? = null
    ) {
        context.dataStore.edit { prefs ->
            forceStop?.let { prefs[Keys.SHIZUKU_FORCE_STOP] = it }
            packageControl?.let { prefs[Keys.SHIZUKU_PACKAGE_CONTROL] = it }
            systemSettings?.let { prefs[Keys.SHIZUKU_SYSTEM_SETTINGS] = it }
        }
    }

    suspend fun exportSettingsJson(): String {
        val current = preferencesFlow.first()
        return JSONObject().apply {
            put("themeMode", current.themeMode.name)
            put("accentPreset", current.accentPreset.name)
            put("tempUnit", current.tempUnit.name)
            put("monitoringIntervalMinutes", current.monitoringIntervalMinutes)
            put("thermalAlertThresholdC", current.thermalAlertThresholdC.toDouble())
            put("lowStorageAlertPercent", current.lowStorageAlertPercent)
            put("notificationsEnabled", current.notificationsEnabled)
            put("chargingAlertEnabled", current.chargingAlertEnabled)
            put("batterySaverReminderEnabled", current.batterySaverReminderEnabled)
            put("shizukuAdvancedEnabled", current.shizukuAdvancedEnabled)
            put("shizukuForceStopEnabled", current.shizukuForceStopEnabled)
            put("shizukuPackageControlEnabled", current.shizukuPackageControlEnabled)
            put("shizukuSystemSettingsEnabled", current.shizukuSystemSettingsEnabled)
        }.toString(2)
    }

    suspend fun restoreSettingsFromJson(jsonString: String): Result<Unit> = runCatching {
        val obj = JSONObject(jsonString)
        context.dataStore.edit { prefs ->
            if (obj.has("themeMode")) {
                AppThemeMode.entries.firstOrNull { it.name == obj.getString("themeMode") }
                    ?.let { prefs[Keys.THEME_MODE] = it.name }
            }
            if (obj.has("accentPreset")) {
                AccentPreset.entries.firstOrNull { it.name == obj.getString("accentPreset") }
                    ?.let { prefs[Keys.ACCENT_PRESET] = it.name }
            }
            if (obj.has("tempUnit")) {
                TempUnit.entries.firstOrNull { it.name == obj.getString("tempUnit") }
                    ?.let { prefs[Keys.TEMP_UNIT] = it.name }
            }
            if (obj.has("monitoringIntervalMinutes")) {
                prefs[Keys.MONITORING_INTERVAL_MIN] = obj.getInt("monitoringIntervalMinutes").coerceIn(15, 360)
            }
            if (obj.has("thermalAlertThresholdC")) {
                prefs[Keys.THERMAL_THRESHOLD_C] = obj.getDouble("thermalAlertThresholdC").toFloat().coerceIn(35.0f, 55.0f)
            }
            if (obj.has("lowStorageAlertPercent")) {
                prefs[Keys.LOW_STORAGE_PERCENT] = obj.getInt("lowStorageAlertPercent").coerceIn(70, 98)
            }
            if (obj.has("notificationsEnabled")) prefs[Keys.NOTIFICATIONS_ENABLED] = obj.getBoolean("notificationsEnabled")
            if (obj.has("chargingAlertEnabled")) prefs[Keys.CHARGING_ALERT_ENABLED] = obj.getBoolean("chargingAlertEnabled")
            if (obj.has("batterySaverReminderEnabled")) prefs[Keys.BATTERY_SAVER_REMINDER] = obj.getBoolean("batterySaverReminderEnabled")
            if (obj.has("shizukuAdvancedEnabled")) prefs[Keys.SHIZUKU_ADVANCED_ENABLED] = obj.getBoolean("shizukuAdvancedEnabled")
            if (obj.has("shizukuForceStopEnabled")) prefs[Keys.SHIZUKU_FORCE_STOP] = obj.getBoolean("shizukuForceStopEnabled")
            if (obj.has("shizukuPackageControlEnabled")) prefs[Keys.SHIZUKU_PACKAGE_CONTROL] = obj.getBoolean("shizukuPackageControlEnabled")
            if (obj.has("shizukuSystemSettingsEnabled")) prefs[Keys.SHIZUKU_SYSTEM_SETTINGS] = obj.getBoolean("shizukuSystemSettingsEnabled")
        }
    }
}
