package com.example.seigenlock.ui.screens.onboarding

import androidx.compose.foundation.background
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
import com.example.seigenlock.ui.components.SeigenGroupedRow
import com.example.seigenlock.ui.components.SeigenPrimaryButton
import com.example.seigenlock.ui.components.SeigenStatusPill
import com.example.seigenlock.ui.components.SeigenTopBar
import com.example.seigenlock.ui.components.groupedRowShape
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
    ) {
        SeigenTopBar(
            rightContent = {
                Text(
                    text = stringResource(R.string.step_3_of_3),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = colors.onSurfaceVariant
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
                color = colors.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.recovery_access_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Single M3 Expressive 3-row grouped block
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                // Row 1: Creator Fingerprint
                SeigenGroupedRow(
                    shape = groupedRowShape(0, 3),
                    backgroundColor = colors.surfaceContainer,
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
                                color = colors.onSurface
                            )
                            when {
                                uiState.isFingerprintLinked -> SeigenStatusPill(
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
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (!bioReady) {
                                stringResource(R.string.biometric_unavailable_note)
                            } else {
                                uiState.fingerprintMessage
                                    ?: stringResource(R.string.creator_fingerprint_onboarding_subtitle)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (uiState.fingerprintMessage != null) colors.onErrorRedContainer else colors.onSurfaceVariant
                        )
                    }
                }

                // Row 2: Usage Access
                AccessPermissionRow(
                    title = stringResource(R.string.usage_access_title),
                    subtitle = stringResource(R.string.usage_access_subtitle),
                    granted = uiState.hasUsageAccess,
                    shape = groupedRowShape(1, 3),
                    onAllowClick = onRequestUsageAccess
                )

                // Row 3: Display Over Apps
                AccessPermissionRow(
                    title = stringResource(R.string.display_over_apps_title),
                    subtitle = stringResource(R.string.display_over_apps_subtitle),
                    granted = uiState.hasOverlayPermission,
                    shape = groupedRowShape(2, 3),
                    onAllowClick = onRequestOverlayPermission
                )
            }
        }

        SeigenPrimaryButton(
            text = stringResource(R.string.continue_cta),
            onClick = onContinue,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp)
        )
    }
}

@Composable
private fun AccessPermissionRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    shape: androidx.compose.ui.graphics.Shape,
    onAllowClick: () -> Unit
) {
    val colors = SeigenTheme.colors
    SeigenGroupedRow(
        shape = shape,
        backgroundColor = if (granted) colors.surfaceContainer else colors.surfaceContainerHigh,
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
                    color = colors.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            if (granted) {
                SeigenStatusPill(
                    text = stringResource(R.string.pill_on),
                    foregroundColor = colors.onAccentJadeContainer,
                    backgroundColor = colors.accentJadeContainer
                )
            } else {
                SeigenStatusPill(
                    text = stringResource(R.string.pill_allow),
                    foregroundColor = colors.onPrimary,
                    backgroundColor = colors.primary,
                    onClick = onAllowClick
                )
            }
        }
    }
}
