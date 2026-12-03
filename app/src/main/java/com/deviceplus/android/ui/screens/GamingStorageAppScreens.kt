package com.deviceplus.android.ui.screens

import android.Manifest
import android.content.Intent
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.deviceplus.android.R
import com.deviceplus.android.data.local.entity.GameProfileEntity
import com.deviceplus.android.domain.model.DeviceFileItem
import com.deviceplus.android.domain.model.InstalledAppInfo
import com.deviceplus.android.ui.components.DevicePlusTopBar
import com.deviceplus.android.ui.components.GlassCard
import com.deviceplus.android.ui.components.KeyValueRow
import com.deviceplus.android.ui.components.StatusPill
import com.deviceplus.android.ui.components.UnavailableStateCard
import com.deviceplus.android.ui.theme.AmberWarn
import com.deviceplus.android.ui.theme.CoralHot
import com.deviceplus.android.ui.theme.EmeraldOk
import com.deviceplus.android.ui.viewmodel.CoreMonitorViewModel
import com.deviceplus.android.ui.viewmodel.ToolsViewModel
import com.deviceplus.android.util.Formatters

@Composable
fun GamingCenterScreen(
    coreVm: CoreMonitorViewModel,
    toolsVm: ToolsViewModel,
    onBack: () -> Unit
) {
    val apps by toolsVm.installedApps.collectAsStateWithLifecycle()
    val isLoading by toolsVm.isLoadingApps.collectAsStateWithLifecycle()
    val activePkg by toolsVm.activeGamePackage.collectAsStateWithLifecycle()
    val activeName by toolsVm.activeGameName.collectAsStateWithLifecycle()
    val elapsedMs by toolsVm.activeSessionElapsedMs.collectAsStateWithLifecycle()
    val sessions by toolsVm.gamingSessions.collectAsStateWithLifecycle()
    val profiles by toolsVm.gameProfiles.collectAsStateWithLifecycle()
    val thermal by coreVm.thermalReading.collectAsStateWithLifecycle()
    val memory by coreVm.memorySnapshot.collectAsStateWithLifecycle()
    val prefs by coreVm.preferences.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var useDnd by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (apps.isEmpty()) toolsVm.loadInstalledApps()
    }

    val games = remember(apps) { apps.filter { it.isGame } }

    Scaffold(
        topBar = { DevicePlusTopBar("Gaming Center", onBack = onBack) },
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
                    Text("Live Session Telemetry", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    KeyValueRow("Battery Temp", Formatters.formatTemp(thermal.batteryTempCelsius, prefs.tempUnit))
                    KeyValueRow("Thermal Status", thermal.thermalStatus.label)
                    KeyValueRow("Available RAM", Formatters.formatBytes(memory.systemAvailableBytes))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Enable Do Not Disturb on Start", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = useDnd, onCheckedChange = { useDnd = it })
                    }
                    TextButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                            }
                        }
                    ) {
                        Text("Grant DND Policy Access")
                    }
                }
            }

            if (activePkg != null) {
                item {
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Active: ${activeName ?: activePkg}", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Elapsed: ${Formatters.formatDuration(elapsedMs)}",
                                    style = MaterialTheme.typography.headlineMedium
                                )
                            }
                            Button(onClick = { toolsVm.stopGamingSession() }) {
                                Icon(painterResource(R.drawable.ic_stop), null, Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("End")
                            }
                        }
                    }
                }
            }

            item {
                Text("Installed Games (${games.size})", style = MaterialTheme.typography.titleMedium)
            }

            if (isLoading) {
                item { CircularProgressIndicator() }
            } else if (games.isEmpty()) {
                item {
                    UnavailableStateCard(
                        title = "No Category-Tagged Games Detected",
                        reason = "Android identifies games using ApplicationInfo.CATEGORY_GAME. No installed apps currently declare this category."
                    )
                }
            } else {
                items(games, key = { it.packageName }) { game ->
                    val profile = profiles.firstOrNull { it.packageName == game.packageName }
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(game.appName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    game.packageName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (profile != null) {
                                    Text(
                                        "Profile: DND=${profile.enableDndOnLaunch}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        toolsVm.saveGameProfile(
                                            GameProfileEntity(
                                                packageName = game.packageName,
                                                gameName = game.appName,
                                                enableDndOnLaunch = !(profile?.enableDndOnLaunch ?: false)
                                            )
                                        )
                                    }
                                ) {
                                    Text("Profile")
                                }
                                Button(
                                    onClick = {
                                        toolsVm.startGamingSession(game.packageName, game.appName, useDnd)
                                        toolsVm.launchApp(game.packageName)
                                    }
                                ) {
                                    Icon(painterResource(R.drawable.ic_play), null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Play")
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text("Gaming Session History", style = MaterialTheme.typography.titleMedium)
            }

            if (sessions.isEmpty()) {
                item {
                    UnavailableStateCard(
                        title = "No Gaming Sessions Logged",
                        reason = "Launch a game from Gaming Center to record real session duration, battery delta, and peak temperature."
                    )
                }
            } else {
                items(sessions.take(10)) { s ->
                    GlassCard {
                        KeyValueRow(
                            s.gameName,
                            "${Formatters.formatDuration(s.endTimeMillis - s.startTimeMillis)} • ${s.startBatteryPercent}%→${s.endBatteryPercent}%"
                        )
                        KeyValueRow(
                            "Peak Temp",
                            Formatters.formatTemp(s.peakBatteryTempC, prefs.tempUnit)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StorageManagerScreen(
    toolsVm: ToolsViewModel,
    onBack: () -> Unit
) {
    val overview by toolsVm.storageOverview.collectAsStateWithLifecycle()
    val largeFiles by toolsVm.largeFiles.collectAsStateWithLifecycle()
    val duplicates by toolsVm.duplicates.collectAsStateWithLifecycle()
    val isScanning by toolsVm.isScanningStorage.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var pendingDeleteFile by remember { mutableStateOf<DeviceFileItem?>(null) }

    val mediaLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        toolsVm.loadStorageAndFiles()
    }

    LaunchedEffect(Unit) {
        toolsVm.loadStorageAndFiles()
    }

    pendingDeleteFile?.let { file ->
        AlertDialog(
            onDismissRequest = { pendingDeleteFile = null },
            title = { Text("Delete File?") },
            text = { Text("Permanently delete ${file.displayName} (${Formatters.formatBytes(file.sizeBytes)})?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        toolsVm.deleteFile(file)
                        pendingDeleteFile = null
                    }
                ) {
                    Text("Delete", color = CoralHot)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteFile = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            DevicePlusTopBar(
                title = "Storage Manager",
                onBack = onBack,
                actions = {
                    IconButton(onClick = { toolsVm.loadStorageAndFiles() }) {
                        Icon(painterResource(R.drawable.ic_refresh), "Rescan", Modifier.size(22.dp))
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
            overview?.let { ov ->
                val usedPct = Formatters.percent(ov.usedBytes, ov.totalBytes)
                item {
                    GlassCard {
                        Text("Internal Storage", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { usedPct / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        KeyValueRow("Total", Formatters.formatBytes(ov.totalBytes))
                        KeyValueRow("Used", "${Formatters.formatBytes(ov.usedBytes)} ($usedPct%)")
                        KeyValueRow("Available", Formatters.formatBytes(ov.availableBytes))
                    }
                }

                if (!ov.hasMediaPermissions || !ov.hasUsageStatsPermission) {
                    item {
                        UnavailableStateCard(
                            title = "Additional Permissions Improve Analysis",
                            reason = "Grant Media permissions for category sizes and Usage Access for exact per-app storage totals.",
                            actionLabel = "Grant Media Access",
                            onAction = {
                                mediaLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.READ_MEDIA_IMAGES,
                                        Manifest.permission.READ_MEDIA_VIDEO,
                                        Manifest.permission.READ_MEDIA_AUDIO
                                    )
                                )
                            }
                        )
                    }
                }

                item {
                    GlassCard {
                        Text("Storage Categories", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        ov.categories.forEach { cat ->
                            KeyValueRow(
                                label = if (cat.isExact) cat.name else "${cat.name} (Estimated remainder)",
                                value = Formatters.formatBytes(cat.bytes)
                            )
                        }
                        if (!ov.hasUsageStatsPermission) {
                            TextButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                                    }
                                }
                            ) {
                                Text("Open Usage Access Settings")
                            }
                        }
                    }
                }
            }

            if (isScanning) {
                item { CircularProgressIndicator() }
            }

            item {
                Text("Large & Download Files (${largeFiles.size})", style = MaterialTheme.typography.titleMedium)
            }

            if (largeFiles.isEmpty() && !isScanning) {
                item {
                    UnavailableStateCard(
                        title = "No Large or Download Files Found",
                        reason = "No accessible files >= 10 MB or in Downloads were returned by MediaStore."
                    )
                }
            } else {
                items(largeFiles.take(25), key = { it.uriString }) { file ->
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(file.displayName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${Formatters.formatBytes(file.sizeBytes)} • ${file.relativePath}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { pendingDeleteFile = file }) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_delete),
                                    contentDescription = "Delete",
                                    tint = CoralHot,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text("Duplicate File Groups (${duplicates.size})", style = MaterialTheme.typography.titleMedium)
            }

            if (duplicates.isEmpty() && !isScanning) {
                item {
                    GlassCard {
                        Text(
                            "No SHA-256 duplicate files detected among scanned items.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(duplicates, key = { it.sha256 }) { grp ->
                    GlassCard {
                        Text(
                            "${grp.files.size} identical files (${Formatters.formatBytes(grp.sizeBytes)} each)",
                            style = MaterialTheme.typography.titleMedium
                        )
                        grp.files.forEach { f ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    f.displayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { pendingDeleteFile = f }) {
                                    Icon(painterResource(R.drawable.ic_delete), "Delete", tint = CoralHot, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AppManagerScreen(
    toolsVm: ToolsViewModel,
    onBack: () -> Unit
) {
    val apps by toolsVm.installedApps.collectAsStateWithLifecycle()
    val isLoading by toolsVm.isLoadingApps.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("USER") }
    var selectedApp by remember { mutableStateOf<InstalledAppInfo?>(null) }

    LaunchedEffect(Unit) {
        if (apps.isEmpty()) toolsVm.loadInstalledApps()
    }

    val filtered = remember(apps, query, filterMode) {
        apps.filter { app ->
            val matchesFilter = when (filterMode) {
                "USER" -> !app.isSystemApp
                "SYSTEM" -> app.isSystemApp
                else -> true
            }
            val matchesQuery = query.isBlank() ||
                app.appName.contains(query, ignoreCase = true) ||
                app.packageName.contains(query, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    selectedApp?.let { app ->
        AlertDialog(
            onDismissRequest = { selectedApp = null },
            title = { Text(app.appName) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    KeyValueRow("Package", app.packageName)
                    KeyValueRow("Version", "${app.versionName} (${app.versionCode})")
                    KeyValueRow("Type", if (app.isSystemApp) "System" else "User")
                    KeyValueRow("Target SDK", "${app.targetSdk}")
                    KeyValueRow(
                        "App Storage",
                        app.appStorageBytes?.let { Formatters.formatBytes(it) } ?: "Requires Usage Access"
                    )
                    KeyValueRow("Permissions", "${app.requestedPermissions.size} requested")
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { toolsVm.launchApp(app.packageName) }) { Text("Open") }
                    TextButton(onClick = { toolsVm.openAppSettings(app.packageName) }) { Text("Settings") }
                    if (!app.isSystemApp) {
                        TextButton(onClick = { toolsVm.uninstallApp(app.packageName) }) {
                            Text("Uninstall", color = CoralHot)
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedApp = null }) { Text("Close") }
            }
        )
    }

    Scaffold(
        topBar = {
            DevicePlusTopBar(
                title = "App Manager",
                onBack = onBack,
                actions = {
                    IconButton(onClick = { toolsVm.loadInstalledApps() }) {
                        Icon(painterResource(R.drawable.ic_refresh), "Refresh", Modifier.size(22.dp))
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search apps or package name") },
                leadingIcon = { Icon(painterResource(R.drawable.ic_search), null, Modifier.size(18.dp)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("USER" to "User", "SYSTEM" to "System", "ALL" to "All").forEach { (key, label) ->
                    FilterChip(
                        selected = filterMode == key,
                        onClick = { filterMode = key },
                        label = { Text(label) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))

            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(filtered, key = { it.packageName }) { app ->
                        GlassCard(onClick = { selectedApp = app }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(app.appName, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${app.packageName} • v${app.versionName}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(
                                    text = if (app.isSystemApp) "System" else "User",
                                    color = if (app.isSystemApp) AmberWarn else EmeraldOk
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
