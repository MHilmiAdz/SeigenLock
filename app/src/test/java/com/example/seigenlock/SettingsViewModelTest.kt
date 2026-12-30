package com.example.seigenlock

import com.example.seigenlock.data.AppSettings
import com.example.seigenlock.data.AppearanceMode
import com.example.seigenlock.data.ReLockTiming
import com.example.seigenlock.security.PinCryptoManager
import com.example.seigenlock.ui.screens.settings.ChangeKeyStep
import com.example.seigenlock.ui.screens.settings.SettingsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
class SettingsViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun updatesAllSettingsPersistedInRepository() = runTest {
        val crypto = PinCryptoManager(cipher = FakePinKeyCipher(), iterations = 1_000)
        val repo = FakeSettingsRepository(AppSettings(pinRecord = crypto.hashPin("111111")))
        val vm = SettingsViewModel(repo, crypto, cryptoDispatcher = dispatcher, stepDelayMs = 0L)

        vm.setReLockTiming(ReLockTiming.AFTER_1_MIN)
        vm.setScrambleKeypad(true)
        vm.setHideInRecents(false)
        vm.setAppearanceMode(AppearanceMode.LIGHT)
        advanceUntilIdle()

        assertEquals(ReLockTiming.AFTER_1_MIN, repo.current.reLockTiming)
        assertTrue(repo.current.scrambleKeypad)
        assertFalse(repo.current.hideInRecents)
        assertEquals(AppearanceMode.LIGHT, repo.current.appearanceMode)
    }

    @Test
    fun changeKeyFlow_verifiesOldAndSavesNewPin() = runTest {
        val crypto = PinCryptoManager(cipher = FakePinKeyCipher(), iterations = 1_000)
        val repo = FakeSettingsRepository(AppSettings(pinRecord = crypto.hashPin("111111")))
        val vm = SettingsViewModel(repo, crypto, cryptoDispatcher = dispatcher, stepDelayMs = 0L)

        "999999".forEach { vm.onChangeKeyDigit(it.digitToInt()) }
        advanceUntilIdle()
        assertEquals(ChangeKeyStep.VERIFY_CURRENT, vm.changeKeyState.value.step)
        assertTrue(vm.changeKeyState.value.isError)

        "111111".forEach { vm.onChangeKeyDigit(it.digitToInt()) }
        advanceUntilIdle()
        assertEquals(ChangeKeyStep.CREATE_NEW, vm.changeKeyState.value.step)

        "222222".forEach { vm.onChangeKeyDigit(it.digitToInt()) }
        advanceUntilIdle()
        assertEquals(ChangeKeyStep.CONFIRM_NEW, vm.changeKeyState.value.step)

        "222222".forEach { vm.onChangeKeyDigit(it.digitToInt()) }
        advanceUntilIdle()
        assertEquals(ChangeKeyStep.DONE, vm.changeKeyState.value.step)
        assertTrue(crypto.verifyPin("222222", repo.current.pinRecord))
    }
}
