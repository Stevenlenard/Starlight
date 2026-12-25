package com.example.starlightblue.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

val LightColorScheme = lightColorScheme(
    primary = Color(0xFF2864C7),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF102B5C), // Deep Sapphire Blue matching Dashboard
    onPrimaryContainer = Color(0xFFFFFFFF), // Crisp White Text on Deep Sapphire
    secondary = Color(0xFF49B9FF),
    onSecondary = Color(0xFF14213D),
    background = Color(0xFFF7F9FF),
    onBackground = Color(0xFF14213D),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF14213D),
    surfaceVariant = Color(0xFFE3EAF5),
    onSurfaceVariant = Color(0xFF14213D)
)

val SapphireColorScheme = darkColorScheme(
    primary = Color(0xFF0072FF),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF102B5C), // Deep Sapphire Blue matching Dashboard
    onPrimaryContainer = Color(0xFFFFFFFF), // Crisp White Text
    secondary = Color(0xFFFFD700),
    onSecondary = Color(0xFF0B192C),
    secondaryContainer = Color(0xFF1E293B),
    onSecondaryContainer = Color(0xFFF8FAFC),
    background = Color(0xFF0B192C),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF1E293B),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF334155),
    onSurfaceVariant = Color(0xFFF8FAFC),
    outline = Color(0xFF0072FF)
)

val VanGoghColorScheme = darkColorScheme(
    primary = Color(0xFFFFD65A),            // Star Gold
    onPrimary = Color(0xFF07152F),          // Midnight Navy on Gold
    primaryContainer = Color(0xFF102B5C),   // Deep Sapphire Container matching Dashboard
    onPrimaryContainer = Color(0xFFFFFFFF), // Crisp White Text
    secondary = Color(0xFFFFD65A),
    onSecondary = Color(0xFF07152F),
    secondaryContainer = Color(0xFF102B5C), // Deep Sapphire Container
    onSecondaryContainer = Color(0xFFFFFFFF),
    background = Color(0xFFFFD65A),         // Golden Yellow Background
    onBackground = Color(0xFF07152F),       // Midnight Navy Text on Golden Background (100% Contrast)
    surface = Color(0xFF102B5C),            // Deep Sapphire Cards
    onSurface = Color(0xFFFFFFFF),          // Pure White Text on Dark Blue Cards (100% Contrast)
    surfaceVariant = Color(0xFF193F80),     // Royal Blue Variant
    onSurfaceVariant = Color(0xFFFFFFFF),   // Crisp White Text
    outline = Color(0xFFFFD65A),            // Star Gold Outline Border
    outlineVariant = Color(0xFF193F80)
)

@Composable
fun StarlightBlueTheme(
    themeMode: String = "vangogh", // "light", "sapphire", "vangogh"
    content: @Composable () -> Unit
) {
    val colorScheme = when (themeMode) {
        "light" -> LightColorScheme
        "sapphire" -> SapphireColorScheme
        else -> VanGoghColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            val statusBarColor = when (themeMode) {
                "light" -> Color(0xFFF7F9FF).toArgb()
                "sapphire" -> Color(0xFF0B192C).toArgb()
                else -> Color(0xFF07152F).toArgb()
            }
            window.statusBarColor = statusBarColor
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = (themeMode == "light")
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
