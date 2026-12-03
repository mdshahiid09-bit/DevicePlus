package com.deviceplus.android.domain.model

enum class ShizukuConnectionStatus(val label: String) {
    NOT_INSTALLED("Shizuku Not Installed"),
    NOT_RUNNING("Shizuku Service Stopped"),
    PERMISSION_REQUIRED("Permission Required"),
    CONNECTED("Connected & Authorized")
}

data class ShizukuState(
    val isInstalled: Boolean,
    val isBinderAlive: Boolean,
    val hasPermission: Boolean,
    val shizukuVersion: Int?,
    val status: ShizukuConnectionStatus,
    val compatibilityNote: String
)

data class AdvancedControlResult(
    val operationName: String,
    val target: String,
    val succeeded: Boolean,
    val output: String
)
