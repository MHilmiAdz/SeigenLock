package com.example.seigenlock

import android.graphics.drawable.Drawable
import com.example.seigenlock.data.AppCatalog
import com.example.seigenlock.data.AppSettings
import com.example.seigenlock.data.InstalledApp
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
    fun watchlistMigration_includesLegacyLockedPackages() = runTest {
        val repo = FakeSettingsRepository(
            AppSettings(lockedPackages = setOf("com.example.photos"))
        )
        val vm = AppListViewModel(testCatalog, repo)
        val collector = launch { vm.uiState.collect() }
        advanceUntilIdle()

        assertEquals(1, vm.uiState.value.watchlistCount)
        assertEquals(1, vm.uiState.value.lockedCount)
        assertEquals(listOf("com.example.photos"), vm.uiState.value.watchlistItems.map { it.app.packageName })
        assertTrue(vm.uiState.value.watchlistItems.first().isLocked)
        assertEquals(
            listOf("com.example.bank", "com.example.notes"),
            vm.uiState.value.addCandidates.map { it.packageName }
        )

        collector.cancel()
    }

    @Test
    fun addApps_addsAsLockedAndExcludesFromCandidates() = runTest {
        val repo = FakeSettingsRepository()
        val vm = AppListViewModel(testCatalog, repo)
        val collector = launch { vm.uiState.collect() }
        advanceUntilIdle()

        vm.beginAddApps()
        vm.onAddSearchQueryChange("not")
        advanceUntilIdle()
        assertEquals(listOf("com.example.notes"), vm.uiState.value.addCandidates.map { it.packageName })

        vm.toggleAddSelection("com.example.notes")
        vm.onAddSearchQueryChange("")
        vm.toggleAddSelection("com.example.photos")
        advanceUntilIdle()
        assertEquals(setOf("com.example.notes", "com.example.photos"), vm.uiState.value.addSelectedPackages)

        val added = vm.commitAddApps()
        advanceUntilIdle()
        assertTrue(added)
        assertEquals(setOf("com.example.notes", "com.example.photos"), repo.current.watchlistPackages)
        assertEquals(setOf("com.example.notes", "com.example.photos"), repo.current.lockedPackages)
        assertEquals(2, vm.uiState.value.lockedCount)
        assertEquals(2, vm.uiState.value.watchlistCount)
        assertEquals(listOf("com.example.bank"), vm.uiState.value.addCandidates.map { it.packageName })

        collector.cancel()
    }

    @Test
    fun pauseAndResume_keepsAppOnWatchlistAndUpdatesCounts() = runTest {
        val repo = FakeSettingsRepository(
            AppSettings(
                watchlistPackages = setOf("com.example.photos", "com.example.notes"),
                lockedPackages = setOf("com.example.photos", "com.example.notes")
            )
        )
        val vm = AppListViewModel(testCatalog, repo)
        val collector = launch { vm.uiState.collect() }
        advanceUntilIdle()

        vm.setAppPaused("com.example.notes", paused = true)
        advanceUntilIdle()
        assertEquals(2, vm.uiState.value.watchlistCount)
        assertEquals(1, vm.uiState.value.lockedCount)
        val notesItem = vm.uiState.value.watchlistItems.first { it.app.packageName == "com.example.notes" }
        assertFalse(notesItem.isLocked)
        assertFalse("com.example.notes" in repo.current.lockedPackages)
        assertTrue("com.example.notes" in repo.current.watchlistPackages)

        vm.updatePermissions(hasUsageAccess = false, hasOverlayPermission = true)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.missingPermissions)

        vm.setAppPaused("com.example.notes", paused = false)
        advanceUntilIdle()
        assertEquals(2, vm.uiState.value.lockedCount)
        assertTrue("com.example.notes" in repo.current.lockedPackages)

        collector.cancel()
    }

    @Test
    fun editMode_selectsAndRemovesFromWatchlistAndLockedSet() = runTest {
        val repo = FakeSettingsRepository(
            AppSettings(
                watchlistPackages = setOf("com.example.bank", "com.example.notes", "com.example.photos"),
                lockedPackages = setOf("com.example.bank", "com.example.photos")
            )
        )
        val vm = AppListViewModel(testCatalog, repo)
        val collector = launch { vm.uiState.collect() }
        advanceUntilIdle()

        vm.enterEditMode("com.example.photos")
        advanceUntilIdle()
        assertTrue(vm.uiState.value.isEditMode)
        assertEquals(setOf("com.example.photos"), vm.uiState.value.editSelectedPackages)

        vm.toggleEditSelection("com.example.notes")
        advanceUntilIdle()
        assertEquals(setOf("com.example.photos", "com.example.notes"), vm.uiState.value.editSelectedPackages)

        vm.toggleSelectAllForEdit()
        advanceUntilIdle()
        assertEquals(3, vm.uiState.value.editSelectedPackages.size)

        vm.toggleSelectAllForEdit()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.editSelectedPackages.isEmpty())

        vm.toggleEditSelection("com.example.photos")
        vm.toggleEditSelection("com.example.notes")
        vm.removeSelectedFromWatchlist()
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isEditMode)
        assertEquals(setOf("com.example.bank"), repo.current.watchlistPackages)
        assertEquals(setOf("com.example.bank"), repo.current.lockedPackages)
        assertEquals(1, vm.uiState.value.watchlistCount)
        assertEquals(1, vm.uiState.value.lockedCount)

        collector.cancel()
    }
}
