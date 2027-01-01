package com.example.seigenlock.ui.screens.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.seigenlock.R
import com.example.seigenlock.data.AppSettings
import com.example.seigenlock.data.AppearanceMode
import com.example.seigenlock.data.ReLockTiming
import com.example.seigenlock.security.BiometricAvailability
import com.example.seigenlock.ui.components.PinEntryLayout
import com.example.seigenlock.ui.components.SeigenGroupedRow
import com.example.seigenlock.ui.components.SeigenStatusPill
import com.example.seigenlock.ui.components.SeigenToggleSwitch
import com.example.seigenlock.ui.components.SeigenTopBar
import com.example.seigenlock.ui.components.groupedRowShape
import com.example.seigenlock.ui.theme.JetBrainsMonoFontFamily
import com.example.seigenlock.ui.theme.SeigenMotion
import com.example.seigenlock.ui.theme.SeigenTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    biometricAvailability: BiometricAvailability,
    biometricMessage: String?,
    onBackToApps: () -> Unit,
    onChangeKeyClick: () -> Unit,
    onLinkFingerprint: () -> Unit,
    onUnlinkFingerprint: () -> Unit,
    onSelectReLockTiming: (ReLockTiming) -> Unit,
    onToggleScrambleKeypad: (Boolean) -> Unit,
    onToggleHideInRecents: (Boolean) -> Unit,
    onSelectAppearanceMode: (AppearanceMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SeigenTheme.colors
    val bioReady = biometricAvailability == BiometricAvailability.READY
    var showReLockSheet by remember { mutableStateOf(false) }
    var showAppearanceSheet by remember { mutableStateOf(false) }
    var showUnlinkDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
    ) {
        SeigenTopBar(
            rightContent = {
                Text(
                    text = stringResource(R.string.nav_back_apps),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = colors.onSurface,
                    modifier = Modifier
                        .clickable(role = Role.Button, onClick = onBackToApps)
                        .padding(vertical = 8.dp)
                )
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.onSurface,
                modifier = Modifier.padding(bottom = 20.dp)
            )

            // Section 1: KEY & RECOVERY
            Text(
                text = stringResource(R.string.settings_section_key_recovery),
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFontFamily,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SettingsRowCard(
                    title = stringResource(R.string.settings_change_key),
                    subtitle = stringResource(R.string.settings_change_key_sub),
                    shape = groupedRowShape(0, 2),
                    onClick = onChangeKeyClick,
                    trailing = {
                        Text(
                            text = stringResource(R.string.settings_arrow),
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = colors.onSurfaceVariant
                        )
                    }
                )
                SettingsRowCard(
                    title = stringResource(R.string.creator_fingerprint_title),
                    subtitle = biometricMessage ?: stringResource(R.string.creator_fingerprint_settings_subtitle),
                    subtitleError = biometricMessage != null,
                    shape = groupedRowShape(1, 2),
                    onClick = {
                        when {
                            settings.creatorFingerprintLinked -> showUnlinkDialog = true
                            bioReady -> onLinkFingerprint()
                        }
                    },
                    trailing = {
                        when {
                            settings.creatorFingerprintLinked -> SeigenStatusPill(
                                text = stringResource(R.string.pill_linked),
                                foregroundColor = colors.onAccentJadeContainer,
                                backgroundColor = colors.accentJadeContainer
                            )
                            bioReady -> SeigenStatusPill(
                                text = stringResource(R.string.pill_link),
                                foregroundColor = colors.onPrimary,
                                backgroundColor = colors.primary,
                                onClick = onLinkFingerprint
                            )
                            else -> SeigenStatusPill(
                                text = stringResource(R.string.pill_unavailable),
                                foregroundColor = colors.muted,
                                backgroundColor = colors.surfaceContainerHigh
                            )
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Section 2: LOCK BEHAVIOR
            Text(
                text = stringResource(R.string.settings_section_lock_behavior),
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFontFamily,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SettingsRowCard(
                    title = stringResource(R.string.settings_relock_timing),
                    subtitle = stringResource(settings.reLockTiming.subtitleRes()),
                    shape = groupedRowShape(0, 4),
                    onClick = { showReLockSheet = true },
                    trailing = {
                        SeigenStatusPill(
                            text = stringResource(settings.reLockTiming.pillRes()),
                            foregroundColor = colors.onSurface,
                            backgroundColor = colors.surfaceContainerHigh
                        )
                    }
                )
                SettingsRowCard(
                    title = stringResource(R.string.settings_scramble_keypad),
                    subtitle = stringResource(R.string.settings_scramble_keypad_sub),
                    shape = groupedRowShape(1, 4),
                    onClick = { onToggleScrambleKeypad(!settings.scrambleKeypad) },
                    trailing = {
                        SeigenToggleSwitch(
                            checked = settings.scrambleKeypad,
                            onCheckedChange = onToggleScrambleKeypad
                        )
                    }
                )
                SettingsRowCard(
                    title = stringResource(R.string.settings_hide_recents),
                    subtitle = stringResource(R.string.settings_hide_recents_sub),
                    shape = groupedRowShape(2, 4),
                    onClick = { onToggleHideInRecents(!settings.hideInRecents) },
                    trailing = {
                        SeigenToggleSwitch(
                            checked = settings.hideInRecents,
                            onCheckedChange = onToggleHideInRecents
                        )
                    }
                )
                SettingsRowCard(
                    title = stringResource(R.string.settings_appearance),
                    subtitle = stringResource(R.string.settings_appearance_sub),
                    shape = groupedRowShape(3, 4),
                    onClick = { showAppearanceSheet = true },
                    trailing = {
                        SeigenStatusPill(
                            text = stringResource(settings.appearanceMode.pillRes()),
                            foregroundColor = colors.onPrimary,
                            backgroundColor = colors.primary
                        )
                    }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showReLockSheet) {
        ModalBottomSheet(
            onDismissRequest = { showReLockSheet = false },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = colors.surfaceContainerHigh
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_relock_timing),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val entries = ReLockTiming.entries
                    entries.forEachIndexed { index, option ->
                        SheetOptionRow(
                            label = stringResource(option.labelRes()),
                            subtitle = stringResource(option.subtitleRes()),
                            selected = option == settings.reLockTiming,
                            shape = groupedRowShape(index, entries.size),
                            onClick = {
                                onSelectReLockTiming(option)
                                showReLockSheet = false
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    if (showAppearanceSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAppearanceSheet = false },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = colors.surfaceContainerHigh
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_appearance),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val modes = AppearanceMode.entries
                    modes.forEachIndexed { index, mode ->
                        SheetOptionRow(
                            label = stringResource(mode.labelRes()),
                            subtitle = stringResource(mode.subtitleRes()),
                            selected = mode == settings.appearanceMode,
                            shape = groupedRowShape(index, modes.size),
                            onClick = {
                                onSelectAppearanceMode(mode)
                                showAppearanceSheet = false
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    if (showUnlinkDialog) {
        AlertDialog(
            onDismissRequest = { showUnlinkDialog = false },
            containerColor = colors.surfaceContainerHigh,
            title = { Text(stringResource(R.string.fingerprint_unlink_title), color = colors.onSurface) },
            text = { Text(stringResource(R.string.fingerprint_unlink_message), color = colors.onSurfaceVariant) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUnlinkFingerprint()
                        showUnlinkDialog = false
                    }
                ) {
                    Text(stringResource(R.string.fingerprint_unlink_confirm), color = colors.errorRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showUnlinkDialog = false }) {
                    Text(stringResource(R.string.fingerprint_cancel), color = colors.onSurfaceVariant)
                }
            }
        )
    }
}

@Composable
fun ChangeKeyScreen(
    uiState: ChangeKeyUiState,
    onDigitPress: (Int) -> Unit,
    onBackspacePress: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SeigenTheme.colors
    val reducedMotion = SeigenTheme.reducedMotion

    AnimatedContent(
        targetState = uiState.step,
        transitionSpec = {
            if (initialState == targetState) {
                EnterTransition.None togetherWith ExitTransition.None
            } else {
                SeigenMotion.slideForwardEnter(reducedMotion) togetherWith SeigenMotion.slideForwardExit(reducedMotion)
            }
        },
        label = "change_key_step",
        modifier = modifier
    ) { step ->
        val (titleRes, subRes) = when (step) {
            ChangeKeyStep.VERIFY_CURRENT -> R.string.change_key_verify_title to if (uiState.isError) {
                R.string.change_key_wrong_current
            } else {
                R.string.change_key_verify_subtitle
            }
            ChangeKeyStep.CREATE_NEW -> R.string.change_key_new_title to R.string.change_key_new_subtitle
            ChangeKeyStep.CONFIRM_NEW, ChangeKeyStep.DONE -> R.string.change_key_confirm_title to if (uiState.mismatchError) {
                R.string.confirm_key_mismatch
            } else {
                R.string.change_key_confirm_subtitle
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.surface)
        ) {
            PinEntryLayout(
                title = stringResource(titleRes),
                subtitle = stringResource(subRes),
                enteredCount = uiState.enteredPin.length,
                onDigitPress = onDigitPress,
                onBackspacePress = onBackspacePress,
                isError = uiState.isError,
                errorBadgeText = if (uiState.isError) stringResource(subRes).uppercase() else null,
                hollowErrorDots = uiState.isError,
                shakeTrigger = uiState.shakeTrigger,
                isKeypadDisabled = uiState.isBusy,
                topBarLeft = {
                    Text(
                        text = stringResource(R.string.nav_back),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier
                            .clickable(role = Role.Button, onClick = onBackClick)
                            .padding(vertical = 8.dp)
                    )
                }
            )
        }
    }
}

@Composable
private fun SettingsRowCard(
    title: String,
    subtitle: String,
    shape: Shape,
    onClick: () -> Unit,
    subtitleError: Boolean = false,
    trailing: @Composable () -> Unit
) {
    val colors = SeigenTheme.colors
    SeigenGroupedRow(
        shape = shape,
        backgroundColor = colors.surfaceContainer,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(76.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (subtitleError) colors.onErrorRedContainer else colors.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            trailing()
        }
    }
}

@Composable
private fun SheetOptionRow(
    label: String,
    subtitle: String,
    selected: Boolean,
    shape: Shape,
    onClick: () -> Unit
) {
    val colors = SeigenTheme.colors
    Surface(
        onClick = onClick,
        shape = shape,
        color = if (selected) colors.surfaceContainerHighest else colors.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
            if (selected) {
                SeigenStatusPill(
                    text = stringResource(R.string.pill_on),
                    foregroundColor = colors.onAccentJadeContainer,
                    backgroundColor = colors.accentJadeContainer
                )
            }
        }
    }
}

private fun ReLockTiming.labelRes(): Int = when (this) {
    ReLockTiming.SCREEN_OFF -> R.string.relock_screen_off_label
    ReLockTiming.IMMEDIATELY -> R.string.relock_immediately_label
    ReLockTiming.AFTER_1_MIN -> R.string.relock_1min_label
    ReLockTiming.AFTER_5_MIN -> R.string.relock_5min_label
}

private fun ReLockTiming.subtitleRes(): Int = when (this) {
    ReLockTiming.SCREEN_OFF -> R.string.relock_screen_off_sub
    ReLockTiming.IMMEDIATELY -> R.string.relock_immediately_sub
    ReLockTiming.AFTER_1_MIN -> R.string.relock_1min_sub
    ReLockTiming.AFTER_5_MIN -> R.string.relock_5min_sub
}

private fun ReLockTiming.pillRes(): Int = when (this) {
    ReLockTiming.SCREEN_OFF -> R.string.relock_screen_off_pill
    ReLockTiming.IMMEDIATELY -> R.string.relock_immediately_pill
    ReLockTiming.AFTER_1_MIN -> R.string.relock_1min_pill
    ReLockTiming.AFTER_5_MIN -> R.string.relock_5min_pill
}

private fun AppearanceMode.labelRes(): Int = when (this) {
    AppearanceMode.DARK -> R.string.appearance_dark
    AppearanceMode.LIGHT -> R.string.appearance_light
    AppearanceMode.SYSTEM -> R.string.appearance_system
}

private fun AppearanceMode.subtitleRes(): Int = when (this) {
    AppearanceMode.DARK -> R.string.appearance_dark_sub
    AppearanceMode.LIGHT -> R.string.appearance_light_sub
    AppearanceMode.SYSTEM -> R.string.appearance_system_sub
}

private fun AppearanceMode.pillRes(): Int = when (this) {
    AppearanceMode.DARK -> R.string.appearance_dark_pill
    AppearanceMode.LIGHT -> R.string.appearance_light_pill
    AppearanceMode.SYSTEM -> R.string.appearance_system_pill
}
