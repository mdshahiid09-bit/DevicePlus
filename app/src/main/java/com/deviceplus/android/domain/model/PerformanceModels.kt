package com.deviceplus.android.domain.model

data class CpuInfo(
    val processorName: String,
    val hardware: String,
    val architecture: String,
    val supportedAbis: List<String>,
    val coreCount: Int,
    val currentFrequenciesKhz: List<Long?>,
    val loadAverage: String?
)

data class MemorySnapshot(
    val systemTotalBytes: Long,
    val systemAvailableBytes: Long,
    val systemUsedBytes: Long,
    val isLowMemory: Boolean,
    val lowMemoryThresholdBytes: Long,
    val appPssKb: Int,
    val appPrivateDirtyKb: Int,
    val timestampMillis: Long
)

data class StorageCategory(
    val name: String,
    val bytes: Long,
    val isExact: Boolean
)

data class StorageOverview(
    val totalBytes: Long,
    val availableBytes: Long,
    val usedBytes: Long,
    val categories: List<StorageCategory>,
    val hasMediaPermissions: Boolean,
    val hasUsageStatsPermission: Boolean
)

data class DeviceFileItem(
    val uriString: String,
    val displayName: String,
    val relativePath: String,
    val sizeBytes: Long,
    val lastModifiedMillis: Long,
    val mimeType: String,
    val isInDownloads: Boolean
)

data class DuplicateGroup(
    val sha256: String,
    val sizeBytes: Long,
    val files: List<DeviceFileItem>
)
