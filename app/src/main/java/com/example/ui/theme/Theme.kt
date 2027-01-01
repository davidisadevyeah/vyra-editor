package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val VyraDarkColorScheme = darkColorScheme(
    primary = VyraCyan,
    onPrimary = Color(0xFF001F26),
    primaryContainer = Color(0xFF003B46),
    onPrimaryContainer = Color(0xFF9DF0FF),
    secondary = VyraViolet,
    onSecondary = Color(0xFFF6F2FF),
    secondaryContainer = Color(0xFF2E1E5C),
    onSecondaryContainer = Color(0xFFDCD1FF),
    tertiary = VyraAmber,
    onTertiary = Color(0xFF261700),
    tertiaryContainer = Color(0xFF472C00),
    onTertiaryContainer = Color(0xFFFFDEA8),
    background = VyraObsidian,
    onBackground = VyraTextPrimary,
    surface = VyraPanel,
    onSurface = VyraTextPrimary,
    surfaceVariant = VyraPanelElevated,
    onSurfaceVariant = VyraTextSecondary,
    surfaceContainerLowest = VyraCanvasVoid,
    surfaceContainerLow = VyraObsidian,
    surfaceContainer = VyraPanel,
    surfaceContainerHigh = VyraPanelElevated,
    surfaceContainerHighest = VyraPanelHighest,
    outline = VyraBorder,
    outlineVariant = VyraBorderSubtle,
    error = VyraCrimson,
    onError = Color(0xFFFFEBEE),
    errorContainer = Color(0xFF4C1111),
    onErrorContainer = Color(0xFFFFB4AB)
)

val VyraShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun VyraStudioTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = VyraDarkColorScheme,
        typography = Typography,
        shapes = VyraShapes,
        content = content
    )
}
