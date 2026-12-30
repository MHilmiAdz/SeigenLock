package com.example.seigenlock.ui.screens.apps

import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import com.example.seigenlock.R
import com.example.seigenlock.data.InstalledApp
import com.example.seigenlock.ui.components.SeigenCard
import com.example.seigenlock.ui.components.SeigenIcons
import com.example.seigenlock.ui.components.SeigenPrimaryButton
import com.example.seigenlock.ui.components.SeigenToggleSwitch
import com.example.seigenlock.ui.components.SeigenTopBar
import com.example.seigenlock.ui.theme.JetBrainsMonoFontFamily
import com.example.seigenlock.ui.theme.SeigenTheme

@Composable
fun ModifyLockedAppsScreen(
    uiState: AppListUiState,
    loadIcon: (String) -> Drawable?,
    onSearchChange: (String) -> Unit,
    onFilterChange: (AppFilterMode) -> Unit,
    onToggleDraftApp: (String) -> Unit,
    onBackClick: () -> Unit,
    onDoneClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SeigenTheme.colors
    var pendingDisableApp by remember { mutableStateOf<InstalledApp?>(null) }

    BackHandler(onBack = onBackClick)

    Column(modifier = modifier.fillMaxSize()) {
        SeigenTopBar(
            leftContent = {
                Text(
                    text = stringResource(R.string.nav_back),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = colors.textSecondary,
                    modifier = Modifier
                        .clickable(role = Role.Button, onClick = onBackClick)
                        .padding(vertical = 8.dp)
                )
            },
            rightContent = {
                Text(
                    text = stringResource(R.string.locked_count_badge, uiState.draftLockedCount),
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
            Text(
                text = stringResource(R.string.modify_locked_apps_title),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary,
                modifier = Modifier.padding(top = 4.dp, bottom = 14.dp)
            )

            // Search Bar
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(12.dp),
                color = colors.bgSurface,
                border = BorderStroke(1.dp, colors.borderHairline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = SeigenIcons.Search,
                        contentDescription = stringResource(R.string.cd_search),
                        tint = colors.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (uiState.searchQuery.isEmpty()) {
                            Text(
                                text = stringResource(R.string.search_apps_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )
                        }
                        BasicTextField(
                            value = uiState.searchQuery,
                            onValueChange = onSearchChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                            cursorBrush = SolidColor(colors.brandPrimary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (uiState.searchQuery.isNotEmpty()) {
                        Icon(
                            imageVector = SeigenIcons.ClearX,
                            contentDescription = stringResource(R.string.cd_clear_search),
                            tint = colors.textSecondary,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable(role = Role.Button) { onSearchChange("") }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Filter Pills
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterPill(
                    text = stringResource(R.string.filter_all, uiState.totalCount),
                    selected = uiState.filterMode == AppFilterMode.ALL,
                    onClick = { onFilterChange(AppFilterMode.ALL) }
                )
                FilterPill(
                    text = stringResource(R.string.filter_locked, uiState.draftLockedCount),
                    selected = uiState.filterMode == AppFilterMode.LOCKED,
                    onClick = { onFilterChange(AppFilterMode.LOCKED) }
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            when {
                uiState.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = colors.brandPrimary)
                    }
                }
                uiState.draftItems.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = if (uiState.searchQuery.isNotBlank()) {
                                stringResource(R.string.empty_search_apps, uiState.searchQuery)
                            } else {
                                stringResource(R.string.empty_locked_apps)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(uiState.draftItems, key = { it.app.packageName }) { item ->
                            AppLockRowCard(
                                item = item,
                                iconDrawable = remember(item.app.packageName) { loadIcon(item.app.packageName) },
                                onToggle = { willLock ->
                                    if (willLock) {
                                        onToggleDraftApp(item.app.packageName)
                                    } else {
                                        pendingDisableApp = item.app
                                    }
                                }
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
                text = stringResource(R.string.done_cta),
                onClick = onDoneClick
            )
        }
    }

    pendingDisableApp?.let { app ->
        DisableAppLockDialog(
            appLabel = app.label,
            onConfirm = {
                onToggleDraftApp(app.packageName)
                pendingDisableApp = null
            },
            onDismiss = { pendingDisableApp = null }
        )
    }
}

@Composable
fun DisableAppLockDialog(
    appLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = SeigenTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.bgElevated,
        title = {
            Text(
                text = stringResource(R.string.disable_lock_dialog_title, appLabel),
                color = colors.textPrimary
            )
        },
        text = {
            Text(
                text = stringResource(R.string.disable_lock_dialog_message, appLabel),
                color = colors.textSecondary
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = stringResource(R.string.disable_lock_confirm),
                    color = colors.statusBreach
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.fingerprint_cancel),
                    color = colors.textSecondary
                )
            }
        }
    )
}

@Composable
private fun FilterPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = SeigenTheme.colors
    Surface(
        modifier = Modifier
            .height(34.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(role = Role.Tab, onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = if (selected) colors.accentCyanSurface else colors.bgSurface,
        border = BorderStroke(1.dp, if (selected) colors.accentCyan else colors.borderHairline)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFontFamily,
                color = if (selected) colors.accentCyan else colors.textSecondary
            )
        }
    }
}

@Composable
internal fun AppLockRowCard(
    item: AppListItem,
    iconDrawable: Drawable?,
    onToggle: (Boolean) -> Unit
) {
    val colors = SeigenTheme.colors
    val toggleCd = stringResource(R.string.cd_app_locked_toggle, item.app.label)
    val iconBitmap = remember(item.app.packageName, iconDrawable) {
        iconDrawable?.toSmallBitmap(96)
    }

    SeigenCard(
        backgroundColor = colors.bgSurface,
        borderColor = if (item.isLocked) colors.brandPrimary else colors.borderHairline,
        onClick = { onToggle(!item.isLocked) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(78.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (item.isLocked) colors.bgElevated else colors.bgKeypad),
                contentAlignment = Alignment.Center
            ) {
                if (iconBitmap != null) {
                    Image(
                        bitmap = iconBitmap,
                        contentDescription = null,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                } else {
                    Text(
                        text = item.app.initials,
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = if (item.isLocked) colors.accentCyan else colors.textSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.app.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(
                        if (item.isLocked) R.string.status_locked else R.string.status_unlocked
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = if (item.isLocked) colors.statusArmed else colors.textSecondary
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            SeigenToggleSwitch(
                checked = item.isLocked,
                onCheckedChange = onToggle,
                modifier = Modifier.semantics { contentDescription = toggleCd }
            )
        }
    }
}

private fun Drawable.toSmallBitmap(sizePx: Int): androidx.compose.ui.graphics.ImageBitmap? {
    return try {
        val bitmap = createBitmap(sizePx, sizePx)
        val canvas = Canvas(bitmap)
        setBounds(0, 0, canvas.width, canvas.height)
        draw(canvas)
        bitmap.asImageBitmap()
    } catch (_: Exception) {
        null
    }
}
