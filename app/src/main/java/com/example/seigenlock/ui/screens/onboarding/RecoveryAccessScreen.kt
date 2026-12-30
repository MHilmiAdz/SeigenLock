package com.example.seigenlock.ui.screens.onboarding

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.seigenlock.R
import com.example.seigenlock.security.BiometricAvailability
import com.example.seigenlock.ui.components.SeigenCard
import com.example.seigenlock.ui.components.SeigenPrimaryButton
import com.example.seigenlock.ui.components.SeigenStatusPill
import com.example.seigenlock.ui.components.SeigenTopBar
import com.example.seigenlock.ui.theme.JetBrainsMonoFontFamily
import com.example.seigenlock.ui.theme.SeigenTheme

@Composable
fun RecoveryAccessScreen(
    uiState: OnboardingUiState,
    onLinkFingerprint: () -> Unit,
    onRequestUsageAccess: () -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SeigenTheme.colors
    val bioReady = uiState.biometricAvailability == BiometricAvailability.READY

    Column(modifier = modifier.fillMaxSize()) {
        SeigenTopBar(
            rightContent = {
                Text(
                    text = stringResource(R.string.step_3_of_3),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = colors.textSecondary
                )
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 12.dp)
        ) {
            Text(
                text = stringResource(R.string.recovery_access_title),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.recovery_access_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Creator Fingerprint Card
            SeigenCard(
                cornerRadiusDp = 20,
                backgroundColor = colors.bgSurface,
                borderColor = when {
                    uiState.isFingerprintLinked -> colors.statusUnlockedSolid
                    bioReady -> colors.brandPrimary
                    else -> colors.borderHairline
                },
                onClick = if (bioReady && !uiState.isFingerprintLinked) onLinkFingerprint else null
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.creator_fingerprint_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary
                        )
                        when {
                            uiState.isFingerprintLinked -> SeigenStatusPill(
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
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (!bioReady) {
                            stringResource(R.string.biometric_unavailable_note)
                        } else {
                            uiState.fingerprintMessage
                                ?: stringResource(R.string.creator_fingerprint_onboarding_subtitle)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (uiState.fingerprintMessage != null) colors.statusBreach else colors.textSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Usage Access Card
            AccessPermissionCard(
                title = stringResource(R.string.usage_access_title),
                subtitle = stringResource(R.string.usage_access_subtitle),
                granted = uiState.hasUsageAccess,
                onAllowClick = onRequestUsageAccess
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Display Over Apps Card
            AccessPermissionCard(
                title = stringResource(R.string.display_over_apps_title),
                subtitle = stringResource(R.string.display_over_apps_subtitle),
                granted = uiState.hasOverlayPermission,
                onAllowClick = onRequestOverlayPermission
            )
        }

        SeigenPrimaryButton(
            text = stringResource(R.string.continue_cta),
            onClick = onContinue,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp)
        )
    }
}

@Composable
private fun AccessPermissionCard(
    title: String,
    subtitle: String,
    granted: Boolean,
    onAllowClick: () -> Unit
) {
    val colors = SeigenTheme.colors
    SeigenCard(
        backgroundColor = if (granted) colors.bgSurface else colors.bgElevated,
        borderColor = if (granted) colors.borderHairline else colors.brandPrimary,
        onClick = if (!granted) onAllowClick else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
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
                    color = colors.textSecondary
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            if (granted) {
                SeigenStatusPill(
                    text = stringResource(R.string.pill_on),
                    foregroundColor = colors.statusUnlocked,
                    backgroundColor = colors.statusUnlockedSurface
                )
            } else {
                SeigenStatusPill(
                    text = stringResource(R.string.pill_allow),
                    foregroundColor = colors.textOnBrand,
                    backgroundColor = colors.brandCta,
                    onClick = onAllowClick
                )
            }
        }
    }
}
