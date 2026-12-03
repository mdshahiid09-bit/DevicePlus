package com.deviceplus.android.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.deviceplus.android.BuildConfig
import com.deviceplus.android.R
import com.deviceplus.android.data.shizuku.ShizukuManager
import com.deviceplus.android.domain.model.AccentPreset
import com.deviceplus.android.domain.model.AppThemeMode
import com.deviceplus.android.domain.model.ShizukuConnectionStatus
import com.deviceplus.android.domain.model.TempUnit
import com.deviceplus.android.ui.components.DevicePlusTopBar
import com.deviceplus.android.ui.components.GlassCard
import com.deviceplus.android.ui.components.KeyValueRow
import com.deviceplus.android.ui.components.StatusPill
import com.deviceplus.android.ui.components.UnavailableStateCard
import com.deviceplus.android.ui.navigation.Routes
import com.deviceplus.android.ui.theme.AmberWarn
import com.deviceplus.android.ui.theme.CoralHot
import com.deviceplus.android.ui.theme.CyanPulse
import com.deviceplus.android.ui.theme.EmeraldOk
import com.deviceplus.android.ui.viewmodel.CoreMonitorViewModel
import com.deviceplus.android.ui.viewmodel.ToolsViewModel
import com.deviceplus.android.util.Formatters
import kotlinx.coroutines.launch

@Composable
fun ShizukuCenterScreen(
    coreVm: CoreMonitorViewModel,
    toolsVm: ToolsViewModel,
    onBack: () -> Unit,
    onOpenAdvancedControl: () -> Unit
) {
    val shizuku by coreVm.shizukuState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Scaffold(
        topBar = { DevicePlusTopBar("Shizuku Connection Center", onBack = onBack) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Connection Status", style = MaterialTheme.typography.titleMedium)
                        StatusPill(
                            text = shizuku.status.label,
                            color = when (shizuku.status) {
                                ShizukuConnectionStatus.CONNECTED -> EmeraldOk
                                ShizukuConnectionStatus.PERMISSION_REQUIRED -> AmberWarn
                                else -> CoralHot
                            },
                            iconRes = R.drawable.ic_terminal
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    KeyValueRow("Shizuku Installed", if (shizuku.isInstalled) "Yes" else "No")
                    KeyValueRow("Binder Alive", if (shizuku.isBinderAlive) "Running" else "Stopped")
                    KeyValueRow("Permission Granted", if (shizuku.hasPermission) "Authorized" else "Not Granted")
                    KeyValueRow("API Version", shizuku.shizukuVersion?.toString() ?: "Unavailable")
                    Spacer(Modifier.height(6.dp))
                    Text(
                        shizuku.compatibilityNote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { toolsVm.refreshShizuku() },
                            modifier = Modifier.weight(1f)
                        ) { Text("Check Status") }
                        if (shizuku.isBinderAlive && !shizuku.hasPermission) {
                            Button(
                                onClick = { toolsVm.requestShizukuPermission() },
                                modifier = Modifier.weight(1f)
                            ) { Text("Grant Permission") }
                        } else if (shizuku.status == ShizukuConnectionStatus.CONNECTED) {
                            Button(
                                onClick = onOpenAdvancedControl,
                                modifier = Modifier.weight(1f)
                            ) { Text("Advanced Control") }
                        }
                    }
                }
            }

            item {
                GlassCard {
                    Text("Wireless Debugging Setup (Android 14)", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "1. Install the official Shizuku app (${ShizukuManager.SHIZUKU_PACKAGE}).\n" +
                            "2. Enable Developer Options & Wireless Debugging.\n" +
                            "3. Open Shizuku -> Start via Wireless Debugging -> Pair with pairing code.\n" +
                            "4. Return here and tap 'Grant Permission'.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Open Developer Options") }
                }
            }
        }
    }
}

@Composable
fun AdvancedControlScreen(
    coreVm: CoreMonitorViewModel,
    toolsVm: ToolsViewModel,
    onBack: () -> Unit,
    onOpenShizukuCenter: () -> Unit
) {
    val shizuku by coreVm.shizukuState.collectAsStateWithLifecycle()
    val prefs by coreVm.preferences.collectAsStateWithLifecycle()
    val results by toolsVm.advancedResults.collectAsStateWithLifecycle()
    var targetPackage by remember { mutableStateOf("") }
    var animScale by remember { mutableStateOf("1.0") }

    val ready = shizuku.status == ShizukuConnectionStatus.CONNECTED && prefs.shizukuAdvancedEnabled

    Scaffold(
        topBar = { DevicePlusTopBar("Advanced Control Center", onBack = onBack) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!ready) {
                item {
                    UnavailableStateCard(
                        title = "Shizuku Advanced Mode Unavailable",
                        reason = if (!prefs.shizukuAdvancedEnabled) {
                            "Advanced Mode is disabled in Settings."
                        } else {
                            shizuku.compatibilityNote
                        },
                        actionLabel = "Open Shizuku Center",
                        onAction = onOpenShizukuCenter
                    )
                }
            } else {
                item {
                    GlassCard {
                        Text("Feature Toggles", style = MaterialTheme.typography.titleMedium)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Force-Stop Operations")
                            Switch(checked = prefs.shizukuForceStopEnabled, onCheckedChange = { coreVm.updateShizukuToggles(forceStop = it) })
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Package Enable/Disable")
                            Switch(checked = prefs.shizukuPackageControlEnabled, onCheckedChange = { coreVm.updateShizukuToggles(pkgControl = it) })
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Safe System Settings")
                            Switch(checked = prefs.shizukuSystemSettingsEnabled, onCheckedChange = { coreVm.updateShizukuToggles(sysSettings = it) })
                        }
                    }
                }

                item {
                    GlassCard {
                        Text("Package Operations", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = targetPackage,
                            onValueChange = { targetPackage = it },
                            label = { Text("Target Package Name (e.g. com.example.app)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { toolsVm.runShizukuForceStop(targetPackage.trim()) },
                                enabled = prefs.shizukuForceStopEnabled && targetPackage.isNotBlank(),
                                modifier = Modifier.weight(1f)
                            ) { Text("Force Stop") }
                            OutlinedButton(
                                onClick = { toolsVm.runShizukuPackageDiagnostics(targetPackage.trim()) },
                                enabled = targetPackage.isNotBlank(),
                                modifier = Modifier.weight(1f)
                            ) { Text("Inspect") }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { toolsVm.runShizukuPackageToggle(targetPackage.trim(), enable = false) },
                                enabled = prefs.shizukuPackageControlEnabled && targetPackage.isNotBlank(),
                                modifier = Modifier.weight(1f)
                            ) { Text("Disable") }
                            OutlinedButton(
                                onClick = { toolsVm.runShizukuPackageToggle(targetPackage.trim(), enable = true) },
                                enabled = prefs.shizukuPackageControlEnabled && targetPackage.isNotBlank(),
                                modifier = Modifier.weight(1f)
                            ) { Text("Enable") }
                        }
                    }
                }

                item {
                    GlassCard {
                        Text("System Diagnostics & Animation Scale", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        Button(
                            onClick = { toolsVm.runShizukuThermalDump() },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Dump Thermal Service (dumpsys)") }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = animScale,
                                onValueChange = { animScale = it },
                                label = { Text("Animator Scale") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { toolsVm.runShizukuSettingUpdate("animator_duration_scale", animScale.trim()) },
                                enabled = prefs.shizukuSystemSettingsEnabled
                            ) { Text("Apply") }
                        }
                    }
                }
            }

            if (results.isNotEmpty()) {
                item {
                    Text("Operation Log", style = MaterialTheme.typography.titleMedium)
                }
                items(results) { res ->
                    GlassCard {
                        KeyValueRow(
                            "${res.operationName} (${res.target})",
                            if (res.succeeded) "Success" else "Failed",
                            valueColor = if (res.succeeded) EmeraldOk else CoralHot
                        )
                        Text(
                            res.output,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SmartAutomationScreen(
    coreVm: CoreMonitorViewModel,
    onBack: () -> Unit
) {
    val prefs by coreVm.preferences.collectAsStateWithLifecycle()
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        coreVm.updateNotificationsEnabled(granted)
    }

    Scaffold(
        topBar = { DevicePlusTopBar("Smart Automation", onBack = onBack) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassCard {
                    Text("WorkManager Periodic Diagnostics", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Runs battery-efficient periodic checks without persistent background services.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Enable Diagnostic Alerts")
                        Switch(
                            checked = prefs.notificationsEnabled,
                            onCheckedChange = { want ->
                                if (want) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                else coreVm.updateNotificationsEnabled(false)
                            }
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Charging Full Reminders (95%+)")
                        Switch(checked = prefs.chargingAlertEnabled, onCheckedChange = { coreVm.updateChargingAlert(it) })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Battery Saver Recommendations")
                        Switch(checked = prefs.batterySaverReminderEnabled, onCheckedChange = { coreVm.updateBatterySaverReminder(it) })
                    }
                }
            }

            item {
                GlassCard {
                    Text("Monitoring Interval: ${prefs.monitoringIntervalMinutes} min", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(15, 30, 60, 120).forEach { mins ->
                            FilterChip(
                                selected = prefs.monitoringIntervalMinutes == mins,
                                onClick = { coreVm.updateMonitoringInterval(mins) },
                                label = { Text("${mins}m") }
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Thermal Warning Threshold: ${Formatters.formatTemp(prefs.thermalAlertThresholdC, prefs.tempUnit)}")
                    Slider(
                        value = prefs.thermalAlertThresholdC,
                        onValueChange = { coreVm.updateThermalThreshold(it) },
                        valueRange = 36f..50f
                    )
                    Text("Low Storage Alert: ${prefs.lowStorageAlertPercent}% used")
                    Slider(
                        value = prefs.lowStorageAlertPercent.toFloat(),
                        onValueChange = { coreVm.updateLowStorageThreshold(it.toInt()) },
                        valueRange = 75f..95f
                    )
                }
            }
        }
    }
}

@Composable
fun HistoryReportsScreen(
    coreVm: CoreMonitorViewModel,
    toolsVm: ToolsViewModel,
    onBack: () -> Unit,
    onOpenExport: () -> Unit
) {
    val thermal by coreVm.thermalHistory.collectAsStateWithLifecycle()
    val battery by coreVm.batteryHistory.collectAsStateWithLifecycle()
    val actions by coreVm.optimizationHistory.collectAsStateWithLifecycle()
    val games by toolsVm.gamingSessions.collectAsStateWithLifecycle()
    val prefs by coreVm.preferences.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            DevicePlusTopBar(
                title = "History & Reports",
                onBack = onBack,
                actions = {
                    OutlinedButton(onClick = onOpenExport, modifier = Modifier.padding(end = 8.dp)) {
                        Text("Export")
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassCard {
                    Text("Recorded Summary", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    KeyValueRow("Thermal Readings", "${thermal.size}")
                    KeyValueRow("Battery Logs", "${battery.size}")
                    KeyValueRow("Gaming Sessions", "${games.size}")
                    KeyValueRow("Optimization Actions", "${actions.size}")
                }
            }

            if (actions.isNotEmpty()) {
                item { Text("Recent Optimization Actions", style = MaterialTheme.typography.titleMedium) }
                items(actions.take(15)) { act ->
                    GlassCard {
                        KeyValueRow(act.actionTitle, act.modeLabel, if (act.succeeded) EmeraldOk else AmberWarn)
                        Text(act.resultSummary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            if (thermal.isNotEmpty()) {
                item { Text("Recent Thermal Logs", style = MaterialTheme.typography.titleMedium) }
                items(thermal.take(15)) { t ->
                    GlassCard {
                        KeyValueRow(
                            Formatters.formatTimestamp(t.timestampMillis),
                            "${Formatters.formatTemp(t.batteryTempC, prefs.tempUnit)} • ${t.thermalStatusLabel}"
                        )
                    }
                }
            }

            if (thermal.isEmpty() && actions.isEmpty() && battery.isEmpty() && games.isEmpty()) {
                item {
                    UnavailableStateCard(
                        title = "No Recorded History",
                        reason = "Device Plus only stores real readings and genuine executed actions. Use Thermal Center, Smart Cooling, or Smart Automation to record data."
                    )
                }
            }
        }
    }
}

@Composable
fun DiagnosticExportScreen(
    coreVm: CoreMonitorViewModel,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var reportText by remember { mutableStateOf("") }

    val saveDocLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri: Uri? ->
        if (uri != null && reportText.isNotBlank()) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(reportText.toByteArray())
                }
            }
        }
    }

    Scaffold(
        topBar = { DevicePlusTopBar("Diagnostic Export", onBack = onBack) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassCard {
                    Text("Generate Live Diagnostic Report", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Compiles current thermal, battery, CPU, RAM, network, device build, and Shizuku telemetry into a portable Markdown report.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            scope.launch { reportText = coreVm.buildDiagnosticReportMarkdown() }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Generate Report") }
                }
            }

            if (reportText.isNotBlank()) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { saveDocLauncher.launch("device-plus-report.md") },
                            modifier = Modifier.weight(1f)
                        ) { Text("Save .md") }
                        OutlinedButton(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Device Plus Diagnostic Report")
                                    putExtra(Intent.EXTRA_TEXT, reportText)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share Report"))
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Share") }
                    }
                }
                item {
                    GlassCard {
                        Text(reportText, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    coreVm: CoreMonitorViewModel,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit
) {
    val prefs by coreVm.preferences.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var statusMsg by remember { mutableStateOf<String?>(null) }

    val exportSettingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = coreVm.exportSettingsJson()
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                    statusMsg = "Settings exported."
                }
            }
        }
    }

    val importSettingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val text = runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.getOrNull()
                if (text != null) {
                    val res = coreVm.restoreSettingsJson(text)
                    statusMsg = if (res.isSuccess) "Settings restored." else "Invalid settings JSON."
                }
            }
        }
    }

    Scaffold(
        topBar = { DevicePlusTopBar("Settings & Customization", onBack = onBack) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassCard {
                    Text("Theme", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = prefs.themeMode == mode,
                                onClick = { coreVm.updateThemeMode(mode) },
                                label = { Text(mode.label) }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Accent Color", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AccentPreset.entries.take(2).forEach { preset ->
                            FilterChip(
                                selected = prefs.accentPreset == preset,
                                onClick = { coreVm.updateAccentPreset(preset) },
                                label = { Text(preset.label) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AccentPreset.entries.drop(2).forEach { preset ->
                            FilterChip(
                                selected = prefs.accentPreset == preset,
                                onClick = { coreVm.updateAccentPreset(preset) },
                                label = { Text(preset.label) }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Temperature Unit", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TempUnit.entries.forEach { unit ->
                            FilterChip(
                                selected = prefs.tempUnit == unit,
                                onClick = { coreVm.updateTempUnit(unit) },
                                label = { Text(unit.symbol) }
                            )
                        }
                    }
                }
            }

            item {
                GlassCard {
                    Text("Modules & Shizuku", style = MaterialTheme.typography.titleMedium)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Enable Shizuku Advanced Mode")
                        Switch(checked = prefs.shizukuAdvancedEnabled, onCheckedChange = { coreVm.updateShizukuAdvancedEnabled(it) })
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onNavigate(Routes.SHIZUKU_CENTER) }, modifier = Modifier.weight(1f)) {
                            Text("Shizuku")
                        }
                        OutlinedButton(onClick = { onNavigate(Routes.SMART_AUTOMATION) }, modifier = Modifier.weight(1f)) {
                            Text("Automation")
                        }
                    }
                }
            }

            item {
                GlassCard {
                    Text("Data & Backup", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { exportSettingsLauncher.launch("device-plus-settings.json") }, modifier = Modifier.weight(1f)) {
                            Text("Export Settings")
                        }
                        OutlinedButton(onClick = { importSettingsLauncher.launch(arrayOf("application/json")) }, modifier = Modifier.weight(1f)) {
                            Text("Restore")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            coreVm.clearAllHistory()
                            statusMsg = "Local telemetry history cleared."
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Clear Local Room History", color = CoralHot) }
                    statusMsg?.let { msg ->
                        Spacer(Modifier.height(6.dp))
                        Text(msg, style = MaterialTheme.typography.bodyMedium, color = CyanPulse)
                    }
                }
            }

            item {
                GlassCard {
                    Text("About Device Plus", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    KeyValueRow("Application", "Device Plus")
                    KeyValueRow("Package ID", BuildConfig.APPLICATION_ID)
                    KeyValueRow("Version", "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                    KeyValueRow("Privacy", "100% Local • No Cloud • No Tracking")
                }
            }
        }
    }
}
