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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppFilterMode {
    ALL,
    LOCKED
}

data class AppListItem(
    val app: InstalledApp,
    val isLocked: Boolean
)

data class AppListUiState(
    val lockedItems: List<AppListItem> = emptyList(),
    val savedLockedCount: Int = 0,
    val draftItems: List<AppListItem> = emptyList(),
    val totalCount: Int = 0,
    val draftLockedCount: Int = 0,
    val searchQuery: String = "",
    val filterMode: AppFilterMode = AppFilterMode.ALL,
    val isLoading: Boolean = true,
    val hasUsageAccess: Boolean = true,
    val hasOverlayPermission: Boolean = true
) {
    val missingPermissions: Boolean
        get() = savedLockedCount > 0 && (!hasUsageAccess || !hasOverlayPermission)
}

class AppListViewModel(
    private val appCatalog: AppCatalog,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val installedApps = MutableStateFlow<List<InstalledApp>>(emptyList())
    private val isLoading = MutableStateFlow(true)
    private val searchQuery = MutableStateFlow("")
    private val filterMode = MutableStateFlow(AppFilterMode.ALL)
    private val permissionState = MutableStateFlow(true to true)
    private val savedLockedPackages = settingsRepository.settings
        .map { it.lockedPackages }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptySet()
        )
    private val draftLockedPackages = MutableStateFlow<Set<String>?>(null)

    val uiState: StateFlow<AppListUiState> = combine(
        installedApps,
        savedLockedPackages,
        draftLockedPackages,
        combine(searchQuery, filterMode) { query, filter -> query to filter },
        combine(isLoading, permissionState) { loading, perms -> loading to perms }
    ) { apps, savedSet, draft, (query, filter), (loading, perms) ->
        val activeDraft = draft ?: savedSet
        val trimmed = query.trim()

        val lockedItems = apps
            .filter { it.packageName in savedSet }
            .map { app -> AppListItem(app = app, isLocked = true) }

        val draftLockedCount = apps.count { it.packageName in activeDraft }

        val draftItems = apps
            .asSequence()
            .filter { app ->
                when (filter) {
                    AppFilterMode.ALL -> true
                    AppFilterMode.LOCKED -> app.packageName in activeDraft
                }
            }
            .filter { app ->
                trimmed.isEmpty() ||
                    app.label.contains(trimmed, ignoreCase = true) ||
                    app.packageName.contains(trimmed, ignoreCase = true)
            }
            .map { app -> AppListItem(app = app, isLocked = app.packageName in activeDraft) }
            .toList()

        AppListUiState(
            lockedItems = lockedItems,
            savedLockedCount = lockedItems.size,
            draftItems = draftItems,
            totalCount = apps.size,
            draftLockedCount = draftLockedCount,
            searchQuery = query,
            filterMode = filter,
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

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun onFilterChange(mode: AppFilterMode) {
        filterMode.value = mode
    }

    fun beginModifyingLockedApps() {
        draftLockedPackages.value = savedLockedPackages.value
        searchQuery.value = ""
        filterMode.value = AppFilterMode.ALL
    }

    fun toggleDraftAppLock(packageName: String) {
        val current = (draftLockedPackages.value ?: savedLockedPackages.value).toMutableSet()
        if (!current.add(packageName)) {
            current.remove(packageName)
        }
        draftLockedPackages.value = current
    }

    fun commitDraftLockedApps(): Boolean {
        val saved = savedLockedPackages.value
        val draft = draftLockedPackages.value ?: saved
        val hasNewlyLocked = (draft - saved).isNotEmpty()
        viewModelScope.launch {
            settingsRepository.setLockedPackages(draft)
        }
        draftLockedPackages.value = null
        searchQuery.value = ""
        filterMode.value = AppFilterMode.ALL
        return hasNewlyLocked
    }

    fun discardDraftLockedApps() {
        draftLockedPackages.value = null
        searchQuery.value = ""
        filterMode.value = AppFilterMode.ALL
    }

    fun unlockApp(packageName: String) {
        viewModelScope.launch {
            settingsRepository.setLockedPackages(savedLockedPackages.value - packageName)
        }
    }
}
