package com.example.seigenlock.ui.screens.lockgate

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.seigenlock.R
import com.example.seigenlock.ui.components.PinDotsRow
import com.example.seigenlock.ui.components.PinEntryLayout
import com.example.seigenlock.ui.components.SEIGEN_PIN_LENGTH
import com.example.seigenlock.ui.components.SeigenIcons
import com.example.seigenlock.ui.components.SeigenPrimaryButton
import com.example.seigenlock.ui.components.SeigenTopBar
import com.example.seigenlock.ui.theme.JetBrainsMonoFontFamily
import com.example.seigenlock.ui.theme.SeigenMotion
import com.example.seigenlock.ui.theme.SeigenTheme
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun LockGateContent(
    uiState: LockGateUiState,
    onDigitPress: (Int) -> Unit,
    onBackspacePress: () -> Unit,
    onForgotKeyClick: () -> Unit,
    onVerifyFingerprint: () -> Unit,
    onBackFromForgotKey: () -> Unit,
    onUnlockComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SeigenTheme.colors
    val reducedMotion = SeigenTheme.reducedMotion
    val appBadge = uiState.targetAppLabel.uppercase()

    Surface(
        modifier = modifier.fillMaxSize(),
        color = colors.surface
    ) {
        AnimatedContent(
            targetState = uiState.phase,
            transitionSpec = {
                val isPinLockoutSwap =
                    (initialState == LockGatePhase.PIN_INPUT && targetState == LockGatePhase.LOCKOUT_PAUSE) ||
                        (initialState == LockGatePhase.LOCKOUT_PAUSE && targetState == LockGatePhase.PIN_INPUT)
                val isToUnlockSuccess = targetState == LockGatePhase.UNLOCK_SUCCESS
                val isToForgot =
                    (initialState == LockGatePhase.PIN_INPUT || initialState == LockGatePhase.LOCKOUT_PAUSE) &&
                        targetState == LockGatePhase.FORGOT_KEY
                val isBackFromForgot =
                    initialState == LockGatePhase.FORGOT_KEY &&
                        (targetState == LockGatePhase.PIN_INPUT || targetState == LockGatePhase.LOCKOUT_PAUSE)

                when {
                    isPinLockoutSwap || initialState == targetState ->
                        EnterTransition.None togetherWith ExitTransition.None
                    isToUnlockSuccess ->
                        SeigenMotion.vaultBloomEnter(reducedMotion) togetherWith SeigenMotion.vaultBloomExit(reducedMotion)
                    isToForgot ->
                        SeigenMotion.modalSheetEnter(reducedMotion) togetherWith SeigenMotion.modalBackdropExit(reducedMotion)
                    isBackFromForgot ->
                        (SeigenMotion.modalBackdropEnter(reducedMotion) togetherWith SeigenMotion.modalSheetExit(reducedMotion)).apply {
                            targetContentZIndex = 0f
                        }
                    else ->
                        SeigenMotion.slideForwardEnter(reducedMotion) togetherWith SeigenMotion.slideForwardExit(reducedMotion)
                }
            },
            label = "lock_gate_phase"
        ) { phase ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.surface)
            ) {
                when (phase) {
                LockGatePhase.PIN_INPUT -> {
                    val subtitle = if (uiState.isError && uiState.failedAttempts > 0) {
                        if (uiState.failedAttempts == 1) {
                            stringResource(R.string.gate_wrong_single)
                        } else {
                            stringResource(R.string.gate_wrong_multiple, uiState.failedAttempts)
                        }
                    } else {
                        stringResource(R.string.gate_unlock_app, uiState.targetAppLabel)
                    }
                    PinEntryLayout(
                        title = stringResource(R.string.gate_enter_key),
                        subtitle = subtitle,
                        enteredCount = uiState.enteredPin.length,
                        onDigitPress = onDigitPress,
                        onBackspacePress = onBackspacePress,
                        isError = uiState.isError,
                        errorBadgeText = if (uiState.isError) stringResource(R.string.gate_incorrect_key_badge) else null,
                        hollowErrorDots = uiState.isError,
                        shakeTrigger = uiState.shakeTrigger,
                        digitsOrder = uiState.digitsOrder,
                        isKeypadDisabled = uiState.isValidating,
                        bottomActionText = stringResource(R.string.gate_forgot_key),
                        onBottomActionClick = onForgotKeyClick,
                        topBarRight = {
                            Text(
                                text = appBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFontFamily,
                                color = if (uiState.isError) colors.onSurface else colors.onSurfaceVariant
                            )
                        }
                    )
                }

                LockGatePhase.LOCKOUT_PAUSE -> {
                    PinEntryLayout(
                        title = stringResource(R.string.gate_incorrect_key_badge),
                        subtitle = stringResource(
                            R.string.gate_lockout_countdown,
                            uiState.failedAttempts,
                            uiState.lockoutRemainingSeconds
                        ),
                        enteredCount = SEIGEN_PIN_LENGTH,
                        onDigitPress = {},
                        onBackspacePress = {},
                        isError = true,
                        errorBadgeText = stringResource(R.string.gate_incorrect_key_badge),
                        hollowErrorDots = true,
                        shakeTrigger = uiState.shakeTrigger,
                        digitsOrder = uiState.digitsOrder,
                        isKeypadDisabled = true,
                        bottomActionText = stringResource(R.string.gate_forgot_key),
                        onBottomActionClick = onForgotKeyClick,
                        topBarRight = {
                            Text(
                                text = appBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFontFamily,
                                color = colors.onSurface
                            )
                        }
                    )
                }

                LockGatePhase.UNLOCK_SUCCESS -> {
                    UnlockSuccessScreen(
                        appLabel = uiState.targetAppLabel,
                        onComplete = onUnlockComplete
                    )
                }

                LockGatePhase.FORGOT_KEY -> {
                    ForgotKeyScreen(
                        fingerprintLinked = uiState.creatorFingerprintLinked,
                        fingerprintInvalidated = uiState.fingerprintInvalidated,
                        errorMessage = uiState.forgotKeyMessage,
                        onVerifyClick = onVerifyFingerprint,
                        onBackClick = onBackFromForgotKey
                    )
                }

                LockGatePhase.RESET_PIN_CREATE -> {
                    PinEntryLayout(
                        title = stringResource(R.string.reset_key_title),
                        subtitle = stringResource(R.string.reset_key_subtitle),
                        enteredCount = uiState.enteredPin.length,
                        onDigitPress = onDigitPress,
                        onBackspacePress = onBackspacePress,
                        digitsOrder = uiState.digitsOrder,
                        isKeypadDisabled = uiState.isValidating,
                        topBarRight = {
                            Text(
                                text = appBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFontFamily,
                                color = colors.onSurfaceVariant
                            )
                        }
                    )
                }

                LockGatePhase.RESET_PIN_CONFIRM -> {
                    PinEntryLayout(
                        title = stringResource(R.string.reset_key_confirm_title),
                        subtitle = if (uiState.isError) {
                            stringResource(R.string.confirm_key_mismatch)
                        } else {
                            stringResource(R.string.reset_key_confirm_subtitle)
                        },
                        enteredCount = uiState.enteredPin.length,
                        onDigitPress = onDigitPress,
                        onBackspacePress = onBackspacePress,
                        isError = uiState.isError,
                        errorBadgeText = if (uiState.isError) stringResource(R.string.confirm_key_mismatch).uppercase() else null,
                        hollowErrorDots = uiState.isError,
                        shakeTrigger = uiState.shakeTrigger,
                        digitsOrder = uiState.digitsOrder,
                        isKeypadDisabled = uiState.isValidating,
                        topBarRight = {
                            Text(
                                text = appBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFontFamily,
                                color = colors.onSurfaceVariant
                            )
                        }
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun UnlockSuccessScreen(
    appLabel: String,
    onComplete: () -> Unit
) {
    val colors = SeigenTheme.colors
    val reducedMotion = SeigenTheme.reducedMotion
    var revealed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        revealed = true
        delay((if (reducedMotion) 260L else 550L).milliseconds)
        onComplete()
    }

    val innerScale by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.72f,
        animationSpec = if (reducedMotion) tween(140) else SeigenMotion.StandardSpring,
        label = "unlock_inner_scale"
    )
    val midScale by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.56f,
        animationSpec = if (reducedMotion) tween(160) else SeigenMotion.StandardSpring,
        label = "unlock_mid_scale"
    )
    val outerScale by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.42f,
        animationSpec = if (reducedMotion) tween(180) else SeigenMotion.StandardSpring,
        label = "unlock_outer_scale"
    )

    Column(modifier = Modifier.fillMaxSize()) {
        SeigenTopBar(
            rightContent = {
                Text(
                    text = appLabel.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = colors.onSurface
                )
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier.size(172.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(172.dp)
                        .scale(outerScale)
                        .clip(CircleShape)
                        .background(colors.accentJade.copy(alpha = 0.08f))
                        .border(1.dp, colors.accentJade.copy(alpha = 0.24f), CircleShape)
                )
                Box(
                    modifier = Modifier
                        .size(132.dp)
                        .scale(midScale)
                        .clip(CircleShape)
                        .background(colors.accentJade.copy(alpha = 0.16f))
                        .border(1.dp, colors.accentJade.copy(alpha = 0.42f), CircleShape)
                )
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .scale(innerScale)
                        .clip(CircleShape)
                        .background(colors.accentJade),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = SeigenIcons.Checkmark,
                        contentDescription = stringResource(R.string.cd_unlocked_check),
                        tint = colors.onAccentJade,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            PinDotsRow(
                filledCount = SEIGEN_PIN_LENGTH,
                isSuccess = true
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = stringResource(R.string.gate_unlocked_title),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.onSurface
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = stringResource(R.string.gate_opening_app, appLabel),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ForgotKeyScreen(
    fingerprintLinked: Boolean,
    fingerprintInvalidated: Boolean,
    errorMessage: String?,
    onVerifyClick: () -> Unit,
    onBackClick: () -> Unit
) {
    val colors = SeigenTheme.colors
    val statusText = when {
        fingerprintInvalidated -> stringResource(R.string.biometric_invalidated_note)
        errorMessage != null -> errorMessage
        !fingerprintLinked -> stringResource(R.string.biometric_not_linked_note)
        else -> stringResource(R.string.forgot_key_subtitle)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SeigenTopBar(
            rightContent = {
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

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                modifier = Modifier.size(112.dp),
                shape = CircleShape,
                color = colors.accentBlueContainer,
                border = BorderStroke(1.5.dp, colors.accentBlue)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    FingerprintEmblem()
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = stringResource(R.string.forgot_key_title),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.onSurface,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = statusText,
                style = MaterialTheme.typography.bodyMedium,
                color = if (fingerprintInvalidated || errorMessage != null) colors.onErrorRedContainer else colors.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }

        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SeigenPrimaryButton(
                text = stringResource(R.string.forgot_key_cta),
                onClick = onVerifyClick,
                enabled = fingerprintLinked && !fingerprintInvalidated
            )
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onBackClick)
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.forgot_key_back_link),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun FingerprintEmblem() {
    val colors = SeigenTheme.colors
    val cd = stringResource(R.string.cd_fingerprint)
    Canvas(
        modifier = Modifier
            .size(58.dp)
            .semantics { contentDescription = cd }
    ) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)

        drawArc(
            color = colors.accentBlue,
            startAngle = 195f,
            sweepAngle = 165f,
            useCenter = false,
            topLeft = Offset(w * 0.08f, h * 0.06f),
            size = Size(w * 0.84f, h * 0.88f),
            style = stroke
        )
        drawArc(
            color = colors.onAccentBlueContainer,
            startAngle = 175f,
            sweepAngle = 195f,
            useCenter = false,
            topLeft = Offset(w * 0.22f, h * 0.18f),
            size = Size(w * 0.56f, h * 0.68f),
            style = stroke
        )
        drawArc(
            color = colors.accentBlue,
            startAngle = 190f,
            sweepAngle = 170f,
            useCenter = false,
            topLeft = Offset(w * 0.36f, h * 0.30f),
            size = Size(w * 0.28f, h * 0.48f),
            style = stroke
        )
        drawLine(
            color = colors.onAccentBlueContainer,
            start = Offset(w * 0.50f, h * 0.44f),
            end = Offset(w * 0.50f, h * 0.78f),
            strokeWidth = 2.6.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}
