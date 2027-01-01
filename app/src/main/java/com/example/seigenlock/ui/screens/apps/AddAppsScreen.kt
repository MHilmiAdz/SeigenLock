package com.example.seigenlock.ui.screens.apps

import android.graphics.drawable.Drawable
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.seigenlock.R
import com.example.seigenlock.ui.components.SeigenGroupedRow
import com.example.seigenlock.ui.components.SeigenIcons
import com.example.seigenlock.ui.components.SeigenPrimaryButton
import com.example.seigenlock.ui.components.SeigenTopBar
import com.example.seigenlock.ui.components.groupedRowShape
import com.example.seigenlock.ui.theme.JetBrainsMonoFontFamily
import com.example.seigenlock.ui.theme.SeigenTheme

@Composable
fun AddAppsScreen(
    uiState: AppListUiState,
    loadIcon: (String) -> Drawable?,
    onSearchChange: (String) -> Unit,
    onToggleSelect: (String) -> Unit,
    onBackClick: () -> Unit,
    onAddSelectedClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SeigenTheme.colors
    val selectedCount = uiState.addSelectedPackages.size

    BackHandler(onBack = onBackClick)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
    ) {
        SeigenTopBar(
            leftContent = {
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
            rightContent = {
                if (selectedCount > 0) {
                    Text(
                        text = stringResource(R.string.add_apps_selected_badge, selectedCount),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = colors.accentBlue
                    )
                }
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 24.dp)
        ) {
            Text(
                text = stringResource(R.string.add_apps_title),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.onSurface,
                modifier = Modifier.padding(top = 4.dp, bottom = 14.dp)
            )

            // Search bar (no filter tabs per Monolith Triad v3.0)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(14.dp),
                color = colors.surfaceContainer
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
                        tint = colors.muted,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (uiState.addSearchQuery.isEmpty()) {
                            Text(
                                text = stringResource(R.string.add_apps_search_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant
                            )
                        }
                        BasicTextField(
                            value = uiState.addSearchQuery,
                            onValueChange = onSearchChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
                            cursorBrush = SolidColor(colors.accentBlue),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (uiState.addSearchQuery.isNotEmpty()) {
                        Icon(
                            imageVector = SeigenIcons.ClearX,
                            contentDescription = stringResource(R.string.cd_clear_search),
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable(role = Role.Button) { onSearchChange("") }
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
                uiState.addCandidates.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (uiState.allAddCandidatesCount == 0) {
                                stringResource(R.string.add_apps_empty)
                            } else {
                                stringResource(R.string.empty_search_apps, uiState.addSearchQuery)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                else -> {
                    val total = uiState.addCandidates.size
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(
                            items = uiState.addCandidates,
                            key = { _, app -> app.packageName }
                        ) { index, app ->
                            val selected = app.packageName in uiState.addSelectedPackages
                            val iconDrawable = remember(app.packageName) { loadIcon(app.packageName) }
                            val iconBitmap = remember(app.packageName, iconDrawable) {
                                iconDrawable?.toSmallBitmap(96)
                            }
                            val selectCd = stringResource(R.string.cd_select_app, app.label)

                            SeigenGroupedRow(
                                shape = groupedRowShape(index, total),
                                backgroundColor = if (selected) colors.accentBlueContainer else colors.surfaceContainer,
                                borderColor = if (selected) colors.accentBlue else null,
                                onClick = { onToggleSelect(app.packageName) },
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
                                        initials = app.initials,
                                        iconBitmap = iconBitmap,
                                        containerColor = if (selected) colors.accentBlue else colors.surfaceContainerHigh,
                                        contentColor = if (selected) colors.onAccentBlue else colors.onSurface
                                    )

                                    Spacer(modifier = Modifier.width(14.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = app.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = stringResource(R.string.status_installed),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            color = if (selected) colors.onAccentBlueContainer else colors.muted
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    SelectionCheckboxCircle(selected = selected)
                                }
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface)
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            val ctaText = when (selectedCount) {
                0 -> stringResource(R.string.add_apps_cta_empty)
                1 -> stringResource(R.string.add_apps_cta_singular)
                else -> stringResource(R.string.add_apps_cta_plural, selectedCount)
            }
            SeigenPrimaryButton(
                text = ctaText,
                enabled = selectedCount > 0,
                onClick = onAddSelectedClick
            )
        }
    }
}
