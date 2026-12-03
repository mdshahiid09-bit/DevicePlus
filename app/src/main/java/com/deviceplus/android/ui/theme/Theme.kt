package com.deviceplus.android.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.deviceplus.android.domain.model.AccentPreset
import com.deviceplus.android.domain.model.AppThemeMode

@Composable
fun DevicePlusTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    accentPreset: AccentPreset = AccentPreset.ELECTRIC_BLUE,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val primary = Color(accentPreset.primaryHex)
    val secondary = Color(accentPreset.secondaryHex)

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = primary,
            onPrimary = Color.White,
            secondary = secondary,
            onSecondary = Color(0xFF031525),
            background = DeepNavyBg,
            onBackground = TextPrimaryDark,
            surface = NavySurface,
            onSurface = TextPrimaryDark,
            surfaceVariant = NavySurfaceVariant,
            onSurfaceVariant = TextSecondaryDark,
            outline = NavyBorder,
            error = CoralHot,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = Color.White,
            secondary = secondary,
            onSecondary = Color(0xFF031525),
            background = LightBg,
            onBackground = TextPrimaryLight,
            surface = LightSurface,
            onSurface = TextPrimaryLight,
            surfaceVariant = LightSurfaceVariant,
            onSurfaceVariant = TextSecondaryLight,
            outline = LightBorder,
            error = CoralHot,
            onError = Color.White
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = DevicePlusTypography,
        content = content
    )
}
