package com.deviceplus.android.domain.model

data class InstalledAppInfo(
    val packageName: String,
    val appName: String,
    val versionName: String,
    val versionCode: Long,
    val isSystemApp: Boolean,
    val isEnabled: Boolean,
    val isGame: Boolean,
    val targetSdk: Int,
    val minSdk: Int,
    val requestedPermissions: List<String>,
    val appStorageBytes: Long?,
    val cacheBytes: Long?
)

data class NetworkSnapshot(
    val isConnected: Boolean,
    val transportType: String,
    val hasValidatedInternet: Boolean,
    val isMetered: Boolean,
    val wifiSsid: String?,
    val wifiLinkSpeedMbps: Int?,
    val wifiRssiDbm: Int?,
    val wifiFrequencyMhz: Int?,
    val totalRxBytes: Long,
    val totalTxBytes: Long,
    val mobileRxBytes: Long,
    val mobileTxBytes: Long,
    val timestampMillis: Long
)

data class LatencyTestResult(
    val host: String,
    val port: Int,
    val reachable: Boolean,
    val latencyMs: Long?,
    val errorMessage: String? = null
)

data class SpeedProbeResult(
    val url: String,
    val bytesDownloaded: Long,
    val durationMs: Long,
    val mbps: Double?,
    val errorMessage: String? = null
)

data class SensorReadingItem(
    val name: String,
    val type: Int,
    val typeLabel: String,
    val vendor: String,
    val powerMa: Float,
    val maximumRange: Float,
    val resolution: Float,
    val latestValues: List<Float> = emptyList()
)

data class DeviceSpecSummary(
    val manufacturer: String,
    val model: String,
    val brand: String,
    val device: String,
    val board: String,
    val hardware: String,
    val androidVersion: String,
    val sdkInt: Int,
    val securityPatch: String,
    val buildId: String,
    val buildFingerprint: String,
    val screenWidthPx: Int,
    val screenHeightPx: Int,
    val densityDpi: Int,
    val refreshRateHz: Float,
    val uptimeMillis: Long,
    val sensorCount: Int,
    val hardwareFeatures: List<String>
)

data class PermissionAuditItem(
    val name: String,
    val description: String,
    val isGranted: Boolean,
    val isSpecialAccess: Boolean = false
)
