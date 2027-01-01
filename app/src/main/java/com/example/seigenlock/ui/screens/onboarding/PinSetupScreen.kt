package com.example.seigenlock.ui.screens.onboarding

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.seigenlock.R
import com.example.seigenlock.ui.components.PinEntryLayout
import com.example.seigenlock.ui.theme.JetBrainsMonoFontFamily
import com.example.seigenlock.ui.theme.SeigenTheme

@Composable
fun CreateKeyScreen(
    uiState: OnboardingUiState,
    onDigitPress: (Int) -> Unit,
    onBackspacePress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SeigenTheme.colors
    PinEntryLayout(
        title = stringResource(R.string.create_key_title),
        subtitle = stringResource(R.string.create_key_subtitle),
        enteredCount = uiState.createPin.length,
        onDigitPress = onDigitPress,
        onBackspacePress = onBackspacePress,
        isKeypadDisabled = uiState.isBusy,
        topBarRight = {
            Text(
                text = stringResource(R.string.step_1_of_3),
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFontFamily,
                color = colors.onSurfaceVariant
            )
        },
        modifier = modifier
    )
}

@Composable
fun ConfirmKeyScreen(
    uiState: OnboardingUiState,
    onDigitPress: (Int) -> Unit,
    onBackspacePress: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SeigenTheme.colors
    PinEntryLayout(
        title = stringResource(R.string.confirm_key_title),
        subtitle = if (uiState.isError) {
            stringResource(R.string.confirm_key_mismatch)
        } else {
            stringResource(R.string.confirm_key_subtitle)
        },
        enteredCount = uiState.confirmPin.length,
        onDigitPress = onDigitPress,
        onBackspacePress = onBackspacePress,
        isError = uiState.isError,
        errorBadgeText = if (uiState.isError) stringResource(R.string.confirm_key_mismatch).uppercase() else null,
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
        },
        topBarRight = {
            Text(
                text = stringResource(R.string.step_2_of_3),
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFontFamily,
                color = colors.onSurfaceVariant
            )
        },
        modifier = modifier
    )
}
