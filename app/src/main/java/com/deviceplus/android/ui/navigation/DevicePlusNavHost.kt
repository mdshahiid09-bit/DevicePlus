package com.deviceplus.android.ui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.deviceplus.android.ui.screens.AdvancedControlScreen
import com.deviceplus.android.ui.screens.AppManagerScreen
import com.deviceplus.android.ui.screens.BatteryCenterScreen
import com.deviceplus.android.ui.screens.CpuRamMonitorScreen
import com.deviceplus.android.ui.screens.DeviceInfoScreen
import com.deviceplus.android.ui.screens.DiagnosticExportScreen
import com.deviceplus.android.ui.screens.GamingCenterScreen
import com.deviceplus.android.ui.screens.HistoryReportsScreen
import com.deviceplus.android.ui.screens.HomeDashboardScreen
import com.deviceplus.android.ui.screens.NetworkManagerScreen
import com.deviceplus.android.ui.screens.OnboardingScreen
import com.deviceplus.android.ui.screens.SecurityPrivacyScreen
import com.deviceplus.android.ui.screens.SensorCenterScreen
import com.deviceplus.android.ui.screens.SettingsScreen
import com.deviceplus.android.ui.screens.ShizukuCenterScreen
import com.deviceplus.android.ui.screens.SmartAutomationScreen
import com.deviceplus.android.ui.screens.SmartCoolingScreen
import com.deviceplus.android.ui.screens.SplashScreen
import com.deviceplus.android.ui.screens.StorageManagerScreen
import com.deviceplus.android.ui.screens.ThermalCenterScreen
import com.deviceplus.android.ui.viewmodel.CoreMonitorViewModel
import com.deviceplus.android.ui.viewmodel.ToolsViewModel

@Composable
fun DevicePlusNavHost(
    coreVm: CoreMonitorViewModel = viewModel(),
    toolsVm: ToolsViewModel = viewModel()
) {
    val navController = rememberNavController()
    val prefs by coreVm.preferences.collectAsStateWithLifecycle()

    NavHost(
        navController = navController,
        startDestination = Routes.SPLASH,
        enterTransition = { fadeIn() },
        exitTransition = { fadeOut() }
    ) {
        composable(Routes.SPLASH) {
            SplashScreen(
                onboardingCompleted = prefs.onboardingCompleted,
                onFinished = { target ->
                    navController.navigate(target) {
                        popUpTo(Routes.SPLASH) { inclusive = true }
                    }
                }
            )
        }
        composable(Routes.ONBOARDING) {
            OnboardingScreen(
                onComplete = {
                    coreVm.completeOnboarding()
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.ONBOARDING) { inclusive = true }
                    }
                }
            )
        }
        composable(Routes.HOME) {
            HomeDashboardScreen(
                coreVm = coreVm,
                onNavigate = { route -> navController.navigate(route) }
            )
        }
        composable(Routes.THERMAL_CENTER) {
            ThermalCenterScreen(
                coreVm = coreVm,
                onBack = { navController.popBackStack() },
                onOpenSmartCooling = { navController.navigate(Routes.SMART_COOLING) }
            )
        }
        composable(Routes.SMART_COOLING) {
            SmartCoolingScreen(
                coreVm = coreVm,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.BATTERY_CENTER) {
            BatteryCenterScreen(
                coreVm = coreVm,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.CPU_RAM) {
            CpuRamMonitorScreen(
                coreVm = coreVm,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.GAMING_CENTER) {
            GamingCenterScreen(
                coreVm = coreVm,
                toolsVm = toolsVm,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.STORAGE_MANAGER) {
            StorageManagerScreen(
                toolsVm = toolsVm,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.APP_MANAGER) {
            AppManagerScreen(
                toolsVm = toolsVm,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.NETWORK_MANAGER) {
            NetworkManagerScreen(
                toolsVm = toolsVm,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.DEVICE_INFO) {
            DeviceInfoScreen(
                coreVm = coreVm,
                toolsVm = toolsVm,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.SENSOR_CENTER) {
            SensorCenterScreen(
                toolsVm = toolsVm,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.SECURITY_PRIVACY) {
            SecurityPrivacyScreen(
                coreVm = coreVm,
                toolsVm = toolsVm,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.SHIZUKU_CENTER) {
            ShizukuCenterScreen(
                coreVm = coreVm,
                toolsVm = toolsVm,
                onBack = { navController.popBackStack() },
                onOpenAdvancedControl = { navController.navigate(Routes.ADVANCED_CONTROL) }
            )
        }
        composable(Routes.ADVANCED_CONTROL) {
            AdvancedControlScreen(
                coreVm = coreVm,
                toolsVm = toolsVm,
                onBack = { navController.popBackStack() },
                onOpenShizukuCenter = { navController.navigate(Routes.SHIZUKU_CENTER) }
            )
        }
        composable(Routes.SMART_AUTOMATION) {
            SmartAutomationScreen(
                coreVm = coreVm,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.HISTORY_REPORTS) {
            HistoryReportsScreen(
                coreVm = coreVm,
                toolsVm = toolsVm,
                onBack = { navController.popBackStack() },
                onOpenExport = { navController.navigate(Routes.DIAGNOSTIC_EXPORT) }
            )
        }
        composable(Routes.DIAGNOSTIC_EXPORT) {
            DiagnosticExportScreen(
                coreVm = coreVm,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                coreVm = coreVm,
                onBack = { navController.popBackStack() },
                onNavigate = { route -> navController.navigate(route) }
            )
        }
    }
}
