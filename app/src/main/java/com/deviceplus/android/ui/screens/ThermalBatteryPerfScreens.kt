package com.deviceplus.android.ui.screens

import android.content.Intent
import android.provider.Settings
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.deviceplus.android.R
import com.deviceplus.android.ui.components.AnimatedThermalGauge
import com.deviceplus.android.ui.components.DevicePlusTopBar
import com.deviceplus.android.ui.components.GlassCard
import com.deviceplus.android.ui.components.KeyValueRow
import com.deviceplus.android.ui.components.StatusPill
import com.deviceplus.android.ui.components.UnavailableStateCard
import com.deviceplus.android.ui.theme.AmberWarn
import com.deviceplus.android.ui.theme.CoralHot
import com.deviceplus.android.ui.theme.EmeraldOk
import com.deviceplus.android.ui.viewmodel.CoreMonitorViewModel
import com.deviceplus.android.util.Formatters

@Composable
fun ThermalCenterScreen(
    coreVm: CoreMonitorViewModel,
    onBack: () -> Unit,
    onOpenSmartCooling: () -> Unit
) {
    val thermal by coreVm.thermalReading.collectAsStateWithLifecycle()
    val history by coreVm.thermalHistory.collectAsStateWithLifecycle()
    val prefs by coreVm.preferences.collectAsStateWithLifecycle()

    Scaffold(
        topBar = { DevicePlusTopBar("Thermal Center", onBack = onBack) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                GlassCard {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AnimatedThermalGauge(
                            tempCelsius = thermal.batteryTempCelsius,
                            thermalStatus = thermal.thermalStatus,
                            tempUnit = prefs.tempUnit
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        KeyValueRow("PowerManager Status", thermal.thermalStatus.label)
                        KeyValueRow(
                            "Thermal Headroom (API)",
                            thermal.thermalHeadroom?.let { "%.2f".format(it) } ?: "Unavailable on device"
                        )
                        KeyValueRow("Charging State", if (thermal.isCharging) "Charging (adds heat)" else "Discharging")
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onOpenSmartCooling,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Smart Cooling")
                            }
                            OutlinedButton(
                                onClick = { coreVm.recordCurrentSnapshotToHistory() },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Log Snapshot")
                            }
                        }
                    }
                }
            }

            item {
                GlassCard {
                    Text("Overheating Alert Threshold", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Alert above ${Formatters.formatTemp(prefs.thermalAlertThresholdC, prefs.tempUnit)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(
                        value = prefs.thermalAlertThresholdC,
                        onValueChange = { coreVm.updateThermalThreshold(it) },
                        valueRange = 36f..50f
                    )
                }
            }

            item {
                if (thermal.hardwareThermalZones.isEmpty()) {
                    UnavailableStateCard(
                        title = "Kernel Thermal Zones Restricted",
                        reason = "Android SELinux policies restrict direct /sys/class/thermal reads on this device. BatteryManager and PowerManager thermal APIs remain active."
                    )
                } else {
                    GlassCard {
                        Text("Accessible Hardware Thermal Zones", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        thermal.hardwareThermalZones.forEach { zone ->
                            KeyValueRow(zone.name, Formatters.formatTemp(zone.tempCelsius, prefs.tempUnit))
                        }
                    }
                }
            }

            item {
                Text("Recent Thermal History", style = MaterialTheme.typography.titleMedium)
            }

            if (history.isEmpty()) {
                item {
                    UnavailableStateCard(
                        title = "No Recorded Thermal History",
                        reason = "Tap 'Log Snapshot' above or enable periodic monitoring in Smart Automation to record real readings."
                    )
                }
            } else {
                items(history.take(15)) { item ->
                    GlassCard {
                        KeyValueRow(
                            Formatters.formatTimestamp(item.timestampMillis),
                            "${Formatters.formatTemp(item.batteryTempC, prefs.tempUnit)} (${item.thermalStatusLabel})"
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SmartCoolingScreen(
    coreVm: CoreMonitorViewModel,
    onBack: () -> Unit
) {
    val recommendations by coreVm.coolingRecommendations.collectAsStateWithLifecycle()
    val summary by coreVm.coolingSummary.collectAsStateWithLifecycle()
    val isRunning by coreVm.isCoolingRunning.collectAsStateWithLifecycle()
    val thermal by coreVm.thermalReading.collectAsStateWithLifecycle()
    val prefs by coreVm.preferences.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        coreVm.loadCoolingRecommendations()
    }

    Scaffold(
        topBar = { DevicePlusTopBar("Smart Cooling Engine", onBack = onBack) },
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
                    Text("Live Thermal Baseline", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    KeyValueRow("Battery Temperature", Formatters.formatTemp(thermal.batteryTempCelsius, prefs.tempUnit))
                    KeyValueRow("Thermal Status", thermal.thermalStatus.label)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Software optimizations reduce background load and display power. Physical cooling occurs naturally as power draw drops.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(recommendations, key = { it.id }) { rec ->
                GlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = rec.selectedByUser && rec.isSupportedOnDevice,
                            enabled = rec.isSupportedOnDevice,
                            onCheckedChange = { coreVm.toggleCoolingRecommendation(rec.id) }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rec.title, style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = rec.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!rec.isSupportedOnDevice && rec.unsupportedReason != null) {
                                Spacer(modifier = Modifier.height(4.dp))
                                StatusPill(rec.unsupportedReason, AmberWarn, R.drawable.ic_info)
                            }
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = { coreVm.runSmartCooling() },
                    enabled = !isRunning && recommendations.any { it.selectedByUser && it.isSupportedOnDevice },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    if (isRunning) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(
                            painter = painterResource(R.drawable.ic_snowflake),
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Run Approved Actions")
                    }
                }
            }

            summary?.let { sum ->
                item {
                    GlassCard {
                        Text("Verified Execution Summary", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = sum.note,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        sum.results.forEach { res ->
                            KeyValueRow(
                                label = res.title,
                                value = if (res.succeeded) "Done" else "Skipped",
                                valueColor = if (res.succeeded) EmeraldOk else AmberWarn
                            )
                            Text(
                                text = res.verifiedDetail,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BatteryCenterScreen(
    coreVm: CoreMonitorViewModel,
    onBack: () -> Unit
) {
    val battery by coreVm.batterySnapshot.collectAsStateWithLifecycle()
    val history by coreVm.batteryHistory.collectAsStateWithLifecycle()
    val prefs by coreVm.preferences.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Scaffold(
        topBar = { DevicePlusTopBar("Battery Center", onBack = onBack) },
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
                        Column {
                            Text("${battery.percentage}%", style = MaterialTheme.typography.headlineLarge)
                            Text(
                                text = "${battery.statusLabel} • ${battery.chargingSource.label}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(
                            text = if (battery.isPowerSaveMode) "Battery Saver ON" else "Battery Saver OFF",
                            color = if (battery.isPowerSaveMode) EmeraldOk else AmberWarn,
                            iconRes = R.drawable.ic_battery
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    KeyValueRow("Temperature", Formatters.formatTemp(battery.tempCelsius, prefs.tempUnit))
                    KeyValueRow("Health", battery.health.label)
                    KeyValueRow("Voltage", battery.voltageMv?.let { "$it mV" } ?: "Unavailable")
                    KeyValueRow("Technology", battery.technology ?: "Unavailable")
                    KeyValueRow(
                        "Instant Current",
                        battery.currentNowMicroAmps?.let { "${it / 1000} mA" } ?: "Unavailable"
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS))
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Battery Saver")
                        }
                        OutlinedButton(
                            onClick = { coreVm.recordCurrentSnapshotToHistory() },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Log Battery")
                        }
                    }
                }
            }

            item {
                Text("Battery History", style = MaterialTheme.typography.titleMedium)
            }

            if (history.isEmpty()) {
                item {
                    UnavailableStateCard(
                        title = "No Battery Logs Yet",
                        reason = "Tap 'Log Battery' or enable background diagnostics to track real battery percentage and temperature."
                    )
                }
            } else {
                items(history.take(15)) { entry ->
                    GlassCard {
                        KeyValueRow(
                            Formatters.formatTimestamp(entry.timestampMillis),
                            "${entry.percentage}% • ${Formatters.formatTemp(entry.tempCelsius, prefs.tempUnit)} (${entry.chargingSource})"
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CpuRamMonitorScreen(
    coreVm: CoreMonitorViewModel,
    onBack: () -> Unit
) {
    val cpu by coreVm.cpuInfo.collectAsStateWithLifecycle()
    val memory by coreVm.memorySnapshot.collectAsStateWithLifecycle()
    val history by coreVm.memoryHistory.collectAsStateWithLifecycle()

    val usedPct = Formatters.percent(memory.systemUsedBytes, memory.systemTotalBytes)

    Scaffold(
        topBar = { DevicePlusTopBar("CPU & RAM Monitor", onBack = onBack) },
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
                    Text("Processor Information", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    KeyValueRow("Processor", cpu.processorName)
                    KeyValueRow("Hardware", cpu.hardware)
                    KeyValueRow("Architecture", cpu.architecture)
                    KeyValueRow("ABIs", cpu.supportedAbis.joinToString(", "))
                    KeyValueRow("Logical Cores", "${cpu.coreCount}")
                    KeyValueRow("Load Average", cpu.loadAverage ?: "Restricted by SELinux")
                }
            }

            item {
                val accessibleFreqs = cpu.currentFrequenciesKhz.filterNotNull()
                if (accessibleFreqs.isEmpty()) {
                    UnavailableStateCard(
                        title = "Per-Core Frequencies Restricted",
                        reason = "Android SELinux restricts reading /sys/devices/system/cpu/*/cpufreq on this device. Device Plus never fabricates CPU usage percentages."
                    )
                } else {
                    GlassCard {
                        Text("Accessible Core Frequencies", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        cpu.currentFrequenciesKhz.forEachIndexed { idx, khz ->
                            KeyValueRow(
                                "Core $idx",
                                khz?.let { "${it / 1000} MHz" } ?: "Restricted"
                            )
                        }
                    }
                }
            }

            item {
                GlassCard {
                    Text("System-Wide Memory (ActivityManager)", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { usedPct / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    KeyValueRow("Total RAM", Formatters.formatBytes(memory.systemTotalBytes))
                    KeyValueRow("Used RAM", "${Formatters.formatBytes(memory.systemUsedBytes)} ($usedPct%)")
                    KeyValueRow("Available RAM", Formatters.formatBytes(memory.systemAvailableBytes))
                    KeyValueRow(
                        "Memory Pressure",
                        if (memory.isLowMemory) "Low Memory Warning" else "Normal",
                        valueColor = if (memory.isLowMemory) CoralHot else EmeraldOk
                    )
                }
            }

            item {
                GlassCard {
                    Text("App-Specific Memory (Device Plus Process)", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    KeyValueRow("Total PSS", "${memory.appPssKb} KB")
                    KeyValueRow("Private Dirty", "${memory.appPrivateDirtyKb} KB")
                }
            }

            item {
                OutlinedButton(
                    onClick = { coreVm.recordCurrentSnapshotToHistory() },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Log Memory Snapshot")
                }
            }

            items(history.take(10)) { item ->
                GlassCard {
                    KeyValueRow(
                        Formatters.formatTimestamp(item.timestampMillis),
                        "${Formatters.formatBytes(item.usedBytes)} / ${Formatters.formatBytes(item.totalBytes)}"
                    )
                }
            }
        }
    }
}
