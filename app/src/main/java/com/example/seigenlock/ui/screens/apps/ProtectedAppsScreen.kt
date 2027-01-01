package com.example.seigenlock.ui.screens.apps

import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import com.example.seigenlock.R
import com.example.seigenlock.data.InstalledApp
import com.example.seigenlock.ui.components.SeigenDestructiveButton
import com.example.seigenlock.ui.components.SeigenGroupedRow
import com.example.seigenlock.ui.components.SeigenIcons
import com.example.seigenlock.ui.components.SeigenLogoMark
import com.example.seigenlock.ui.components.SeigenStatusPill
import com.example.seigenlock.ui.components.SeigenToggleSwitch
import com.example.seigenlock.ui.components.SeigenTopBar
import com.example.seigenlock.ui.components.groupedRowShape
import com.example.seigenlock.ui.theme.JetBrainsMonoFontFamily
import com.example.seigenlock.ui.theme.SeigenMotion
import com.example.seigenlock.ui.theme.SeigenTheme

@Composable
fun ProtectedAppsScreen(
    uiState: AppListUiState,
    loadIcon: (String) -> Drawable?,
    onSetAppPaused: (String, Boolean) -> Unit,
    onAddAppsClick: () -> Unit,
    onEnterEditMode: (String) -> Unit,
    onExitEditMode: () -> Unit,
    onToggleEditSelection: (String) -> Unit,
    onToggleSelectAll: () -> Unit,
    onConfirmRemoveSelected: () -> Unit,
    onOpenSettings: () -> Unit,
    onFixPermissions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SeigenTheme.colors
    val reducedMotion = SeigenTheme.reducedMotion
    val view = LocalView.current
    var pendingPauseApp by remember { mutableStateOf<InstalledApp?>(null) }
    var showRemoveDialog by remember { mutableStateOf(false) }

    if (uiState.isEditMode) {
        BackHandler(onBack = onExitEditMode)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            SeigenTopBar(
                rightContent = {
                    if (uiState.isEditMode) {
                        Text(
                            text = stringResource(R.string.edit_list_badge),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = colors.onSurfaceVariant
                        )
                    } else {
                        val badgeText = if (uiState.watchlistCount == 0) {
                            stringResource(R.string.locked_count_zero)
                        } else {
                            stringResource(
                                R.string.locked_fraction_badge,
                                uiState.lockedCount,
                                uiState.watchlistCount
                            )
                        }
                        val badgeColor = if (uiState.lockedCount > 0) {
                            colors.accentJade
                        } else {
                            colors.muted
                        }
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = badgeColor
                        )
                    }
                }
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 24.dp)
            ) {
                if (uiState.isEditMode) {
                    val allSelected = uiState.watchlistCount > 0 &&
                        uiState.editSelectedPackages.size == uiState.watchlistCount
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                onClick = onExitEditMode,
                                modifier = Modifier.size(40.dp),
                                shape = CircleShape,
                                color = colors.surfaceContainerHigh
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = SeigenIcons.ClearX,
                                        contentDescription = stringResource(R.string.cd_close_edit_mode),
                                        tint = colors.onSurface,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = stringResource(
                                    R.string.edit_selected_count,
                                    uiState.editSelectedPackages.size
                                ),
                                style = MaterialTheme.typography.headlineMedium,
                                color = colors.onSurface
                            )
                        }

                        Text(
                            text = stringResource(
                                if (allSelected) R.string.edit_clear_selection else R.string.edit_select_all
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = colors.accentBlue,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(role = Role.Button, onClick = onToggleSelectAll)
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                } else {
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
                                color = colors.onSurface
                            )
                        }

                        Surface(
                            onClick = onOpenSettings,
                            modifier = Modifier.size(44.dp),
                            shape = CircleShape,
                            color = colors.surfaceContainerHigh
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = SeigenIcons.SettingsGear,
                                    contentDescription = stringResource(R.string.cd_settings),
                                    tint = colors.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                if (!uiState.isEditMode && uiState.missingPermissions) {
                    Spacer(modifier = Modifier.height(12.dp))
                    SeigenGroupedRow(
                        shape = RoundedCornerShape(20.dp),
                        backgroundColor = colors.errorRedContainer,
                        onClick = onFixPermissions
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.permissions_banner_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.permissions_banner_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onErrorRedContainer
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            SeigenStatusPill(
                                text = stringResource(R.string.permissions_banner_action),
                                foregroundColor = colors.onErrorRed,
                                backgroundColor = colors.errorRed,
                                onClick = onFixPermissions
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                when {
                    uiState.isLoading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = colors.accentBlue)
                        }
                    }
                    uiState.watchlistItems.isEmpty() -> {
                        // Screen 05: Empty Watchlist
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 32.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Surface(
                                modifier = Modifier.size(64.dp),
                                shape = RoundedCornerShape(20.dp),
                                color = colors.surfaceContainer
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = SeigenIcons.LockOutline,
                                        contentDescription = stringResource(R.string.cd_empty_lock),
                                        tint = colors.onSurfaceVariant,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = stringResource(R.string.empty_watchlist_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.empty_watchlist_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    else -> {
                        val total = uiState.watchlistItems.size
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            contentPadding = PaddingValues(bottom = if (uiState.isEditMode) 16.dp else 96.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            itemsIndexed(
                                items = uiState.watchlistItems,
                                key = { _, item -> item.app.packageName }
                            ) { index, item ->
                                val shape = groupedRowShape(index, total)
                                val iconDrawable = remember(item.app.packageName) {
                                    loadIcon(item.app.packageName)
                                }
                                if (uiState.isEditMode) {
                                    val selected = item.app.packageName in uiState.editSelectedPackages
                                    SelectableWatchlistRow(
                                        item = item,
                                        iconDrawable = iconDrawable,
                                        shape = shape,
                                        selected = selected,
                                        onClick = { onToggleEditSelection(item.app.packageName) }
                                    )
                                } else {
                                    WatchlistAppRow(
                                        item = item,
                                        iconDrawable = iconDrawable,
                                        shape = shape,
                                        onToggle = { willLock ->
                                            if (willLock) {
                                                onSetAppPaused(item.app.packageName, false)
                                            } else {
                                                pendingPauseApp = item.app
                                            }
                                        },
                                        onLongClick = {
                                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                            onEnterEditMode(item.app.packageName)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = uiState.isEditMode,
                enter = if (reducedMotion) EnterTransition.None else slideInVertically(
                    tween(220, easing = SeigenMotion.SheetDrawerEasing)
                ) { it },
                exit = if (reducedMotion) ExitTransition.None else slideOutVertically(
                    tween(180, easing = SeigenMotion.PressOutEasing)
                ) { it }
            ) {
                Column {
                    HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.surface)
                            .padding(horizontal = 24.dp, vertical = 16.dp)
                    ) {
                        SeigenDestructiveButton(
                            text = stringResource(R.string.remove_apps_cta, uiState.editSelectedPackages.size),
                            enabled = uiState.editSelectedPackages.isNotEmpty(),
                            onClick = { showRemoveDialog = true }
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = !uiState.isEditMode,
            enter = if (reducedMotion) EnterTransition.None else scaleIn(
                animationSpec = SeigenMotion.StandardSpring,
                initialScale = 0.72f
            ) + fadeIn(tween(120)),
            exit = if (reducedMotion) ExitTransition.None else scaleOut(
                animationSpec = tween(120),
                targetScale = 0.72f
            ) + fadeOut(tween(100)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp)
        ) {
            FloatingActionButton(
                onClick = onAddAppsClick,
                containerColor = colors.accentBlue,
                contentColor = colors.onAccentBlue,
                shape = RoundedCornerShape(16.dp),
                elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp),
                modifier = Modifier.size(56.dp)
            ) {
                Icon(
                    imageVector = SeigenIcons.Plus,
                    contentDescription = stringResource(R.string.cd_add_apps_fab),
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }

    pendingPauseApp?.let { app ->
        PauseAppLockDialog(
            appLabel = app.label,
            onConfirm = {
                onSetAppPaused(app.packageName, true)
                pendingPauseApp = null
            },
            onDismiss = { pendingPauseApp = null }
        )
    }

    if (showRemoveDialog) {
        RemoveAppsDialog(
            count = uiState.editSelectedPackages.size,
            onConfirm = {
                showRemoveDialog = false
                onConfirmRemoveSelected()
            },
            onDismiss = { showRemoveDialog = false }
        )
    }
}

@Composable
private fun WatchlistAppRow(
    item: AppListItem,
    iconDrawable: Drawable?,
    shape: RoundedCornerShape,
    onToggle: (Boolean) -> Unit,
    onLongClick: () -> Unit
) {
    val colors = SeigenTheme.colors
    val toggleCd = stringResource(R.string.cd_app_locked_toggle, item.app.label)
    val iconBitmap = remember(item.app.packageName, iconDrawable) {
        iconDrawable?.toSmallBitmap(96)
    }

    SeigenGroupedRow(
        shape = shape,
        backgroundColor = if (item.isLocked) colors.surfaceContainer else colors.surfaceContainerLow,
        onClick = { onToggle(!item.isLocked) },
        onLongClick = onLongClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(76.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIconBadge(
                initials = item.app.initials,
                iconBitmap = iconBitmap,
                containerColor = if (item.isLocked) colors.primary else colors.surfaceContainerHigh,
                contentColor = if (item.isLocked) colors.onPrimary else colors.onSurfaceVariant,
                dimmed = !item.isLocked
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.app.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (item.isLocked) colors.onSurface else colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(
                        if (item.isLocked) R.string.status_locked else R.string.status_paused
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = if (item.isLocked) colors.accentJade else colors.muted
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

@Composable
private fun SelectableWatchlistRow(
    item: AppListItem,
    iconDrawable: Drawable?,
    shape: RoundedCornerShape,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = SeigenTheme.colors
    val iconBitmap = remember(item.app.packageName, iconDrawable) {
        iconDrawable?.toSmallBitmap(96)
    }
    val selectCd = stringResource(R.string.cd_select_app, item.app.label)

    SeigenGroupedRow(
        shape = shape,
        backgroundColor = when {
            selected -> colors.accentBlueContainer
            item.isLocked -> colors.surfaceContainer
            else -> colors.surfaceContainerLow
        },
        borderColor = if (selected) colors.accentBlue else null,
        onClick = onClick,
        modifier = Modifier.semantics { contentDescription = selectCd }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIconBadge(
                initials = item.app.initials,
                iconBitmap = iconBitmap,
                containerColor = when {
                    selected -> colors.accentBlue
                    item.isLocked -> colors.primary
                    else -> colors.surfaceContainerHigh
                },
                contentColor = when {
                    selected -> colors.onAccentBlue
                    item.isLocked -> colors.onPrimary
                    else -> colors.onSurfaceVariant
                },
                dimmed = !selected && !item.isLocked
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.app.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (selected || item.isLocked) colors.onSurface else colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(
                        if (item.isLocked) R.string.status_locked else R.string.status_paused
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = when {
                        selected -> colors.onAccentBlueContainer
                        item.isLocked -> colors.accentJade
                        else -> colors.muted
                    }
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            SelectionCheckboxCircle(selected = selected)
        }
    }
}

@Composable
internal fun AppIconBadge(
    initials: String,
    iconBitmap: ImageBitmap?,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    dimmed: Boolean = false
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(containerColor)
            .alpha(if (dimmed) 0.55f else 1f),
        contentAlignment = Alignment.Center
    ) {
        if (iconBitmap != null) {
            Image(
                bitmap = iconBitmap,
                contentDescription = null,
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
        } else {
            Text(
                text = initials,
                style = MaterialTheme.typography.labelMedium,
                fontFamily = JetBrainsMonoFontFamily,
                color = contentColor
            )
        }
    }
}

@Composable
internal fun SelectionCheckboxCircle(selected: Boolean) {
    val colors = SeigenTheme.colors
    if (selected) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(colors.accentBlue),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = SeigenIcons.Checkmark,
                contentDescription = null,
                tint = colors.onAccentBlue,
                modifier = Modifier.size(14.dp)
            )
        }
    } else {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .border(1.5.dp, colors.outline, CircleShape)
        )
    }
}

@Composable
private fun PauseAppLockDialog(
    appLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = SeigenTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceContainerHigh,
        title = {
            Text(
                text = stringResource(R.string.pause_lock_dialog_title, appLabel),
                color = colors.onSurface
            )
        },
        text = {
            Text(
                text = stringResource(R.string.pause_lock_dialog_message, appLabel),
                color = colors.onSurfaceVariant
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = stringResource(R.string.pause_lock_confirm),
                    color = colors.errorRed
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.fingerprint_cancel),
                    color = colors.onSurfaceVariant
                )
            }
        }
    )
}

@Composable
private fun RemoveAppsDialog(
    count: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = SeigenTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceContainerHigh,
        title = {
            Text(
                text = if (count == 1) {
                    stringResource(R.string.remove_apps_dialog_title_singular)
                } else {
                    stringResource(R.string.remove_apps_dialog_title_plural, count)
                },
                color = colors.onSurface
            )
        },
        text = {
            Text(
                text = stringResource(R.string.remove_apps_dialog_message),
                color = colors.onSurfaceVariant
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = stringResource(R.string.remove_apps_confirm),
                    color = colors.errorRed
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.fingerprint_cancel),
                    color = colors.onSurfaceVariant
                )
            }
        }
    )
}

internal fun Drawable.toSmallBitmap(sizePx: Int): ImageBitmap? {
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
