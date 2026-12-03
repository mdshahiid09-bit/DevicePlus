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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.deviceplus.android.R
import com.deviceplus.android.ui.components.DevicePlusTopBar
import com.deviceplus.android.ui.components.GlassCard
import com.deviceplus.android.ui.components.KeyValueRow
import com.deviceplus.android.ui.components.StatusPill
import com.deviceplus.android.ui.theme.AmberWarn
import com.deviceplus.android.ui.theme.CoralHot
import com.deviceplus.android.ui.theme.EmeraldOk
import com.deviceplus.android.ui.viewmodel.CoreMonitorViewModel
import com.deviceplus.android.ui.viewmodel.ToolsViewModel
import com.deviceplus.android.util.Formatters

@Composable
fun NetworkManagerScreen(
    toolsVm: ToolsViewModel,
    onBack: () -> Unit
) {
    val net by toolsVm.networkSnapshot.collectAsStateWithLifecycle()
    val latency by toolsVm.latencyResult.collectAsStateWithLifecycle()
    val speed by toolsVm.speedProbeResult.collectAsStateWithLifecycle()
    val isTesting by toolsVm.isTestingNetwork.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { toolsVm.refreshNetwork() }

    Scaffold(
        topBar = {
            DevicePlusTopBar(
                title = "Network Manager",
                onBack = onBack,
                actions = {
                    IconButton(onClick = { toolsVm.refreshNetwork() }) {
                        Icon(painterResource(R.drawable.ic_refresh), "Refresh", Modifier.size(22.dp))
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
                    Text("Active Connection", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    KeyValueRow("Status", if (net.isConnected) "Connected" else "Offline")
                    KeyValueRow("Transport", net.transportType)
                    KeyValueRow("Validated Internet", if (net.hasValidatedInternet) "Yes" else "No")
                    KeyValueRow("Metered", if (net.isMetered) "Yes" else "No")
                    if (net.transportType == "Wi-Fi") {
                        KeyValueRow("Wi-Fi SSID", net.wifiSsid ?: "Location/Wi-Fi permission required")
                        KeyValueRow("Link Speed", net.wifiLinkSpeedMbps?.let { "$it Mbps" } ?: "Unavailable")
                        KeyValueRow("Signal (RSSI)", net.wifiRssiDbm?.let { "$it dBm" } ?: "Unavailable")
                        KeyValueRow("Frequency", net.wifiFrequencyMhz?.let { "$it MHz" } ?: "Unavailable")
                    }
                }
            }

            item {
                GlassCard {
                    Text("Traffic Since Boot (TrafficStats)", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    KeyValueRow("Total Received", Formatters.formatBytes(net.totalRxBytes))
                    KeyValueRow("Total Transmitted", Formatters.formatBytes(net.totalTxBytes))
                    KeyValueRow("Mobile Received", Formatters.formatBytes(net.mobileRxBytes))
                    KeyValueRow("Mobile Transmitted", Formatters.formatBytes(net.mobileTxBytes))
                }
            }

            item {
                GlassCard {
                    Text("Connectivity, Latency & Speed Probe", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { toolsVm.runNetworkDiagnostics() },
                        enabled = !isTesting,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        if (isTesting) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Text("Run Latency & Speed Test")
                        }
                    }
                    latency?.let { lat ->
                        Spacer(Modifier.height(10.dp))
                        KeyValueRow(
                            "TCP Latency (${lat.host}:${lat.port})",
                            if (lat.reachable) "${lat.latencyMs} ms" else (lat.errorMessage ?: "Failed")
                        )
                    }
                    speed?.let { sp ->
                        KeyValueRow(
                            "Download Probe",
                            sp.mbps?.let { "%.2f Mbps (${sp.durationMs} ms)".format(it) }
                                ?: (sp.errorMessage ?: "Failed")
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DeviceInfoScreen(
    coreVm: CoreMonitorViewModel,
    toolsVm: ToolsViewModel,
    onBack: () -> Unit
) {
    val spec by toolsVm.deviceSpec.collectAsStateWithLifecycle()
    val cpu by coreVm.cpuInfo.collectAsStateWithLifecycle()
    val memory by coreVm.memorySnapshot.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { toolsVm.refreshDeviceAndPermissions() }

    Scaffold(
        topBar = { DevicePlusTopBar("Device Information", onBack = onBack) },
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
                    Text("Identity & Build", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    KeyValueRow("Manufacturer", spec.manufacturer)
                    KeyValueRow("Model", spec.model)
                    KeyValueRow("Brand / Device", "${spec.brand} / ${spec.device}")
                    KeyValueRow("Board / Hardware", "${spec.board} / ${spec.hardware}")
                    KeyValueRow("Android Version", "${spec.androidVersion} (SDK ${spec.sdkInt})")
                    KeyValueRow("Security Patch", spec.securityPatch)
                    KeyValueRow("Build ID", spec.buildId)
                    KeyValueRow("Uptime", Formatters.formatDuration(spec.uptimeMillis))
                }
            }
            item {
                GlassCard {
                    Text("Display & Hardware", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    KeyValueRow("Resolution", "${spec.screenWidthPx} x ${spec.screenHeightPx} px")
                    KeyValueRow("Density", "${spec.densityDpi} dpi")
                    KeyValueRow("Refresh Rate", "${"%.1f".format(spec.refreshRateHz)} Hz")
                    KeyValueRow("CPU Architecture", "${cpu.architecture} (${cpu.coreCount} cores)")
                    KeyValueRow("Total RAM", Formatters.formatBytes(memory.systemTotalBytes))
                    KeyValueRow("Detected Sensors", "${spec.sensorCount}")
                }
            }
            item {
                GlassCard {
                    Text("Hardware Capabilities (${spec.hardwareFeatures.size})", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    spec.hardwareFeatures.take(25).forEach { feat ->
                        Text(
                            text = feat,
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
fun SensorCenterScreen(
    toolsVm: ToolsViewModel,
    onBack: () -> Unit
) {
    val sensors by toolsVm.sensors.collectAsStateWithLifecycle()
    val liveValues by toolsVm.liveSensorValues.collectAsStateWithLifecycle()

    DisposableEffect(Unit) {
        toolsVm.startSensorMonitoring()
        onDispose { toolsVm.stopSensorMonitoring() }
    }

    Scaffold(
        topBar = { DevicePlusTopBar("Sensor Center", onBack = onBack) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                GlassCard {
                    Text("Detected Hardware Sensors: ${sensors.size}", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Only sensors physically reported by SensorManager are shown.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(sensors) { sensor ->
                val values = liveValues[sensor.type]
                GlassCard {
                    Text(sensor.typeLabel, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${sensor.name} (${sensor.vendor})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    KeyValueRow("Power / Range", "${sensor.powerMa} mA • Max ${sensor.maximumRange}")
                    if (!values.isNullOrEmpty()) {
                        KeyValueRow(
                            "Live Reading",
                            values.joinToString(", ") { "%.2f".format(it) },
                            valueColor = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SecurityPrivacyScreen(
    coreVm: CoreMonitorViewModel,
    toolsVm: ToolsViewModel,
    onBack: () -> Unit
) {
    val audit by toolsVm.permissionAudit.collectAsStateWithLifecycle()
    val spec by toolsVm.deviceSpec.collectAsStateWithLifecycle()
    val shizuku by coreVm.shizukuState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(Unit) { toolsVm.refreshDeviceAndPermissions() }

    Scaffold(
        topBar = { DevicePlusTopBar("Security & Privacy", onBack = onBack) },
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
                    Text("Platform Security & Shizuku", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    KeyValueRow("Security Patch Level", spec.securityPatch)
                    KeyValueRow("Shizuku Privilege State", shizuku.status.label)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Device Plus operates offline with local Room & DataStore storage. It is a diagnostics utility, not an antivirus scanner.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                GlassCard {
                    Text("System Privacy Shortcuts", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_PRIVACY_SETTINGS)) } },
                            modifier = Modifier.weight(1f)
                        ) { Text("Privacy") }
                        OutlinedButton(
                            onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) } },
                            modifier = Modifier.weight(1f)
                        ) { Text("Accessibility") }
                    }
                }
            }

            item {
                Text("Device Plus Permission Audit", style = MaterialTheme.typography.titleMedium)
            }

            items(audit) { item ->
                GlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                item.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        StatusPill(
                            text = if (item.isGranted) "Granted" else "Not Granted",
                            color = if (item.isGranted) EmeraldOk else AmberWarn
                        )
                    }
                }
            }
        }
    }
}
