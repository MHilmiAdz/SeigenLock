package com.example.seigenlock.ui.screens.apps

import android.graphics.drawable.Drawable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.seigenlock.R
import com.example.seigenlock.data.InstalledApp
import com.example.seigenlock.ui.components.SeigenCard
import com.example.seigenlock.ui.components.SeigenIcons
import com.example.seigenlock.ui.components.SeigenLogoMark
import com.example.seigenlock.ui.components.SeigenPrimaryButton
import com.example.seigenlock.ui.components.SeigenStatusPill
import com.example.seigenlock.ui.components.SeigenTopBar
import com.example.seigenlock.ui.theme.JetBrainsMonoFontFamily
import com.example.seigenlock.ui.theme.SeigenTheme

@Composable
fun LockedAppsHomeScreen(
    uiState: AppListUiState,
    loadIcon: (String) -> Drawable?,
    onDisableAppLock: (String) -> Unit,
    onModifyLockedApps: () -> Unit,
    onOpenSettings: () -> Unit,
    onFixPermissions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SeigenTheme.colors
    var pendingDisableApp by remember { mutableStateOf<InstalledApp?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        SeigenTopBar(
            rightContent = {
                Text(
                    text = stringResource(R.string.locked_count_badge, uiState.savedLockedCount),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = colors.statusUnlocked
                )
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 24.dp)
        ) {
            // Brand Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SeigenLogoMark(width = 28.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.textPrimary
                    )
                }

                Surface(
                    onClick = onOpenSettings,
                    modifier = Modifier.size(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = colors.bgSurface,
                    border = BorderStroke(1.dp, colors.borderHairline)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = SeigenIcons.SettingsGear,
                            contentDescription = stringResource(R.string.cd_settings),
                            tint = colors.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (uiState.missingPermissions) {
                Spacer(modifier = Modifier.height(12.dp))
                SeigenCard(
                    backgroundColor = colors.statusWarningSurface,
                    borderColor = colors.statusWarning.copy(alpha = 0.45f),
                    onClick = onFixPermissions
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.permissions_banner_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary
                            )
                            Text(
                                text = stringResource(R.string.permissions_banner_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        SeigenStatusPill(
                            text = stringResource(R.string.permissions_banner_action),
                            foregroundColor = colors.statusWarning,
                            backgroundColor = colors.bgSurface,
                            borderColor = colors.statusWarning.copy(alpha = 0.45f),
                            onClick = onFixPermissions
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            when {
                uiState.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = colors.brandPrimary)
                    }
                }
                uiState.lockedItems.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.empty_locked_apps),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.empty_locked_apps_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(uiState.lockedItems, key = { it.app.packageName }) { item ->
                            AppLockRowCard(
                                item = item,
                                iconDrawable = remember(item.app.packageName) { loadIcon(item.app.packageName) },
                                onToggle = { pendingDisableApp = item.app }
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(thickness = 1.dp, color = colors.borderHairline)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.bgCanvas)
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            SeigenPrimaryButton(
                text = stringResource(R.string.modify_locked_apps_cta),
                onClick = onModifyLockedApps
            )
        }
    }

    pendingDisableApp?.let { app ->
        DisableAppLockDialog(
            appLabel = app.label,
            onConfirm = {
                onDisableAppLock(app.packageName)
                pendingDisableApp = null
            },
            onDismiss = { pendingDisableApp = null }
        )
    }
}
