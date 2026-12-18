package com.continueo.autologin.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

@Composable
fun ContineoAutoLoginTheme(
    themeSettings: ThemeSettings = ThemeSettings(),
    content: @Composable () -> Unit
) {
    val isSystemDark = isSystemInDarkTheme()
    val isDark = when (themeSettings.themeMode) {
        AppThemeMode.SYSTEM -> isSystemDark
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
    }

    val context = LocalContext.current
    val colorScheme = when {
        themeSettings.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val dynamic = if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            if (isDark && themeSettings.amoledDark) {
                dynamic.copy(
                    background = Color.Black,
                    surface = Color.Black,
                    surfaceVariant = Color(0xFF11141D),
                    surfaceContainerLowest = Color.Black,
                    surfaceContainerLow = Color(0xFF0D1017),
                    surfaceContainer = Color(0xFF11141D),
                    surfaceContainerHigh = Color(0xFF161A26),
                    surfaceContainerHighest = Color(0xFF1D2333)
                )
            } else {
                dynamic
            }
        }
        else -> getAppColorScheme(themeSettings.colorAccent, isDark, themeSettings.amoledDark)
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            val statusColor = Color.Transparent.toArgb()
            if (window.statusBarColor != statusColor) {
                window.statusBarColor = statusColor
            }
            val controller = WindowCompat.getInsetsController(window, view)
            // Every screen uses the deep dark Aquamorphic Aurora header behind the status bar
            if (controller.isAppearanceLightStatusBars) {
                controller.isAppearanceLightStatusBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
