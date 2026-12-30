package com.example.seigenlock.ui.theme

import android.provider.Settings
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.example.seigenlock.data.AppearanceMode

object SeigenMotion {
    val PressOutEasing = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)
    val SheetDrawerEasing = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)
    val PinDotSpring = spring<Float>(dampingRatio = 0.46f, stiffness = 380f)
    const val KEYPAD_PRESS_MS = 110
    const val SHEET_MS = 280

    fun slideForwardEnter(reducedMotion: Boolean): EnterTransition =
        if (reducedMotion) EnterTransition.None
        else slideInHorizontally(tween(SHEET_MS, easing = SheetDrawerEasing)) { fullWidth -> fullWidth }

    fun slideForwardExit(reducedMotion: Boolean): ExitTransition =
        if (reducedMotion) ExitTransition.None
        else slideOutHorizontally(tween(SHEET_MS, easing = SheetDrawerEasing)) { fullWidth -> -fullWidth / 3 }

    fun slideBackEnter(reducedMotion: Boolean): EnterTransition =
        if (reducedMotion) EnterTransition.None
        else slideInHorizontally(tween(SHEET_MS, easing = SheetDrawerEasing)) { fullWidth -> -fullWidth / 3 }

    fun slideBackExit(reducedMotion: Boolean): ExitTransition =
        if (reducedMotion) ExitTransition.None
        else slideOutHorizontally(tween(SHEET_MS, easing = SheetDrawerEasing)) { fullWidth -> fullWidth }
}

val LocalReducedMotion = staticCompositionLocalOf { false }

@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        } catch (_: Exception) {
            false
        }
    }
}

private val ObsidianMaterialScheme = darkColorScheme(
    primary = ObsidianDarkColors.brandPrimary,
    onPrimary = ObsidianDarkColors.textOnBrand,
    primaryContainer = ObsidianDarkColors.statusArmedSurface,
    onPrimaryContainer = ObsidianDarkColors.brandLuminous,
    secondary = ObsidianDarkColors.accentCyan,
    onSecondary = ObsidianDarkColors.bgCanvas,
    tertiary = ObsidianDarkColors.accentViolet,
    background = ObsidianDarkColors.bgCanvas,
    onBackground = ObsidianDarkColors.textPrimary,
    surface = ObsidianDarkColors.bgSurface,
    onSurface = ObsidianDarkColors.textPrimary,
    surfaceVariant = ObsidianDarkColors.bgElevated,
    onSurfaceVariant = ObsidianDarkColors.textSecondary,
    error = ObsidianDarkColors.statusBreachSolid,
    onError = ObsidianDarkColors.textOnBrand,
    errorContainer = ObsidianDarkColors.statusBreachSurface,
    onErrorContainer = ObsidianDarkColors.statusBreach,
    outline = ObsidianDarkColors.borderStrong,
    outlineVariant = ObsidianDarkColors.borderHairline
)

private val FrostMaterialScheme = lightColorScheme(
    primary = DaylightFrostColors.brandPrimary,
    onPrimary = DaylightFrostColors.textOnBrand,
    primaryContainer = DaylightFrostColors.statusArmedSurface,
    onPrimaryContainer = DaylightFrostColors.brandPrimary,
    secondary = DaylightFrostColors.accentCyan,
    onSecondary = DaylightFrostColors.textOnBrand,
    tertiary = DaylightFrostColors.accentViolet,
    background = DaylightFrostColors.bgCanvas,
    onBackground = DaylightFrostColors.textPrimary,
    surface = DaylightFrostColors.bgSurface,
    onSurface = DaylightFrostColors.textPrimary,
    surfaceVariant = DaylightFrostColors.bgElevated,
    onSurfaceVariant = DaylightFrostColors.textSecondary,
    error = DaylightFrostColors.statusBreachSolid,
    onError = DaylightFrostColors.textOnBrand,
    errorContainer = DaylightFrostColors.statusBreachSurface,
    onErrorContainer = DaylightFrostColors.statusBreach,
    outline = DaylightFrostColors.borderStrong,
    outlineVariant = DaylightFrostColors.borderHairline
)

object SeigenTheme {
    val colors: SeigenColorTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalSeigenColors.current

    val reducedMotion: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalReducedMotion.current
}

@Composable
fun SeigenLockTheme(
    appearanceMode: AppearanceMode = AppearanceMode.DARK,
    content: @Composable () -> Unit
) {
    val isDark = when (appearanceMode) {
        AppearanceMode.DARK -> true
        AppearanceMode.LIGHT -> false
        AppearanceMode.SYSTEM -> isSystemInDarkTheme()
    }
    val tokens = if (isDark) ObsidianDarkColors else DaylightFrostColors
    val materialScheme = if (isDark) ObsidianMaterialScheme else FrostMaterialScheme
    val reducedMotion = rememberReducedMotion()

    CompositionLocalProvider(
        LocalSeigenColors provides tokens,
        LocalReducedMotion provides reducedMotion
    ) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = SeigenTypography,
            content = content
        )
    }
}
