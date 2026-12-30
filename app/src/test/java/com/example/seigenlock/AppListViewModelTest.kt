package com.example.seigenlock

import android.graphics.drawable.Drawable
import com.example.seigenlock.data.AppCatalog
import com.example.seigenlock.data.AppSettings
import com.example.seigenlock.data.InstalledApp
import com.example.seigenlock.ui.screens.apps.AppFilterMode
import com.example.seigenlock.ui.screens.apps.AppListViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppListViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    private val testCatalog = object : AppCatalog {
        override suspend fun getLaunchableApps(): List<InstalledApp> = listOf(
            InstalledApp("com.example.bank", "Banking", "BK"),
            InstalledApp("com.example.notes", "Notes", "NT"),
            InstalledApp("com.example.photos", "Photos", "PH")
        )
        override fun getAppIcon(packageName: String): Drawable? = null
        override fun getAppLabel(packageName: String): String = packageName
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun lockedItemsShowsOnlySavedLockedAppsAndUnlockAppRemovesIt() = runTest {
        val repo = FakeSettingsRepository(
            AppSettings(lockedPackages = setOf("com.example.photos"))
        )
        val vm = AppListViewModel(testCatalog, repo)
        val collector = launch { vm.uiState.collect() }
        advanceUntilIdle()

        assertEquals(3, vm.uiState.value.totalCount)
        assertEquals(1, vm.uiState.value.savedLockedCount)
        assertEquals(listOf("com.example.photos"), vm.uiState.value.lockedItems.map { it.app.packageName })

        vm.updatePermissions(hasUsageAccess = false, hasOverlayPermission = true)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.missingPermissions)

        vm.unlockApp("com.example.photos")
        advanceUntilIdle()
        assertEquals(0, vm.uiState.value.savedLockedCount)
        assertTrue(vm.uiState.value.lockedItems.isEmpty())
        assertTrue(repo.current.lockedPackages.isEmpty())

        collector.cancel()
    }

    @Test
    fun draftDiscardLeavesSavedPackagesUntouched() = runTest {
        val repo = FakeSettingsRepository(
            AppSettings(lockedPackages = setOf("com.example.photos"))
        )
        val vm = AppListViewModel(testCatalog, repo)
        val collector = launch { vm.uiState.collect() }
        advanceUntilIdle()

        vm.beginModifyingLockedApps()
        vm.toggleDraftAppLock("com.example.notes")
        vm.toggleDraftAppLock("com.example.photos")
        advanceUntilIdle()

        assertEquals(1, vm.uiState.value.draftLockedCount)
        assertEquals(setOf("com.example.photos"), repo.current.lockedPackages)
        assertEquals(listOf("com.example.photos"), vm.uiState.value.lockedItems.map { it.app.packageName })

        vm.discardDraftLockedApps()
        advanceUntilIdle()

        assertEquals(setOf("com.example.photos"), repo.current.lockedPackages)
        assertEquals(1, vm.uiState.value.draftLockedCount)

        collector.cancel()
    }

    @Test
    fun commitDraftPersistsSelectionAndReportsNewlyLockedApps() = runTest {
        val repo = FakeSettingsRepository(
            AppSettings(lockedPackages = setOf("com.example.photos"))
        )
        val vm = AppListViewModel(testCatalog, repo)
        val collector = launch { vm.uiState.collect() }
        advanceUntilIdle()

        vm.beginModifyingLockedApps()
        vm.toggleDraftAppLock("com.example.bank")
        advanceUntilIdle()
        val addedNew = vm.commitDraftLockedApps()
        advanceUntilIdle()

        assertTrue(addedNew)
        assertEquals(setOf("com.example.photos", "com.example.bank"), repo.current.lockedPackages)
        assertEquals(2, vm.uiState.value.savedLockedCount)

        vm.beginModifyingLockedApps()
        vm.toggleDraftAppLock("com.example.bank")
        advanceUntilIdle()
        val removedOnly = vm.commitDraftLockedApps()
        advanceUntilIdle()

        assertFalse(removedOnly)
        assertEquals(setOf("com.example.photos"), repo.current.lockedPackages)

        collector.cancel()
    }

    @Test
    fun searchAndFilterReflectActiveDraftState() = runTest {
        val repo = FakeSettingsRepository()
        val vm = AppListViewModel(testCatalog, repo)
        val collector = launch { vm.uiState.collect() }
        advanceUntilIdle()

        vm.beginModifyingLockedApps()
        vm.toggleDraftAppLock("com.example.notes")
        vm.toggleDraftAppLock("com.example.photos")
        advanceUntilIdle()

        assertEquals(2, vm.uiState.value.draftLockedCount)
        assertEquals(0, vm.uiState.value.savedLockedCount)

        vm.onFilterChange(AppFilterMode.LOCKED)
        advanceUntilIdle()
        assertEquals(
            listOf("com.example.notes", "com.example.photos"),
            vm.uiState.value.draftItems.map { it.app.packageName }
        )

        vm.onSearchQueryChange("not")
        advanceUntilIdle()
        assertEquals(
            listOf("com.example.notes"),
            vm.uiState.value.draftItems.map { it.app.packageName }
        )

        vm.onFilterChange(AppFilterMode.ALL)
        vm.onSearchQueryChange("bank")
        advanceUntilIdle()
        assertEquals(
            listOf("com.example.bank"),
            vm.uiState.value.draftItems.map { it.app.packageName }
        )
        assertFalse(vm.uiState.value.draftItems.first().isLocked)

        collector.cancel()
    }
}
