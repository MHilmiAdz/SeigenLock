package com.example.seigenlock.ui.screens.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.seigenlock.R
import com.example.seigenlock.data.AppSettings
import com.example.seigenlock.data.AppearanceMode
import com.example.seigenlock.data.ReLockTiming
import com.example.seigenlock.security.BiometricAvailability
import com.example.seigenlock.ui.components.PinEntryLayout
import com.example.seigenlock.ui.components.SeigenCard
import com.example.seigenlock.ui.components.SeigenStatusPill
import com.example.seigenlock.ui.components.SeigenToggleSwitch
import com.example.seigenlock.ui.components.SeigenTopBar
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

    Column(modifier = modifier.fillMaxSize()) {
        SeigenTopBar(
            rightContent = {
                Text(
                    text = stringResource(R.string.nav_back_apps),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = colors.accentCyan,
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
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary,
                modifier = Modifier.padding(bottom = 6.dp)
            )

            // 1. Change Key
            SettingsRowCard(
                title = stringResource(R.string.settings_change_key),
                subtitle = stringResource(R.string.settings_change_key_sub),
                onClick = onChangeKeyClick,
                trailing = {
                    Text(
                        text = stringResource(R.string.settings_arrow),
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = colors.textSecondary
                    )
                }
            )

            // 2. Creator Fingerprint
            SettingsRowCard(
                title = stringResource(R.string.creator_fingerprint_title),
                subtitle = biometricMessage ?: stringResource(R.string.creator_fingerprint_settings_subtitle),
                subtitleError = biometricMessage != null,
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
                            foregroundColor = colors.statusUnlocked,
                            backgroundColor = colors.statusUnlockedSurface
                        )
                        bioReady -> SeigenStatusPill(
                            text = stringResource(R.string.pill_link),
                            foregroundColor = colors.textOnBrand,
                            backgroundColor = colors.brandCta,
                            onClick = onLinkFingerprint
                        )
                        else -> SeigenStatusPill(
                            text = stringResource(R.string.pill_unavailable),
                            foregroundColor = colors.textMuted,
                            backgroundColor = colors.bgElevated
                        )
                    }
                }
            )

            // 3. Re-Lock Timing
            SettingsRowCard(
                title = stringResource(R.string.settings_relock_timing),
                subtitle = stringResource(settings.reLockTiming.subtitleRes()),
                onClick = { showReLockSheet = true },
                trailing = {
                    SeigenStatusPill(
                        text = stringResource(settings.reLockTiming.pillRes()),
                        foregroundColor = colors.statusArmed,
                        backgroundColor = colors.statusArmedSurface
                    )
                }
            )

            // 4. Scramble Keypad
            SettingsRowCard(
                title = stringResource(R.string.settings_scramble_keypad),
                subtitle = stringResource(R.string.settings_scramble_keypad_sub),
                onClick = { onToggleScrambleKeypad(!settings.scrambleKeypad) },
                trailing = {
                    SeigenToggleSwitch(
                        checked = settings.scrambleKeypad,
                        onCheckedChange = onToggleScrambleKeypad
                    )
                }
            )

            // 5. Hide in Recent Apps
            SettingsRowCard(
                title = stringResource(R.string.settings_hide_recents),
                subtitle = stringResource(R.string.settings_hide_recents_sub),
                onClick = { onToggleHideInRecents(!settings.hideInRecents) },
                trailing = {
                    SeigenToggleSwitch(
                        checked = settings.hideInRecents,
                        onCheckedChange = onToggleHideInRecents
                    )
                }
            )

            // 6. Appearance
            SettingsRowCard(
                title = stringResource(R.string.settings_appearance),
                subtitle = stringResource(R.string.settings_appearance_sub),
                onClick = { showAppearanceSheet = true },
                trailing = {
                    SeigenStatusPill(
                        text = stringResource(settings.appearanceMode.pillRes()),
                        foregroundColor = colors.accentCyan,
                        backgroundColor = colors.accentCyanSurface
                    )
                }
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showReLockSheet) {
        ModalBottomSheet(
            onDismissRequest = { showReLockSheet = false },
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            containerColor = colors.bgElevated
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_relock_timing),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                ReLockTiming.entries.forEach { option ->
                    SheetOptionRow(
                        label = stringResource(option.labelRes()),
                        subtitle = stringResource(option.subtitleRes()),
                        selected = option == settings.reLockTiming,
                        onClick = {
                            onSelectReLockTiming(option)
                            showReLockSheet = false
                        }
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showAppearanceSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAppearanceSheet = false },
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            containerColor = colors.bgElevated
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_appearance),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                AppearanceMode.entries.forEach { mode ->
                    SheetOptionRow(
                        label = stringResource(mode.labelRes()),
                        subtitle = stringResource(mode.subtitleRes()),
                        selected = mode == settings.appearanceMode,
                        onClick = {
                            onSelectAppearanceMode(mode)
                            showAppearanceSheet = false
                        }
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showUnlinkDialog) {
        AlertDialog(
            onDismissRequest = { showUnlinkDialog = false },
            containerColor = colors.bgElevated,
            title = { Text(stringResource(R.string.fingerprint_unlink_title), color = colors.textPrimary) },
            text = { Text(stringResource(R.string.fingerprint_unlink_message), color = colors.textSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUnlinkFingerprint()
                        showUnlinkDialog = false
                    }
                ) {
                    Text(stringResource(R.string.fingerprint_unlink_confirm), color = colors.statusBreach)
                }
            },
            dismissButton = {
                TextButton(onClick = { showUnlinkDialog = false }) {
                    Text(stringResource(R.string.fingerprint_cancel), color = colors.textSecondary)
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

        PinEntryLayout(
            title = stringResource(titleRes),
            subtitle = stringResource(subRes),
            enteredCount = uiState.enteredPin.length,
            onDigitPress = onDigitPress,
            onBackspacePress = onBackspacePress,
            isError = uiState.isError,
            showAllDotsError = uiState.isError,
            shakeTrigger = uiState.shakeTrigger,
            isKeypadDisabled = uiState.isBusy,
            topBarLeft = {
                Text(
                    text = stringResource(R.string.nav_back),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = colors.textSecondary,
                    modifier = Modifier
                        .clickable(role = Role.Button, onClick = onBackClick)
                        .padding(vertical = 8.dp)
                )
            }
        )
    }
}

@Composable
private fun SettingsRowCard(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    subtitleError: Boolean = false,
    trailing: @Composable () -> Unit
) {
    val colors = SeigenTheme.colors
    SeigenCard(onClick = onClick) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (subtitleError) colors.statusBreach else colors.textSecondary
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
    onClick: () -> Unit
) {
    val colors = SeigenTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) colors.statusArmedSurface else colors.bgSurface,
        border = BorderStroke(1.dp, if (selected) colors.brandPrimary else colors.borderHairline),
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
                    color = if (selected) colors.brandLuminous else colors.textPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
            if (selected) {
                SeigenStatusPill(
                    text = stringResource(R.string.pill_on),
                    foregroundColor = colors.statusArmed,
                    backgroundColor = colors.bgSurface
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
