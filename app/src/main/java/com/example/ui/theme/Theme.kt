package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val ColorHexGoldContainer = androidx.compose.ui.graphics.Color(0xFF422806)

private val ShadowDarkColorScheme = darkColorScheme(
    primary = MonarchViolet,
    onPrimary = InkOnViolet,
    primaryContainer = MonarchVioletDeep,
    onPrimaryContainer = MonarchVioletGlow,
    secondary = RiftCyan,
    onSecondary = InkOnCyan,
    secondaryContainer = RiftCyanDeep,
    onSecondaryContainer = RiftCyanGlow,
    tertiary = SovereignGold,
    onTertiary = InkOnGold,
    tertiaryContainer = ColorHexGoldContainer,
    onTertiaryContainer = SovereignGoldSoft,
    background = VoidObsidian,
    onBackground = InkPrimary,
    surface = AbyssSlate,
    onSurface = InkPrimary,
    surfaceVariant = ShadowSurface,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = VoidObsidian,
    surfaceContainerLow = AbyssSlate,
    surfaceContainer = ShadowSurface,
    surfaceContainerHigh = ElevatedObsidian,
    surfaceContainerHighest = BorderArcane,
    outline = BorderArcane,
    outlineVariant = BorderGlow,
    error = MythicCrimson,
    onError = InkPrimary
)

val ShadowShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun ShadowAscensionTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = false
            insetsController.isAppearanceLightNavigationBars = false
        }
    }

    MaterialTheme(
        colorScheme = ShadowDarkColorScheme,
        typography = ShadowTypography,
        shapes = ShadowShapes,
        content = content
    )
}
