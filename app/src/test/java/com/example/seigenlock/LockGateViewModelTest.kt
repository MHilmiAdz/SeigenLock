package com.example.seigenlock

import com.example.seigenlock.data.AppSettings
import com.example.seigenlock.data.ReLockTiming
import com.example.seigenlock.data.SessionUnlockStore
import com.example.seigenlock.security.LockoutPolicy
import com.example.seigenlock.security.PinCryptoManager
import com.example.seigenlock.ui.screens.lockgate.LockGatePhase
import com.example.seigenlock.ui.screens.lockgate.LockGateViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class LockGateViewModelTest {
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
    fun correctPin_unlocksTargetPackage() = runTest {
        val crypto = PinCryptoManager(cipher = FakePinKeyCipher(), iterations = 1_000)
        val repo = FakeSettingsRepository(AppSettings(pinRecord = crypto.hashPin("123456")))
        val session = SessionUnlockStore(clock = { 0L })
        val vm = LockGateViewModel(
            targetPackage = "com.example.photos",
            targetAppLabel = "Photos",
            settingsRepository = repo,
            pinCryptoManager = crypto,
            lockoutPolicy = LockoutPolicy(),
            sessionUnlockStore = session,
            elapsedClock = { 0L },
            cryptoDispatcher = dispatcher,
            validationDelayMs = 0L
        )
        advanceUntilIdle()

        "123456".forEach { vm.onDigitPress(it.digitToInt()) }
        advanceUntilIdle()

        assertEquals(LockGatePhase.UNLOCK_SUCCESS, vm.uiState.value.phase)
        assertTrue(session.isUnlocked("com.example.photos", ReLockTiming.SCREEN_OFF))
        assertEquals(0, repo.current.failedAttempts)
    }

    @Test
    fun threeWrongAttempts_persistsLockoutAndCountsDown() = runTest {
        var now = 1_000L
        val crypto = PinCryptoManager(cipher = FakePinKeyCipher(), iterations = 1_000)
        val repo = FakeSettingsRepository(AppSettings(pinRecord = crypto.hashPin("123456")))
        val session = SessionUnlockStore(clock = { now })
        val vm = LockGateViewModel(
            targetPackage = "com.example.photos",
            targetAppLabel = "Photos",
            settingsRepository = repo,
            pinCryptoManager = crypto,
            lockoutPolicy = LockoutPolicy(),
            sessionUnlockStore = session,
            elapsedClock = { now },
            cryptoDispatcher = dispatcher,
            validationDelayMs = 0L
        )
        advanceUntilIdle()

        repeat(3) {
            "000000".forEach { vm.onDigitPress(it.digitToInt()) }
            advanceTimeBy(10L.milliseconds)
        }

        assertEquals(LockGatePhase.LOCKOUT_PAUSE, vm.uiState.value.phase)
        assertEquals(3, repo.current.failedAttempts)
        assertEquals(5, vm.uiState.value.lockoutRemainingSeconds)

        now += 5_000L
        advanceTimeBy(250L.milliseconds)
        assertEquals(LockGatePhase.PIN_INPUT, vm.uiState.value.phase)
        assertEquals(0, vm.uiState.value.lockoutRemainingSeconds)
    }

    @Test
    fun forgotKey_fingerprintVerifiedResetsPinAndUnlocks() = runTest {
        val crypto = PinCryptoManager(cipher = FakePinKeyCipher(), iterations = 1_000)
        val repo = FakeSettingsRepository(
            AppSettings(
                pinRecord = crypto.hashPin("123456"),
                creatorFingerprintLinked = true,
                failedAttempts = 3,
                lockoutUntilElapsedMs = 6_000L
            )
        )
        val vm = LockGateViewModel(
            targetPackage = "com.example.photos",
            targetAppLabel = "Photos",
            settingsRepository = repo,
            pinCryptoManager = crypto,
            lockoutPolicy = LockoutPolicy(),
            sessionUnlockStore = SessionUnlockStore(clock = { 1_000L }),
            elapsedClock = { 1_000L },
            cryptoDispatcher = dispatcher,
            validationDelayMs = 0L
        )
        advanceTimeBy(10L.milliseconds)
        assertEquals(LockGatePhase.LOCKOUT_PAUSE, vm.uiState.value.phase)

        vm.openForgotKey()
        assertEquals(LockGatePhase.FORGOT_KEY, vm.uiState.value.phase)

        vm.onFingerprintVerified()
        assertEquals(LockGatePhase.RESET_PIN_CREATE, vm.uiState.value.phase)

        "987654".forEach { vm.onDigitPress(it.digitToInt()) }
        advanceUntilIdle()
        assertEquals(LockGatePhase.RESET_PIN_CONFIRM, vm.uiState.value.phase)

        "987654".forEach { vm.onDigitPress(it.digitToInt()) }
        advanceUntilIdle()
        assertEquals(LockGatePhase.UNLOCK_SUCCESS, vm.uiState.value.phase)
        assertTrue(crypto.verifyPin("987654", repo.current.pinRecord))
    }
}
