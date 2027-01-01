package com.example.seigenlock.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class SeigenColorTokens(
    val isDark: Boolean,
    val surface: Color,
    val surfaceContainerLowest: Color,
    val surfaceContainerLow: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val surfaceContainerHighest: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val muted: Color,
    val primary: Color,
    val onPrimary: Color,
    val outline: Color,
    val outlineVariant: Color,
    val scrim: Color,
    val logoBody: Color,
    val logoShackle: Color,
    // Mineral Triad — Cobalt Blue (S-Shackle, PIN input dots, + FAB, multi-select, Forgot Key)
    val accentBlue: Color,
    val onAccentBlue: Color,
    val accentBlueContainer: Color,
    val onAccentBlueContainer: Color,
    // Mineral Triad — Mineral Jade (Keyhole, LOCKED switch/label, LINKED/ON pills, Unlock Success)
    val accentJade: Color,
    val onAccentJade: Color,
    val accentJadeContainer: Color,
    val onAccentJadeContainer: Color,
    // Mineral Triad — Mineral Red (INCORRECT KEY badge, hollow failed dots, Remove CTA)
    val errorRed: Color,
    val onErrorRed: Color,
    val errorRedContainer: Color,
    val onErrorRedContainer: Color
)

val MonolithDarkColors = SeigenColorTokens(
    isDark = true,
    surface = Color(0xFF0A0A0A),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF121212),
    surfaceContainer = Color(0xFF1A1A1A),
    surfaceContainerHigh = Color(0xFF242424),
    surfaceContainerHighest = Color(0xFF2E2E2E),
    onSurface = Color(0xFFFFFFFF),
    onSurfaceVariant = Color(0xFFA3A3A3),
    muted = Color(0xFF737373),
    primary = Color(0xFFFFFFFF),
    onPrimary = Color(0xFF000000),
    outline = Color(0x2EFFFFFF),
    outlineVariant = Color(0x14FFFFFF),
    scrim = Color(0x99000000),
    logoBody = Color(0xFFFFFFFF),
    logoShackle = Color(0xFF4B8BF5),
    accentBlue = Color(0xFF4B8BF5),
    onAccentBlue = Color(0xFF000000),
    accentBlueContainer = Color(0xFF111E33),
    onAccentBlueContainer = Color(0xFFA6C8FF),
    accentJade = Color(0xFF38B88E),
    onAccentJade = Color(0xFF000000),
    accentJadeContainer = Color(0xFF112B22),
    onAccentJadeContainer = Color(0xFF9CE6CC),
    errorRed = Color(0xFFE05252),
    onErrorRed = Color(0xFF000000),
    errorRedContainer = Color(0xFF2C1214),
    onErrorRedContainer = Color(0xFFF4A3A3)
)

val MonolithLightColors = SeigenColorTokens(
    isDark = false,
    surface = Color(0xFFFFFFFF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAFAFA),
    surfaceContainer = Color(0xFFF4F4F4),
    surfaceContainerHigh = Color(0xFFEBEBEB),
    surfaceContainerHighest = Color(0xFFE0E0E0),
    onSurface = Color(0xFF000000),
    onSurfaceVariant = Color(0xFF525252),
    muted = Color(0xFF737373),
    primary = Color(0xFF000000),
    onPrimary = Color(0xFFFFFFFF),
    outline = Color(0x2E000000),
    outlineVariant = Color(0x14000000),
    scrim = Color(0x66000000),
    logoBody = Color(0xFF000000),
    logoShackle = Color(0xFF1E5BB8),
    accentBlue = Color(0xFF1E5BB8),
    onAccentBlue = Color(0xFFFFFFFF),
    accentBlueContainer = Color(0xFFE8F0FC),
    onAccentBlueContainer = Color(0xFF1E5BB8),
    accentJade = Color(0xFF0F664C),
    onAccentJade = Color(0xFFFFFFFF),
    accentJadeContainer = Color(0xFFE6F5EF),
    onAccentJadeContainer = Color(0xFF0F664C),
    errorRed = Color(0xFFB83232),
    onErrorRed = Color(0xFFFFFFFF),
    errorRedContainer = Color(0xFFFBEAEA),
    onErrorRedContainer = Color(0xFFB83232)
)

val LocalSeigenColors = staticCompositionLocalOf { MonolithDarkColors }
