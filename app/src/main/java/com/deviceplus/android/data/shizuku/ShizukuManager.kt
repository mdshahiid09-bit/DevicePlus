package com.deviceplus.android.data.shizuku

import android.content.Context
import android.content.pm.PackageManager
import com.deviceplus.android.domain.model.AdvancedControlResult
import com.deviceplus.android.domain.model.ShizukuConnectionStatus
import com.deviceplus.android.domain.model.ShizukuState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import java.util.concurrent.TimeUnit

class ShizukuManager(private val context: Context) {

    companion object {
        const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
        const val PERMISSION_REQUEST_CODE = 1401
        private val PACKAGE_REGEX = Regex("^[a-zA-Z0-9_.]+$")
        private val SAFE_SETTINGS_KEYS = mapOf(
            "animator_duration_scale" to "global",
            "window_animation_scale" to "global",
            "transition_animation_scale" to "global",
            "stay_on_while_plugged_in" to "global"
        )
    }

    private val _state = MutableStateFlow(computeState())
    val state: StateFlow<ShizukuState> = _state.asStateFlow()

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener { refreshState() }
    private val binderDeadListener = Shizuku.OnBinderDeadListener { refreshState() }
    private val permissionResultListener = Shizuku.OnRequestPermissionResultListener { requestCode, _ ->
        if (requestCode == PERMISSION_REQUEST_CODE) {
            refreshState()
        }
    }

    private var listenersRegistered = false

    fun registerListeners() {
        if (listenersRegistered) return
        runCatching {
            Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
            Shizuku.addBinderDeadListener(binderDeadListener)
            Shizuku.addRequestPermissionResultListener(permissionResultListener)
            listenersRegistered = true
        }
        refreshState()
    }

    fun unregisterListeners() {
        if (!listenersRegistered) return
        runCatching {
            Shizuku.removeBinderReceivedListener(binderReceivedListener)
            Shizuku.removeBinderDeadListener(binderDeadListener)
            Shizuku.removeRequestPermissionResultListener(permissionResultListener)
            listenersRegistered = false
        }
    }

    fun refreshState(): ShizukuState {
        val next = computeState()
        _state.value = next
        return next
    }

    private fun computeState(): ShizukuState {
        val installed = isShizukuAppInstalled()
        if (!installed) {
            return ShizukuState(
                isInstalled = false,
                isBinderAlive = false,
                hasPermission = false,
                shizukuVersion = null,
                status = ShizukuConnectionStatus.NOT_INSTALLED,
                compatibilityNote = "Shizuku app is not installed. Standard Mode remains active."
            )
        }
        val alive = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        if (!alive) {
            return ShizukuState(
                isInstalled = true,
                isBinderAlive = false,
                hasPermission = false,
                shizukuVersion = null,
                status = ShizukuConnectionStatus.NOT_RUNNING,
                compatibilityNote = "Shizuku service is not running. Start Shizuku via Wireless Debugging or ADB."
            )
        }
        val version = runCatching { Shizuku.getVersion() }.getOrNull()
        val preV11 = runCatching { Shizuku.isPreV11() }.getOrDefault(true)
        if (preV11) {
            return ShizukuState(
                isInstalled = true,
                isBinderAlive = true,
                hasPermission = false,
                shizukuVersion = version,
                status = ShizukuConnectionStatus.PERMISSION_REQUIRED,
                compatibilityNote = "Installed Shizuku version is older than v11 and unsupported."
            )
        }
        val granted = runCatching {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)

        return if (granted) {
            ShizukuState(
                isInstalled = true,
                isBinderAlive = true,
                hasPermission = true,
                shizukuVersion = version,
                status = ShizukuConnectionStatus.CONNECTED,
                compatibilityNote = "Shizuku v${version ?: "?"} connected. Supported shell-level operations are available."
            )
        } else {
            ShizukuState(
                isInstalled = true,
                isBinderAlive = true,
                hasPermission = false,
                shizukuVersion = version,
                status = ShizukuConnectionStatus.PERMISSION_REQUIRED,
                compatibilityNote = "Shizuku is running, but Device Plus has not been granted permission yet."
            )
        }
    }

    private fun isShizukuAppInstalled(): Boolean {
        return runCatching {
            context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0)
            true
        }.getOrDefault(false)
    }

    fun requestPermission(): Boolean {
        val current = refreshState()
        if (!current.isBinderAlive) return false
        if (current.hasPermission) return true
        return runCatching {
            if (!Shizuku.isPreV11()) {
                Shizuku.requestPermission(PERMISSION_REQUEST_CODE)
                true
            } else {
                false
            }
        }.getOrDefault(false)
    }

    private suspend fun runSafeShellCommand(args: Array<String>): Result<String> = withContext(Dispatchers.IO) {
        val current = refreshState()
        if (current.status != ShizukuConnectionStatus.CONNECTED) {
            return@withContext Result.failure(IllegalStateException(current.compatibilityNote))
        }
        runCatching {
            val newProcessMethod = Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            ).apply { isAccessible = true }
            val process = newProcessMethod.invoke(null, args, null, null) as Process
            val stdout = process.inputStream.bufferedReader().use { it.readText() }
            val stderr = process.errorStream.bufferedReader().use { it.readText() }
            val finished = process.waitFor(10, TimeUnit.SECONDS)
            if (!finished) {
                process.destroy()
                error("Command timed out")
            }
            val code = process.exitValue()
            if (code != 0) {
                error(stderr.ifBlank { "Exit code $code" })
            }
            stdout.trim()
        }
    }

    suspend fun forceStopPackage(packageName: String): AdvancedControlResult {
        if (!PACKAGE_REGEX.matches(packageName) || packageName == context.packageName) {
            return AdvancedControlResult("Force Stop", packageName, false, "Invalid or self package name.")
        }
        val res = runSafeShellCommand(arrayOf("am", "force-stop", packageName))
        return AdvancedControlResult(
            operationName = "Force Stop",
            target = packageName,
            succeeded = res.isSuccess,
            output = res.fold(
                onSuccess = { "Force-stopped $packageName via ActivityManager." },
                onFailure = { it.message ?: "Operation failed or permission revoked." }
            )
        )
    }

    suspend fun setPackageEnabled(packageName: String, enable: Boolean): AdvancedControlResult {
        if (!PACKAGE_REGEX.matches(packageName) || packageName == context.packageName) {
            return AdvancedControlResult("Package State", packageName, false, "Invalid or self package name.")
        }
        val cmd = if (enable) {
            arrayOf("pm", "enable", packageName)
        } else {
            arrayOf("pm", "disable-user", "--user", "0", packageName)
        }
        val res = runSafeShellCommand(cmd)
        return AdvancedControlResult(
            operationName = if (enable) "Enable Package" else "Disable Package",
            target = packageName,
            succeeded = res.isSuccess,
            output = res.fold(
                onSuccess = { it.ifBlank { "Updated package state for $packageName." } },
                onFailure = { it.message ?: "Operation not permitted on this package." }
            )
        )
    }

    suspend fun getPackageDiagnostics(packageName: String): AdvancedControlResult {
        if (!PACKAGE_REGEX.matches(packageName)) {
            return AdvancedControlResult("Package Diagnostics", packageName, false, "Invalid package name.")
        }
        val res = runSafeShellCommand(arrayOf("dumpsys", "package", packageName))
        return AdvancedControlResult(
            operationName = "Package Diagnostics",
            target = packageName,
            succeeded = res.isSuccess,
            output = res.fold(
                onSuccess = { raw -> raw.lineSequence().take(45).joinToString("\n") },
                onFailure = { it.message ?: "Unable to read package diagnostics." }
            )
        )
    }

    suspend fun getSystemSetting(key: String): AdvancedControlResult {
        val namespace = SAFE_SETTINGS_KEYS[key]
            ?: return AdvancedControlResult("Read Setting", key, false, "Setting key not in safe allowlist.")
        val res = runSafeShellCommand(arrayOf("settings", "get", namespace, key))
        return AdvancedControlResult(
            operationName = "Read Setting",
            target = "$namespace/$key",
            succeeded = res.isSuccess,
            output = res.fold(
                onSuccess = { it.ifBlank { "null" } },
                onFailure = { it.message ?: "Failed to read setting." }
            )
        )
    }

    suspend fun putSystemSetting(key: String, value: String): AdvancedControlResult {
        val namespace = SAFE_SETTINGS_KEYS[key]
            ?: return AdvancedControlResult("Update Setting", key, false, "Setting key not in safe allowlist.")
        val valid = value.toFloatOrNull() != null
        if (!valid) {
            return AdvancedControlResult("Update Setting", key, false, "Only numeric values are permitted.")
        }
        val res = runSafeShellCommand(arrayOf("settings", "put", namespace, key, value))
        return AdvancedControlResult(
            operationName = "Update Setting",
            target = "$namespace/$key=$value",
            succeeded = res.isSuccess,
            output = res.fold(
                onSuccess = { "Updated $namespace/$key to $value." },
                onFailure = { it.message ?: "Failed to update setting." }
            )
        )
    }

    suspend fun getSystemThermalDump(): AdvancedControlResult {
        val res = runSafeShellCommand(arrayOf("dumpsys", "thermalservice"))
        return AdvancedControlResult(
            operationName = "Thermal Service Dump",
            target = "thermalservice",
            succeeded = res.isSuccess,
            output = res.fold(
                onSuccess = { raw -> raw.lineSequence().take(40).joinToString("\n") },
                onFailure = { it.message ?: "Unable to query thermalservice." }
            )
        )
    }
}
