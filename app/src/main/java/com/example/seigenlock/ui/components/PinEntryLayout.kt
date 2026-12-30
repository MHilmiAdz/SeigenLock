package com.example.seigenlock.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.seigenlock.R
import com.example.seigenlock.ui.theme.PinDigitTextStyle
import com.example.seigenlock.ui.theme.SeigenMotion
import com.example.seigenlock.ui.theme.SeigenTheme
import kotlin.math.roundToInt

const val SEIGEN_PIN_LENGTH = 6
val DEFAULT_KEYPAD_DIGITS = listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 0)

@Composable
fun PinEntryLayout(
    title: String,
    subtitle: String,
    enteredCount: Int,
    onDigitPress: (Int) -> Unit,
    onBackspacePress: () -> Unit,
    modifier: Modifier = Modifier,
    topBarLeft: @Composable () -> Unit = {},
    topBarRight: @Composable () -> Unit = {},
    isError: Boolean = false,
    showAllDotsError: Boolean = false,
    shakeTrigger: Int = 0,
    digitsOrder: List<Int> = DEFAULT_KEYPAD_DIGITS,
    isKeypadDisabled: Boolean = false,
    bottomActionText: String? = null,
    onBottomActionClick: (() -> Unit)? = null
) {
    val colors = SeigenTheme.colors
    val reducedMotion = SeigenTheme.reducedMotion
    val view = LocalView.current
    val density = LocalDensity.current
    val shakeOffsetPx = remember { Animatable(0f) }

    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger > 0) {
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            if (!reducedMotion) {
                val stepsDp = listOf(-28f, 28f, -20f, 20f, -12f, 12f, 0f)
                for (stepDp in stepsDp) {
                    val targetPx = with(density) { stepDp.dp.toPx() }
                    shakeOffsetPx.animateTo(
                        targetValue = targetPx,
                        animationSpec = tween(durationMillis = 40)
                    )
                }
            }
        }
    }

    val safeDigits = if (digitsOrder.size == 10) digitsOrder else DEFAULT_KEYPAD_DIGITS

    Column(modifier = modifier.fillMaxSize()) {
        SeigenTopBar(leftContent = topBarLeft, rightContent = topBarRight)

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f)
        ) {
            val isLandscapeCompact = maxWidth > maxHeight && maxHeight < 560.dp
            val isCompactPortrait = !isLandscapeCompact && maxHeight < 660.dp

            if (isLandscapeCompact) {
                val keySize = ((maxHeight - 72.dp) / 4).coerceIn(48.dp, 64.dp)
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        SeigenLogoMark(width = 44.dp)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = if (isError) colors.statusBreach else colors.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isError && !showAllDotsError) colors.statusBreach else colors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        PinDotsRow(
                            filledCount = if (showAllDotsError) SEIGEN_PIN_LENGTH else enteredCount,
                            isError = isError || showAllDotsError,
                            modifier = Modifier.offset { IntOffset(shakeOffsetPx.value.roundToInt(), 0) }
                        )
                        if (bottomActionText != null && onBottomActionClick != null) {
                            Spacer(modifier = Modifier.height(16.dp))
                            ForgotKeyAction(text = bottomActionText, onClick = onBottomActionClick)
                        }
                    }

                    PinKeypadGrid(
                        digits = safeDigits,
                        keySize = keySize,
                        horizontalGap = 16.dp,
                        verticalGap = 10.dp,
                        enabled = !isKeypadDisabled,
                        backspaceEnabled = !isKeypadDisabled && enteredCount > 0,
                        onDigitPress = onDigitPress,
                        onBackspacePress = onBackspacePress,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                val keySize = if (isCompactPortrait) {
                    ((maxHeight - 280.dp) / 4).coerceIn(56.dp, 68.dp)
                } else {
                    72.dp
                }
                val verticalGap = if (isCompactPortrait) 10.dp else 16.dp
                val horizontalGap = if (isCompactPortrait) 20.dp else 24.dp
                val logoWidth = if (isCompactPortrait) 48.dp else 66.dp

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = if (isCompactPortrait) 8.dp else 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(top = if (isCompactPortrait) 8.dp else 24.dp)
                    ) {
                        SeigenLogoMark(width = logoWidth)
                        Spacer(modifier = Modifier.height(if (isCompactPortrait) 12.dp else 20.dp))
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = if (isError) colors.statusBreach else colors.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isError && !showAllDotsError) colors.statusBreach else colors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(if (isCompactPortrait) 20.dp else 28.dp))
                        PinDotsRow(
                            filledCount = if (showAllDotsError) SEIGEN_PIN_LENGTH else enteredCount,
                            isError = isError || showAllDotsError,
                            modifier = Modifier.offset { IntOffset(shakeOffsetPx.value.roundToInt(), 0) }
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(top = 16.dp, bottom = 12.dp)
                    ) {
                        PinKeypadGrid(
                            digits = safeDigits,
                            keySize = keySize,
                            horizontalGap = horizontalGap,
                            verticalGap = verticalGap,
                            enabled = !isKeypadDisabled,
                            backspaceEnabled = !isKeypadDisabled && enteredCount > 0,
                            onDigitPress = onDigitPress,
                            onBackspacePress = onBackspacePress
                        )
                        if (bottomActionText != null && onBottomActionClick != null) {
                            Spacer(modifier = Modifier.height(if (isCompactPortrait) 12.dp else 20.dp))
                            ForgotKeyAction(text = bottomActionText, onClick = onBottomActionClick)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ForgotKeyAction(
    text: String,
    onClick: () -> Unit
) {
    val colors = SeigenTheme.colors
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = colors.accentCyan
        )
    }
}

@Composable
fun PinDotsRow(
    filledCount: Int,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    isSuccess: Boolean = false
) {
    val colors = SeigenTheme.colors
    val reducedMotion = SeigenTheme.reducedMotion
    val cd = stringResource(R.string.cd_pin_progress, filledCount, SEIGEN_PIN_LENGTH)

    Row(
        modifier = modifier.semantics { contentDescription = cd },
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(SEIGEN_PIN_LENGTH) { index ->
            val isFilled = index < filledCount
            val isLatest = index == filledCount - 1
            val scale by animateFloatAsState(
                targetValue = if (isFilled && !reducedMotion) 1.08f else 1f,
                animationSpec = SeigenMotion.PinDotSpring,
                label = "pin_dot_scale_$index"
            )
            val fillColor by animateColorAsState(
                targetValue = when {
                    isError -> colors.statusBreachSolid
                    isSuccess && isLatest -> colors.statusUnlocked
                    isSuccess -> colors.statusUnlockedSolid
                    isFilled && isLatest -> colors.brandLuminous
                    isFilled -> colors.brandPrimary
                    else -> Color.Transparent
                },
                animationSpec = tween(durationMillis = if (reducedMotion) 120 else 140),
                label = "pin_dot_fill_$index"
            )
            val borderColor by animateColorAsState(
                targetValue = when {
                    isError -> colors.statusBreachSolid
                    isSuccess -> colors.statusUnlocked
                    isFilled && isLatest -> colors.brandLuminous
                    isFilled -> colors.brandPrimary
                    else -> colors.borderStrong
                },
                animationSpec = tween(durationMillis = if (reducedMotion) 120 else 140),
                label = "pin_dot_border_$index"
            )

            Box(
                modifier = Modifier
                    .size(16.dp)
                    .scale(scale)
                    .clip(CircleShape)
                    .background(fillColor)
                    .border(width = 1.5.dp, color = borderColor, shape = CircleShape)
            )
        }
    }
}

@Composable
private fun PinKeypadGrid(
    digits: List<Int>,
    keySize: Dp,
    horizontalGap: Dp,
    verticalGap: Dp,
    enabled: Boolean,
    backspaceEnabled: Boolean,
    onDigitPress: (Int) -> Unit,
    onBackspacePress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val colors = SeigenTheme.colors

    Column(
        modifier = modifier.alpha(if (enabled) 1f else 0.38f),
        verticalArrangement = Arrangement.spacedBy(verticalGap),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        for (rowIdx in 0..2) {
            Row(horizontalArrangement = Arrangement.spacedBy(horizontalGap)) {
                for (colIdx in 0..2) {
                    val digit = digits[rowIdx * 3 + colIdx]
                    KeypadCircleButton(
                        digit = digit,
                        size = keySize,
                        enabled = enabled,
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            onDigitPress(digit)
                        }
                    )
                }
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(horizontalGap),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(modifier = Modifier.size(keySize))
            val lastDigit = digits[9]
            KeypadCircleButton(
                digit = lastDigit,
                size = keySize,
                enabled = enabled,
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    onDigitPress(lastDigit)
                }
            )
            Surface(
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    onBackspacePress()
                },
                enabled = backspaceEnabled,
                modifier = Modifier.size(keySize),
                shape = CircleShape,
                color = Color.Transparent,
                border = BorderStroke(1.dp, colors.borderHairline)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = SeigenIcons.Backspace,
                        contentDescription = stringResource(R.string.cd_backspace),
                        tint = colors.textPrimary.copy(alpha = if (backspaceEnabled) 1f else 0.35f),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun KeypadCircleButton(
    digit: Int,
    size: Dp,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val colors = SeigenTheme.colors
    val reducedMotion = SeigenTheme.reducedMotion
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !reducedMotion) 0.96f else 1f,
        animationSpec = tween(durationMillis = SeigenMotion.KEYPAD_PRESS_MS, easing = SeigenMotion.PressOutEasing),
        label = "key_scale_$digit"
    )
    val bgColor = if (isPressed && enabled) colors.bgKeypadPressed else colors.bgKeypad
    val borderColor = if (isPressed && enabled) colors.brandLuminous else colors.borderHairline

    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = Modifier
            .size(size)
            .scale(scale),
        shape = CircleShape,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        contentColor = if (isPressed && enabled && colors.isDark) Color.White else colors.textPrimary
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = digit.toString(),
                style = PinDigitTextStyle
            )
        }
    }
}
