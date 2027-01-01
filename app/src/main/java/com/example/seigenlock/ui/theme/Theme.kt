package com.example.seigenlock.ui.theme

import android.provider.Settings
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.ui.unit.Dp
import com.example.seigenlock.data.AppearanceMode

object SeigenMotion {
    val PressOutEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val SheetDrawerEasing = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)
    val ExpressiveSpring = spring<Float>(dampingRatio = 0.474f, stiffness = 360f)
    val ExpressiveDpSpring = spring<Dp>(dampingRatio = 0.474f, stiffness = 360f)
    val StandardSpring = spring<Float>(dampingRatio = 0.777f, stiffness = 280f)
    const val KEYPAD_PRESS_MS = 110
    const val SHEET_MS = 280

    fun slideForwardEnter(reducedMotion: Boolean): EnterTransition =
        if (reducedMotion) EnterTransition.None
        else slideInHorizontally(tween(SHEET_MS, easing = SheetDrawerEasing)) { fullWidth -> fullWidth }

    fun slideForwardExit(reducedMotion: Boolean): ExitTransition =
        if (reducedMotion) ExitTransition.None
        else slideOutHorizontally(tween(SHEET_MS, easing = SheetDrawerEasing)) { fullWidth -> -fullWidth }

    fun slideBackEnter(reducedMotion: Boolean): EnterTransition =
        if (reducedMotion) EnterTransition.None
        else slideInHorizontally(tween(SHEET_MS, easing = SheetDrawerEasing)) { fullWidth -> -fullWidth }

    fun slideBackExit(reducedMotion: Boolean): ExitTransition =
        if (reducedMotion) ExitTransition.None
        else slideOutHorizontally(tween(SHEET_MS, easing = SheetDrawerEasing)) { fullWidth -> fullWidth }

    // In-Place Vault Bloom (PIN verified -> Unlocked)
    fun vaultBloomEnter(reducedMotion: Boolean): EnterTransition =
        if (reducedMotion) EnterTransition.None
        else scaleIn(initialScale = 0.86f, animationSpec = tween(220, easing = PressOutEasing)) +
            fadeIn(animationSpec = tween(180))

    fun vaultBloomExit(reducedMotion: Boolean): ExitTransition =
        if (reducedMotion) ExitTransition.None
        else scaleOut(targetScale = 0.94f, animationSpec = tween(160, easing = PressOutEasing)) +
            fadeOut(animationSpec = tween(140))

    // Vault Step-Through Reveal (Self-Lock Gate -> Home / Onboarding Complete -> Home)
    fun vaultUnlockRevealEnter(reducedMotion: Boolean): EnterTransition =
        if (reducedMotion) EnterTransition.None
        else scaleIn(initialScale = 0.95f, animationSpec = tween(240, easing = SheetDrawerEasing)) +
            fadeIn(animationSpec = tween(180))

    fun vaultUnlockRevealExit(reducedMotion: Boolean): ExitTransition =
        if (reducedMotion) ExitTransition.None
        else scaleOut(targetScale = 1.06f, animationSpec = tween(200, easing = PressOutEasing)) +
            fadeOut(animationSpec = tween(160))

    fun vaultSealEnter(reducedMotion: Boolean): EnterTransition =
        if (reducedMotion) EnterTransition.None
        else scaleIn(initialScale = 1.04f, animationSpec = tween(180, easing = PressOutEasing)) +
            fadeIn(animationSpec = tween(140))

    // Modal Sheet Vertical Slide (+ FAB Add Apps / Forgot Key)
    fun modalSheetEnter(reducedMotion: Boolean): EnterTransition =
        if (reducedMotion) EnterTransition.None
        else slideInVertically(tween(SHEET_MS, easing = SheetDrawerEasing)) { fullHeight -> fullHeight }

    fun modalSheetExit(reducedMotion: Boolean): ExitTransition =
        if (reducedMotion) ExitTransition.None
        else slideOutVertically(tween(240, easing = PressOutEasing)) { fullHeight -> fullHeight }

    fun modalBackdropExit(reducedMotion: Boolean): ExitTransition =
        if (reducedMotion) ExitTransition.None
        else scaleOut(targetScale = 0.96f, animationSpec = tween(SHEET_MS, easing = SheetDrawerEasing))

    fun modalBackdropEnter(reducedMotion: Boolean): EnterTransition =
        if (reducedMotion) EnterTransition.None
        else scaleIn(initialScale = 0.96f, animationSpec = tween(240, easing = SheetDrawerEasing))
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

private val MonolithDarkMaterialScheme = darkColorScheme(
    primary = MonolithDarkColors.primary,
    onPrimary = MonolithDarkColors.onPrimary,
    primaryContainer = MonolithDarkColors.surfaceContainerHigh,
    onPrimaryContainer = MonolithDarkColors.onSurface,
    secondary = MonolithDarkColors.accentBlue,
    onSecondary = MonolithDarkColors.onAccentBlue,
    secondaryContainer = MonolithDarkColors.accentBlueContainer,
    onSecondaryContainer = MonolithDarkColors.onAccentBlueContainer,
    tertiary = MonolithDarkColors.accentJade,
    onTertiary = MonolithDarkColors.onAccentJade,
    tertiaryContainer = MonolithDarkColors.accentJadeContainer,
    onTertiaryContainer = MonolithDarkColors.onAccentJadeContainer,
    background = MonolithDarkColors.surface,
    onBackground = MonolithDarkColors.onSurface,
    surface = MonolithDarkColors.surface,
    onSurface = MonolithDarkColors.onSurface,
    surfaceVariant = MonolithDarkColors.surfaceContainer,
    onSurfaceVariant = MonolithDarkColors.onSurfaceVariant,
    surfaceContainerLowest = MonolithDarkColors.surfaceContainerLowest,
    surfaceContainerLow = MonolithDarkColors.surfaceContainerLow,
    surfaceContainer = MonolithDarkColors.surfaceContainer,
    surfaceContainerHigh = MonolithDarkColors.surfaceContainerHigh,
    surfaceContainerHighest = MonolithDarkColors.surfaceContainerHighest,
    error = MonolithDarkColors.errorRed,
    onError = MonolithDarkColors.onErrorRed,
    errorContainer = MonolithDarkColors.errorRedContainer,
    onErrorContainer = MonolithDarkColors.onErrorRedContainer,
    outline = MonolithDarkColors.outline,
    outlineVariant = MonolithDarkColors.outlineVariant,
    scrim = MonolithDarkColors.scrim
)

private val MonolithLightMaterialScheme = lightColorScheme(
    primary = MonolithLightColors.primary,
    onPrimary = MonolithLightColors.onPrimary,
    primaryContainer = MonolithLightColors.surfaceContainerHigh,
    onPrimaryContainer = MonolithLightColors.onSurface,
    secondary = MonolithLightColors.accentBlue,
    onSecondary = MonolithLightColors.onAccentBlue,
    secondaryContainer = MonolithLightColors.accentBlueContainer,
    onSecondaryContainer = MonolithLightColors.onAccentBlueContainer,
    tertiary = MonolithLightColors.accentJade,
    onTertiary = MonolithLightColors.onAccentJade,
    tertiaryContainer = MonolithLightColors.accentJadeContainer,
    onTertiaryContainer = MonolithLightColors.onAccentJadeContainer,
    background = MonolithLightColors.surface,
    onBackground = MonolithLightColors.onSurface,
    surface = MonolithLightColors.surface,
    onSurface = MonolithLightColors.onSurface,
    surfaceVariant = MonolithLightColors.surfaceContainer,
    onSurfaceVariant = MonolithLightColors.onSurfaceVariant,
    surfaceContainerLowest = MonolithLightColors.surfaceContainerLowest,
    surfaceContainerLow = MonolithLightColors.surfaceContainerLow,
    surfaceContainer = MonolithLightColors.surfaceContainer,
    surfaceContainerHigh = MonolithLightColors.surfaceContainerHigh,
    surfaceContainerHighest = MonolithLightColors.surfaceContainerHighest,
    error = MonolithLightColors.errorRed,
    onError = MonolithLightColors.onErrorRed,
    errorContainer = MonolithLightColors.errorRedContainer,
    onErrorContainer = MonolithLightColors.onErrorRedContainer,
    outline = MonolithLightColors.outline,
    outlineVariant = MonolithLightColors.outlineVariant,
    scrim = MonolithLightColors.scrim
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
    val tokens = if (isDark) MonolithDarkColors else MonolithLightColors
    val materialScheme = if (isDark) MonolithDarkMaterialScheme else MonolithLightMaterialScheme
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
