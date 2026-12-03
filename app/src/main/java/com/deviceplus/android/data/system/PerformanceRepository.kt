package com.deviceplus.android.data.system

import android.Manifest
import android.app.ActivityManager
import android.app.AppOpsManager
import android.app.usage.StorageStatsManager
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Debug
import android.os.Environment
import android.os.Process
import android.os.StatFs
import android.os.storage.StorageManager
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import com.deviceplus.android.domain.model.CpuInfo
import com.deviceplus.android.domain.model.DeviceFileItem
import com.deviceplus.android.domain.model.DuplicateGroup
import com.deviceplus.android.domain.model.MemorySnapshot
import com.deviceplus.android.domain.model.StorageCategory
import com.deviceplus.android.domain.model.StorageOverview
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

class PerformanceRepository(private val context: Context) {

    private val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager

    fun readCpuInfo(): CpuInfo {
        val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        val cpuInfoText = runCatching { File("/proc/cpuinfo").readText() }.getOrDefault("")
        var processor = Build.HARDWARE
        var hardware = Build.HARDWARE
        for (line in cpuInfoText.lineSequence()) {
            val parts = line.split(":", limit = 2)
            if (parts.size == 2) {
                val k = parts[0].trim().lowercase()
                val v = parts[1].trim()
                if (k == "hardware" && v.isNotBlank()) hardware = v
                if ((k == "model name" || k == "processor") && v.isNotBlank() && v.any { it.isLetter() }) {
                    processor = v
                }
            }
        }
        val freqs = (0 until cores).map { idx ->
            runCatching {
                File("/sys/devices/system/cpu/cpu$idx/cpufreq/scaling_cur_freq")
                    .readText().trim().toLongOrNull()
            }.getOrNull()
        }
        val loadAvg = runCatching {
            File("/proc/loadavg").readText().trim().split(" ").take(3).joinToString(" ")
        }.getOrNull()

        return CpuInfo(
            processorName = processor,
            hardware = hardware,
            architecture = System.getProperty("os.arch") ?: Build.SUPPORTED_ABIS.firstOrNull() ?: "Unknown",
            supportedAbis = Build.SUPPORTED_ABIS.toList(),
            coreCount = cores,
            currentFrequenciesKhz = freqs,
            loadAverage = loadAvg
        )
    }

    fun readMemorySnapshot(): MemorySnapshot {
        val memInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memInfo)
        val total = memInfo.totalMem
        val avail = memInfo.availMem
        val used = (total - avail).coerceAtLeast(0L)

        val appMemInfo = Debug.MemoryInfo()
        Debug.getMemoryInfo(appMemInfo)

        return MemorySnapshot(
            systemTotalBytes = total,
            systemAvailableBytes = avail,
            systemUsedBytes = used,
            isLowMemory = memInfo.lowMemory,
            lowMemoryThresholdBytes = memInfo.threshold,
            appPssKb = appMemInfo.totalPss,
            appPrivateDirtyKb = appMemInfo.totalPrivateDirty,
            timestampMillis = System.currentTimeMillis()
        )
    }

    fun hasUsageStatsPermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun hasMediaPermissions(): Boolean {
        val images = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED
        val video = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED
        val audio = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_AUDIO) == PackageManager.PERMISSION_GRANTED
        return images || video || audio
    }

    suspend fun readStorageOverview(): StorageOverview = withContext(Dispatchers.IO) {
        val dataDir = Environment.getDataDirectory()
        val statFs = StatFs(dataDir.path)
        val total = statFs.totalBytes
        val available = statFs.availableBytes
        val used = (total - available).coerceAtLeast(0L)

        val categories = mutableListOf<StorageCategory>()
        val hasMedia = hasMediaPermissions()
        val hasUsage = hasUsageStatsPermission()

        if (hasMedia) {
            val imgBytes = queryMediaBucketBytes(MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
            val vidBytes = queryMediaBucketBytes(MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
            val audBytes = queryMediaBucketBytes(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI)
            categories.add(StorageCategory("Images", imgBytes, true))
            categories.add(StorageCategory("Videos", vidBytes, true))
            categories.add(StorageCategory("Audio", audBytes, true))
        }

        if (hasUsage) {
            val storageStatsManager = context.getSystemService(Context.STORAGE_STATS_SERVICE) as StorageStatsManager
            var appTotal = 0L
            val pm = context.packageManager
            val packages = pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0))
            for (app in packages) {
                runCatching {
                    val stats = storageStatsManager.queryStatsForPackage(
                        StorageManager.UUID_DEFAULT,
                        app.packageName,
                        Process.myUserHandle()
                    )
                    appTotal += stats.appBytes + stats.dataBytes
                }
            }
            categories.add(StorageCategory("Apps & App Data", appTotal, true))
        }

        val categorizedSum = categories.sumOf { it.bytes }
        val otherBytes = (used - categorizedSum).coerceAtLeast(0L)
        categories.add(StorageCategory("System & Other Files", otherBytes, false))

        StorageOverview(
            totalBytes = total,
            availableBytes = available,
            usedBytes = used,
            categories = categories,
            hasMediaPermissions = hasMedia,
            hasUsageStatsPermission = hasUsage
        )
    }

    private fun queryMediaBucketBytes(uri: Uri): Long {
        var total = 0L
        val projection = arrayOf(MediaStore.MediaColumns.SIZE)
        runCatching {
            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
                while (cursor.moveToNext()) {
                    total += cursor.getLong(sizeCol).coerceAtLeast(0L)
                }
            }
        }
        return total
    }

    suspend fun discoverLargeAndDownloadFiles(minLargeBytes: Long = 10L * 1024L * 1024L): List<DeviceFileItem> =
        withContext(Dispatchers.IO) {
            val items = mutableListOf<DeviceFileItem>()
            val projection = arrayOf(
                MediaStore.Files.FileColumns._ID,
                MediaStore.Files.FileColumns.DISPLAY_NAME,
                MediaStore.Files.FileColumns.RELATIVE_PATH,
                MediaStore.Files.FileColumns.SIZE,
                MediaStore.Files.FileColumns.DATE_MODIFIED,
                MediaStore.Files.FileColumns.MIME_TYPE
            )
            val collection = MediaStore.Files.getContentUri("external")
            runCatching {
                context.contentResolver.query(
                    collection,
                    projection,
                    "${MediaStore.Files.FileColumns.SIZE} >= ?",
                    arrayOf("1024"),
                    "${MediaStore.Files.FileColumns.SIZE} DESC"
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
                    val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DISPLAY_NAME)
                    val pathCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.RELATIVE_PATH)
                    val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.SIZE)
                    val modCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATE_MODIFIED)
                    val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.MIME_TYPE)

                    var count = 0
                    while (cursor.moveToNext() && count < 200) {
                        val size = cursor.getLong(sizeCol)
                        val relPath = cursor.getString(pathCol) ?: ""
                        val inDownloads = relPath.contains("Download", ignoreCase = true)
                        if (size >= minLargeBytes || inDownloads) {
                            val id = cursor.getLong(idCol)
                            val itemUri = ContentUris.withAppendedId(collection, id)
                            items.add(
                                DeviceFileItem(
                                    uriString = itemUri.toString(),
                                    displayName = cursor.getString(nameCol) ?: "Unknown",
                                    relativePath = relPath,
                                    sizeBytes = size,
                                    lastModifiedMillis = cursor.getLong(modCol) * 1000L,
                                    mimeType = cursor.getString(mimeCol) ?: "application/octet-stream",
                                    isInDownloads = inDownloads
                                )
                            )
                            count++
                        }
                    }
                }
            }
            items
        }

    suspend fun findDuplicateFiles(files: List<DeviceFileItem>): List<DuplicateGroup> =
        withContext(Dispatchers.IO) {
            val bySize = files.filter { it.sizeBytes > 0L }.groupBy { it.sizeBytes }.filterValues { it.size > 1 }
            val result = mutableListOf<DuplicateGroup>()
            for ((size, candidates) in bySize) {
                val byHash = mutableMapOf<String, MutableList<DeviceFileItem>>()
                for (file in candidates) {
                    val hash = computeSha256(Uri.parse(file.uriString)) ?: continue
                    byHash.getOrPut(hash) { mutableListOf() }.add(file)
                }
                for ((hash, group) in byHash) {
                    if (group.size > 1) {
                        result.add(DuplicateGroup(sha256 = hash, sizeBytes = size, files = group))
                    }
                }
            }
            result
        }

    private fun computeSha256(uri: Uri): String? = runCatching {
        val digest = MessageDigest.getInstance("SHA-256")
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val buf = ByteArray(8192)
            var read: Int
            while (stream.read(buf).also { read = it } != -1) {
                digest.update(buf, 0, read)
            }
        } ?: return null
        digest.digest().joinToString("") { "%02x".format(it) }
    }.getOrNull()

    suspend fun deleteUserConfirmedFile(uriString: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val rows = context.contentResolver.delete(Uri.parse(uriString), null, null)
            rows > 0
        }.getOrDefault(false)
    }
}
