package com.deviceplus.android.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.deviceplus.android.R
import com.deviceplus.android.domain.model.ShizukuConnectionStatus
import com.deviceplus.android.ui.components.AnimatedThermalGauge
import com.deviceplus.android.ui.components.GlassCard
import com.deviceplus.android.ui.components.ModuleTileCard
import com.deviceplus.android.ui.components.StatusPill
import com.deviceplus.android.ui.navigation.Routes
import com.deviceplus.android.ui.theme.AmberWarn
import com.deviceplus.android.ui.theme.CoralHot
import com.deviceplus.android.ui.theme.CyanPulse
import com.deviceplus.android.ui.theme.ElectricBlue
import com.deviceplus.android.ui.theme.EmeraldOk
import com.deviceplus.android.ui.viewmodel.CoreMonitorViewModel
import com.deviceplus.android.util.Formatters
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(
    onboardingCompleted: Boolean,
    onFinished: (String) -> Unit
) {
    val scale = remember { Animatable(0.8f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch { scale.animateTo(1f, tween(550, easing = FastOutSlowInEasing)) }
        launch { alpha.animateTo(1f, tween(550)) }
        delay(950L)
        onFinished(if (onboardingCompleted) Routes.HOME else Routes.ONBOARDING)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surface
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .scale(scale.value)
                .alpha(alpha.value)
        ) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_thermostat),
                    contentDescription = "Device Plus",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(44.dp)
                )
            }
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "Device Plus",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Thermal & System Diagnostics",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun OnboardingScreen(
    onComplete: () -> Unit
) {
    val pages = listOf(
        Triple(
            R.drawable.ic_thermostat,
            "Honest Thermal & Device Telemetry",
            "Device Plus reads real Android BatteryManager, PowerManager thermal status, ActivityManager RAM, and hardware sensors without fake metrics."
        ),
        Triple(
            R.drawable.ic_snowflake,
            "Standard Mode & Smart Cooling",
            "Analyze thermal warnings and launch supported system optimizations like Battery Saver, Display settings, and Do Not Disturb with full transparency."
        ),
        Triple(
            R.drawable.ic_terminal,
            "Optional Shizuku Advanced Mode",
            "Connect Shizuku via Wireless Debugging to unlock supported package controls and diagnostics. Standard Mode always works even without Shizuku."
        )
    )
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onComplete) {
                    Text("Skip")
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f)
            ) { index ->
                val (iconRes, title, desc) = pages[index]
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(iconRes),
                            contentDescription = title,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(28.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = desc,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(pages.size) { idx ->
                        val active = pagerState.currentPage == idx
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(if (active) 24.dp else 8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) MaterialTheme.colorScheme.secondary
                                    else MaterialTheme.colorScheme.outline
                                )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = {
                        if (pagerState.currentPage < pages.lastIndex) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        } else {
                            onComplete()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(if (pagerState.currentPage == pages.lastIndex) "Get Started" else "Next")
                }
            }
        }
    }
}

@Composable
fun HomeDashboardScreen(
    coreVm: CoreMonitorViewModel,
    onNavigate: (String) -> Unit
) {
    val thermal by coreVm.thermalReading.collectAsStateWithLifecycle()
    val battery by coreVm.batterySnapshot.collectAsStateWithLifecycle()
    val cpu by coreVm.cpuInfo.collectAsStateWithLifecycle()
    val memory by coreVm.memorySnapshot.collectAsStateWithLifecycle()
    val shizuku by coreVm.shizukuState.collectAsStateWithLifecycle()
    val prefs by coreVm.preferences.collectAsStateWithLifecycle()

    val isAdvanced = shizuku.status == ShizukuConnectionStatus.CONNECTED && prefs.shizukuAdvancedEnabled
    val isHot = (thermal.batteryTempCelsius ?: 0f) >= prefs.thermalAlertThresholdC ||
        thermal.thermalStatus.severityRank >= 2

    val ramUsedPct = Formatters.percent(memory.systemUsedBytes, memory.systemTotalBytes)

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Device Plus",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        StatusPill(
                            text = if (isAdvanced) "Advanced Mode (Shizuku)" else "Standard Mode",
                            color = if (isAdvanced) CyanPulse else ElectricBlue,
                            iconRes = if (isAdvanced) R.drawable.ic_terminal else R.drawable.ic_shield
                        )
                    }
                    Row {
                        IconButton(onClick = { coreVm.refreshLiveReadings() }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_refresh),
                                contentDescription = "Refresh telemetry",
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        IconButton(onClick = { onNavigate(Routes.SETTINGS) }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_settings),
                                contentDescription = "Settings",
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            item {
                AnimatedVisibility(visible = isHot, enter = fadeIn()) {
                    GlassCard(onClick = { onNavigate(Routes.SMART_COOLING) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                painter = painterResource(R.drawable.ic_warning),
                                contentDescription = "Thermal Alert",
                                tint = CoralHot,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Elevated Device Temperature",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CoralHot
                                )
                                Text(
                                    text = "Tap to open Smart Cooling recommendations.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                painter = painterResource(R.drawable.ic_chevron_right),
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            item {
                GlassCard(onClick = { onNavigate(Routes.THERMAL_CENTER) }) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AnimatedThermalGauge(
                            tempCelsius = thermal.batteryTempCelsius,
                            thermalStatus = thermal.thermalStatus,
                            tempUnit = prefs.tempUnit
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onNavigate(Routes.SMART_COOLING) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                )
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_snowflake),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Smart Cooling")
                            }
                            OutlinedButton(
                                onClick = { onNavigate(Routes.THERMAL_CENTER) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Thermal Details")
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GlassCard(
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(Routes.BATTERY_CENTER) }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                painter = painterResource(R.drawable.ic_battery),
                                contentDescription = "Battery",
                                tint = EmeraldOk,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Battery", style = MaterialTheme.typography.titleMedium)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "${battery.percentage}%",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${battery.statusLabel} • ${battery.chargingSource.label}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    GlassCard(
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(Routes.CPU_RAM) }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                painter = painterResource(R.drawable.ic_cpu),
                                contentDescription = "RAM",
                                tint = CyanPulse,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("RAM & CPU", style = MaterialTheme.typography.titleMedium)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "$ramUsedPct% RAM",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        LinearProgressIndicator(
                            progress = { ramUsedPct / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp)
                                .height(6.dp)
                                .clip(CircleShape)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${cpu.coreCount} Cores • ${Formatters.formatBytes(memory.systemAvailableBytes)} free",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Text(
                    text = "Device Modules",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            val modules = listOf(
                Triple("Gaming Center", "Game profiles, DND & timer", R.drawable.ic_gamepad to Routes.GAMING_CENTER),
                Triple("Storage Manager", "Categories, large & duplicate files", R.drawable.ic_storage to Routes.STORAGE_MANAGER),
                Triple("App Manager", "Installed apps & permissions", R.drawable.ic_apps to Routes.APP_MANAGER),
                Triple("Network Manager", "Wi-Fi, traffic & latency test", R.drawable.ic_network to Routes.NETWORK_MANAGER),
                Triple("Device Info", "Hardware, display & build specs", R.drawable.ic_device to Routes.DEVICE_INFO),
                Triple("Sensor Center", "Live hardware sensor readings", R.drawable.ic_sensor to Routes.SENSOR_CENTER),
                Triple("Security & Privacy", "Permissions & patch status", R.drawable.ic_shield to Routes.SECURITY_PRIVACY),
                Triple("Shizuku Center", "Connection & Wireless Debugging", R.drawable.ic_terminal to Routes.SHIZUKU_CENTER),
                Triple("Advanced Control", "Shizuku package & system tools", R.drawable.ic_tune to Routes.ADVANCED_CONTROL),
                Triple("Smart Automation", "Thresholds & WorkManager alerts", R.drawable.ic_automation to Routes.SMART_AUTOMATION),
                Triple("History & Reports", "Temperature, battery & actions", R.drawable.ic_history to Routes.HISTORY_REPORTS),
                Triple("Diagnostic Export", "Export & share system report", R.drawable.ic_export to Routes.DIAGNOSTIC_EXPORT)
            )

            items(modules.chunked(2).size) { rowIdx ->
                val pair = modules.chunked(2)[rowIdx]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { (title, sub, iconRoute) ->
                        ModuleTileCard(
                            title = title,
                            subtitle = sub,
                            iconRes = iconRoute.first,
                            accentColor = if (iconRoute.second == Routes.ADVANCED_CONTROL && !isAdvanced) AmberWarn
                            else MaterialTheme.colorScheme.primary,
                            onClick = { onNavigate(iconRoute.second) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
