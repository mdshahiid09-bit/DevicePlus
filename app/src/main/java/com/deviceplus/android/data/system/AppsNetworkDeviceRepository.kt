package com.deviceplus.android.data.system

import android.Manifest
import android.app.NotificationManager
import android.app.usage.StorageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.TrafficStats
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Process
import android.os.SystemClock
import android.os.storage.StorageManager
import android.provider.Settings
import android.view.WindowManager
import androidx.core.content.ContextCompat
import com.deviceplus.android.domain.model.DeviceSpecSummary
import com.deviceplus.android.domain.model.InstalledAppInfo
import com.deviceplus.android.domain.model.LatencyTestResult
import com.deviceplus.android.domain.model.NetworkSnapshot
import com.deviceplus.android.domain.model.PermissionAuditItem
import com.deviceplus.android.domain.model.SensorReadingItem
import com.deviceplus.android.domain.model.SpeedProbeResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL
import javax.net.ssl.HttpsURLConnection

class AppsNetworkDeviceRepository(
    private val context: Context,
    private val performanceRepository: PerformanceRepository
) {
    private val pm = context.packageManager
    private val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    suspend fun getInstalledApps(includeStorageStats: Boolean = true): List<InstalledAppInfo> =
        withContext(Dispatchers.IO) {
            val hasUsage = includeStorageStats && performanceRepository.hasUsageStatsPermission()
            val storageStatsManager = if (hasUsage) {
                context.getSystemService(Context.STORAGE_STATS_SERVICE) as StorageStatsManager
            } else null

            val packages: List<PackageInfo> = pm.getInstalledPackages(
                PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong())
            )
            packages.mapNotNull { pkgInfo ->
                val appInfo = pkgInfo.applicationInfo ?: return@mapNotNull null
                val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val isGame = appInfo.category == ApplicationInfo.CATEGORY_GAME
                var appBytes: Long? = null
                var cacheBytes: Long? = null
                if (storageStatsManager != null) {
                    runCatching {
                        val stats = storageStatsManager.queryStatsForPackage(
                            StorageManager.UUID_DEFAULT,
                            pkgInfo.packageName,
                            Process.myUserHandle()
                        )
                        appBytes = stats.appBytes + stats.dataBytes
                        cacheBytes = stats.cacheBytes
                    }
                }
                InstalledAppInfo(
                    packageName = pkgInfo.packageName,
                    appName = appInfo.loadLabel(pm).toString(),
                    versionName = pkgInfo.versionName ?: "N/A",
                    versionCode = pkgInfo.longVersionCode,
                    isSystemApp = isSystem,
                    isEnabled = appInfo.enabled,
                    isGame = isGame,
                    targetSdk = appInfo.targetSdkVersion,
                    minSdk = appInfo.minSdkVersion,
                    requestedPermissions = pkgInfo.requestedPermissions?.toList() ?: emptyList(),
                    appStorageBytes = appBytes,
                    cacheBytes = cacheBytes
                )
            }.sortedBy { it.appName.lowercase() }
        }

    fun launchApp(packageName: String): Boolean {
        val intent = pm.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openAppSettings(packageName: String): Boolean {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun requestUninstallApp(packageName: String): Boolean {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.parse("package:$packageName")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun readNetworkSnapshot(): NetworkSnapshot {
        val activeNetwork = connectivityManager.activeNetwork
        val caps = activeNetwork?.let { connectivityManager.getNetworkCapabilities(it) }
        val isConnected = caps != null
        val transport = when {
            caps == null -> "Disconnected"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
            else -> "Other"
        }
        val validated = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
        val metered = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) == false

        var ssid: String? = null
        var linkSpeed: Int? = null
        var rssi: Int? = null
        var freq: Int? = null

        if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true) {
            val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            val hasLoc = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            val hasNearby = ContextCompat.checkSelfPermission(context, Manifest.permission.NEARBY_WIFI_DEVICES) == PackageManager.PERMISSION_GRANTED
            @Suppress("DEPRECATION")
            val info = wifiManager?.connectionInfo
            if (info != null) {
                linkSpeed = info.linkSpeed.takeIf { it > 0 }
                rssi = info.rssi.takeIf { it > -127 && it < 0 }
                freq = info.frequency.takeIf { it > 0 }
                if (hasLoc || hasNearby) {
                    val rawSsid = info.ssid?.removePrefix(""")?.removeSuffix(""")
                    if (!rawSsid.isNullOrBlank() && rawSsid != "<unknown ssid>") {
                        ssid = rawSsid
                    }
                }
            }
        }

        val totalRx = TrafficStats.getTotalRxBytes().takeIf { it != TrafficStats.UNSUPPORTED.toLong() } ?: 0L
        val totalTx = TrafficStats.getTotalTxBytes().takeIf { it != TrafficStats.UNSUPPORTED.toLong() } ?: 0L
        val mobileRx = TrafficStats.getMobileRxBytes().takeIf { it != TrafficStats.UNSUPPORTED.toLong() } ?: 0L
        val mobileTx = TrafficStats.getMobileTxBytes().takeIf { it != TrafficStats.UNSUPPORTED.toLong() } ?: 0L

        return NetworkSnapshot(
            isConnected = isConnected,
            transportType = transport,
            hasValidatedInternet = validated,
            isMetered = metered,
            wifiSsid = ssid,
            wifiLinkSpeedMbps = linkSpeed,
            wifiRssiDbm = rssi,
            wifiFrequencyMhz = freq,
            totalRxBytes = totalRx,
            totalTxBytes = totalTx,
            mobileRxBytes = mobileRx,
            mobileTxBytes = mobileTx,
            timestampMillis = System.currentTimeMillis()
        )
    }

    suspend fun testTcpLatency(host: String = "1.1.1.1", port: Int = 443, timeoutMs: Int = 4000): LatencyTestResult =
        withContext(Dispatchers.IO) {
            val start = SystemClock.elapsedRealtime()
            runCatching {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(host, port), timeoutMs)
                }
                val elapsed = (SystemClock.elapsedRealtime() - start).coerceAtLeast(1L)
                LatencyTestResult(host = host, port = port, reachable = true, latencyMs = elapsed)
            }.getOrElse { ex ->
                LatencyTestResult(
                    host = host,
                    port = port,
                    reachable = false,
                    latencyMs = null,
                    errorMessage = ex.message ?: "Connection failed"
                )
            }
        }

    suspend fun runDownloadSpeedProbe(
        probeUrl: String = "https://speed.cloudflare.com/__down?bytes=500000"
    ): SpeedProbeResult = withContext(Dispatchers.IO) {
        val start = SystemClock.elapsedRealtime()
        runCatching {
            val conn = (URL(probeUrl).openConnection() as HttpsURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 8000
                requestMethod = "GET"
            }
            var totalBytes = 0L
            conn.inputStream.use { stream ->
                val buffer = ByteArray(8192)
                var read: Int
                while (stream.read(buffer).also { read = it } != -1) {
                    totalBytes += read
                }
            }
            conn.disconnect()
            val durationMs = (SystemClock.elapsedRealtime() - start).coerceAtLeast(1L)
            val mbps = (totalBytes * 8.0) / (durationMs / 1000.0) / 1_000_000.0
            SpeedProbeResult(
                url = probeUrl,
                bytesDownloaded = totalBytes,
                durationMs = durationMs,
                mbps = mbps
            )
        }.getOrElse { ex ->
            SpeedProbeResult(
                url = probeUrl,
                bytesDownloaded = 0L,
                durationMs = (SystemClock.elapsedRealtime() - start).coerceAtLeast(1L),
                mbps = null,
                errorMessage = ex.message ?: "Speed probe failed"
            )
        }
    }

    fun getDetectedSensors(): List<SensorReadingItem> {
        return sensorManager.getSensorList(Sensor.TYPE_ALL).map { sensor ->
            SensorReadingItem(
                name = sensor.name,
                type = sensor.type,
                typeLabel = mapSensorType(sensor.type),
                vendor = sensor.vendor,
                powerMa = sensor.power,
                maximumRange = sensor.maximumRange,
                resolution = sensor.resolution
            )
        }.sortedBy { it.typeLabel }
    }

    private fun mapSensorType(type: Int): String = when (type) {
        Sensor.TYPE_ACCELEROMETER -> "Accelerometer"
        Sensor.TYPE_GYROSCOPE -> "Gyroscope"
        Sensor.TYPE_MAGNETIC_FIELD -> "Magnetometer"
        Sensor.TYPE_PROXIMITY -> "Proximity"
        Sensor.TYPE_LIGHT -> "Ambient Light"
        Sensor.TYPE_PRESSURE -> "Barometer"
        Sensor.TYPE_GRAVITY -> "Gravity"
        Sensor.TYPE_LINEAR_ACCELERATION -> "Linear Acceleration"
        Sensor.TYPE_ROTATION_VECTOR -> "Rotation Vector"
        Sensor.TYPE_STEP_COUNTER -> "Step Counter"
        Sensor.TYPE_AMBIENT_TEMPERATURE -> "Ambient Temperature"
        else -> "Sensor (Type $type)"
    }

    fun getDeviceSpecSummary(): DeviceSpecSummary {
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val metrics = windowManager.currentWindowMetrics
        val bounds = metrics.bounds
        val display = runCatching { context.display }.getOrNull()
        val refreshRate = display?.mode?.refreshRate ?: 60f
        val densityDpi = context.resources.displayMetrics.densityDpi
        val sensors = sensorManager.getSensorList(Sensor.TYPE_ALL)
        val features = pm.systemAvailableFeatures
            .mapNotNull { it.name }
            .distinct()
            .sorted()

        return DeviceSpecSummary(
            manufacturer = Build.MANUFACTURER,
            model = Build.MODEL,
            brand = Build.BRAND,
            device = Build.DEVICE,
            board = Build.BOARD,
            hardware = Build.HARDWARE,
            androidVersion = Build.VERSION.RELEASE,
            sdkInt = Build.VERSION.SDK_INT,
            securityPatch = Build.VERSION.SECURITY_PATCH,
            buildId = Build.ID,
            buildFingerprint = Build.FINGERPRINT,
            screenWidthPx = bounds.width(),
            screenHeightPx = bounds.height(),
            densityDpi = densityDpi,
            refreshRateHz = refreshRate,
            uptimeMillis = SystemClock.elapsedRealtime(),
            sensorCount = sensors.size,
            hardwareFeatures = features
        )
    }

    fun hasDndPolicyAccess(): Boolean = notificationManager.isNotificationPolicyAccessGranted

    fun setDndEnabled(enabled: Boolean): Boolean {
        if (!notificationManager.isNotificationPolicyAccessGranted) return false
        return runCatching {
            notificationManager.setInterruptionFilter(
                if (enabled) NotificationManager.INTERRUPTION_FILTER_PRIORITY
                else NotificationManager.INTERRUPTION_FILTER_ALL
            )
            true
        }.getOrDefault(false)
    }

    fun getPermissionAudit(): List<PermissionAuditItem> {
        fun check(perm: String) =
            ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED

        return listOf(
            PermissionAuditItem("Notifications", "Required for thermal, storage & charging alerts", check(Manifest.permission.POST_NOTIFICATIONS)),
            PermissionAuditItem("Fine Location", "Required by Android to read Wi-Fi SSID", check(Manifest.permission.ACCESS_FINE_LOCATION)),
            PermissionAuditItem("Nearby Wi-Fi Devices", "Used for Wi-Fi connection diagnostics on Android 13+", check(Manifest.permission.NEARBY_WIFI_DEVICES)),
            PermissionAuditItem("Media Access (Images)", "Used for storage category & large file scan", check(Manifest.permission.READ_MEDIA_IMAGES)),
            PermissionAuditItem("Media Access (Video)", "Used for storage category & large file scan", check(Manifest.permission.READ_MEDIA_VIDEO)),
            PermissionAuditItem("Media Access (Audio)", "Used for storage category & large file scan", check(Manifest.permission.READ_MEDIA_AUDIO)),
            PermissionAuditItem("Usage Access", "Allows reading per-app storage & cache sizes", performanceRepository.hasUsageStatsPermission(), isSpecialAccess = true),
            PermissionAuditItem("Do Not Disturb Policy", "Allows Gaming Center to toggle DND", hasDndPolicyAccess(), isSpecialAccess = true)
        )
    }
}
