package com.example.seigenlock.ui.screens.apps

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.seigenlock.data.AppCatalog
import com.example.seigenlock.data.InstalledApp
import com.example.seigenlock.data.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AppListItem(
    val app: InstalledApp,
    val isLocked: Boolean
)

data class AppListUiState(
    val watchlistItems: List<AppListItem> = emptyList(),
    val lockedCount: Int = 0,
    val watchlistCount: Int = 0,
    val addCandidates: List<InstalledApp> = emptyList(),
    val allAddCandidatesCount: Int = 0,
    val addSearchQuery: String = "",
    val addSelectedPackages: Set<String> = emptySet(),
    val isEditMode: Boolean = false,
    val editSelectedPackages: Set<String> = emptySet(),
    val isLoading: Boolean = true,
    val hasUsageAccess: Boolean = true,
    val hasOverlayPermission: Boolean = true
) {
    val missingPermissions: Boolean
        get() = lockedCount > 0 && (!hasUsageAccess || !hasOverlayPermission)
}

class AppListViewModel(
    private val appCatalog: AppCatalog,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val installedApps = MutableStateFlow<List<InstalledApp>>(emptyList())
    private val isLoading = MutableStateFlow(true)
    private val addSearchQuery = MutableStateFlow("")
    private val addSelectedPackages = MutableStateFlow<Set<String>>(emptySet())
    private val isEditMode = MutableStateFlow(false)
    private val editSelectedPackages = MutableStateFlow<Set<String>>(emptySet())
    private val permissionState = MutableStateFlow(true to true)

    private val watchlistState = MutableStateFlow<Set<String>>(emptySet())

    val uiState: StateFlow<AppListUiState> = combine(
        installedApps,
        settingsRepository.settings,
        combine(addSearchQuery, addSelectedPackages) { q, s -> q to s },
        combine(isEditMode, editSelectedPackages) { e, s -> e to s },
        combine(isLoading, permissionState) { l, p -> l to p }
    ) { apps, settings, (query, addSelected), (editMode, editSelected), (loading, perms) ->
        val watchlistSet = settings.watchlistPackages + settings.lockedPackages
        val lockedSet = settings.lockedPackages
        watchlistState.value = watchlistSet

        val watchlistItems = apps
            .filter { it.packageName in watchlistSet }
            .map { app -> AppListItem(app = app, isLocked = app.packageName in lockedSet) }

        val lockedCount = watchlistItems.count { it.isLocked }

        val allCandidates = apps.filter { it.packageName !in watchlistSet }
        val trimmed = query.trim()
        val filteredCandidates = if (trimmed.isEmpty()) {
            allCandidates
        } else {
            allCandidates.filter { app ->
                app.label.contains(trimmed, ignoreCase = true) ||
                    app.packageName.contains(trimmed, ignoreCase = true)
            }
        }

        val validEditSelected = if (editMode) {
            editSelected.intersect(watchlistItems.map { it.app.packageName }.toSet())
        } else {
            emptySet()
        }

        AppListUiState(
            watchlistItems = watchlistItems,
            lockedCount = lockedCount,
            watchlistCount = watchlistItems.size,
            addCandidates = filteredCandidates,
            allAddCandidatesCount = allCandidates.size,
            addSearchQuery = query,
            addSelectedPackages = addSelected.intersect(allCandidates.map { it.packageName }.toSet()),
            isEditMode = editMode,
            editSelectedPackages = validEditSelected,
            isLoading = loading,
            hasUsageAccess = perms.first,
            hasOverlayPermission = perms.second
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppListUiState()
    )

    init {
        refreshApps()
    }

    fun refreshApps() {
        viewModelScope.launch {
            isLoading.value = true
            installedApps.value = appCatalog.getLaunchableApps()
            isLoading.value = false
        }
    }

    fun updatePermissions(hasUsageAccess: Boolean, hasOverlayPermission: Boolean) {
        permissionState.value = hasUsageAccess to hasOverlayPermission
    }

    fun setAppPaused(packageName: String, paused: Boolean) {
        viewModelScope.launch {
            settingsRepository.setPackagePaused(packageName, paused)
        }
    }

    fun beginAddApps() {
        addSearchQuery.value = ""
        addSelectedPackages.value = emptySet()
    }

    fun onAddSearchQueryChange(query: String) {
        addSearchQuery.value = query
    }

    fun toggleAddSelection(packageName: String) {
        val next = addSelectedPackages.value.toMutableSet()
        if (!next.add(packageName)) {
            next.remove(packageName)
        }
        addSelectedPackages.value = next
    }

    fun commitAddApps(): Boolean {
        val selected = addSelectedPackages.value
        if (selected.isEmpty()) return false
        viewModelScope.launch {
            settingsRepository.addAppsToWatchlist(selected)
        }
        addSelectedPackages.value = emptySet()
        addSearchQuery.value = ""
        return true
    }

    fun enterEditMode(initialPackage: String) {
        isEditMode.value = true
        editSelectedPackages.value = setOf(initialPackage)
    }

    fun exitEditMode() {
        isEditMode.value = false
        editSelectedPackages.value = emptySet()
    }

    fun toggleEditSelection(packageName: String) {
        val next = editSelectedPackages.value.toMutableSet()
        if (!next.add(packageName)) {
            next.remove(packageName)
        }
        editSelectedPackages.value = next
    }

    fun toggleSelectAllForEdit() {
        val allWatchlist = watchlistState.value
        editSelectedPackages.value = if (editSelectedPackages.value.size == allWatchlist.size && allWatchlist.isNotEmpty()) {
            emptySet()
        } else {
            allWatchlist
        }
    }

    fun removeSelectedFromWatchlist() {
        val toRemove = editSelectedPackages.value
        if (toRemove.isNotEmpty()) {
            viewModelScope.launch {
                settingsRepository.removeAppsFromWatchlist(toRemove)
            }
        }
        exitEditMode()
    }
}
