package com.deviceplus.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.deviceplus.android.ui.navigation.DevicePlusNavHost
import com.deviceplus.android.ui.theme.DevicePlusTheme
import com.deviceplus.android.ui.viewmodel.CoreMonitorViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val coreVm: CoreMonitorViewModel = viewModel()
            val prefs by coreVm.preferences.collectAsStateWithLifecycle()
            DevicePlusTheme(
                themeMode = prefs.themeMode,
                accentPreset = prefs.accentPreset
            ) {
                DevicePlusNavHost(coreVm = coreVm)
            }
        }
    }
}
