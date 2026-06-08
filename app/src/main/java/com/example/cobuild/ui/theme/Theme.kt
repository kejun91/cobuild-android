package com.example.cobuild.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/** COBUILD brand fallback for devices without dynamic color (pre-Android 12). */
private val COBUILD_BLUE = Color(0xFF1E3A5F)
private val COBUILD_BLUE_LIGHT = Color(0xFF4A6E96)
private val COBUILD_AMBER = Color(0xFFF59E0B)
private val COBUILD_TEAL = Color(0xFF0F766E)

private val LightFallback = lightColorScheme(
    primary = COBUILD_BLUE,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD7E3F4),
    onPrimaryContainer = Color(0xFF0A1F36),
    secondary = COBUILD_TEAL,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFC9EDE8),
    onSecondaryContainer = Color(0xFF033936),
    tertiary = COBUILD_AMBER,
    onTertiary = Color(0xFF2A1900),
    background = Color(0xFFF6F7FA),
    onBackground = Color(0xFF0F1419),
    surface = Color.White,
    onSurface = Color(0xFF0F1419),
    surfaceVariant = Color(0xFFE5E8EE),
    onSurfaceVariant = Color(0xFF445069),
    outline = Color(0xFF8A93A6),
    error = Color(0xFFB3261E),
)

private val DarkFallback = darkColorScheme(
    primary = COBUILD_BLUE_LIGHT,
    onPrimary = Color(0xFF06122A),
    primaryContainer = Color(0xFF26456E),
    onPrimaryContainer = Color(0xFFD7E3F4),
    secondary = Color(0xFF6BC8BE),
    onSecondary = Color(0xFF002D29),
    secondaryContainer = Color(0xFF115751),
    onSecondaryContainer = Color(0xFFC9EDE8),
    tertiary = Color(0xFFFCC97D),
    onTertiary = Color(0xFF40250A),
    background = Color(0xFF0E1116),
    onBackground = Color(0xFFE3E5EA),
    surface = Color(0xFF161A20),
    onSurface = Color(0xFFE3E5EA),
    surfaceVariant = Color(0xFF252A33),
    onSurfaceVariant = Color(0xFFB6BCC8),
    outline = Color(0xFF6E7585),
    error = Color(0xFFEF6F6A),
)

@Composable
fun CobuildTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkFallback
        else -> LightFallback
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
            // Transparent status bar so content draws underneath; inset padding handles spacing.
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = CobuildTypography,
        content = content
    )
}
