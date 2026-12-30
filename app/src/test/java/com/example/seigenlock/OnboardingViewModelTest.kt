package com.example.seigenlock

import com.example.seigenlock.data.SessionUnlockStore
import com.example.seigenlock.security.BiometricAvailability
import com.example.seigenlock.security.PinCryptoManager
import com.example.seigenlock.ui.screens.onboarding.OnboardingStep
import com.example.seigenlock.ui.screens.onboarding.OnboardingViewModel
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {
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
    fun happyPath_createsConfirmSavesPinAndCompletesWithoutBiometrics() = runTest {
        val repo = FakeSettingsRepository()
        val crypto = PinCryptoManager(cipher = FakePinKeyCipher(), iterations = 1_000)
        val session = SessionUnlockStore(clock = { 100L })
        val vm = OnboardingViewModel(
            settingsRepository = repo,
            pinCryptoManager = crypto,
            sessionUnlockStore = session,
            cryptoDispatcher = dispatcher,
            stepDelayMs = 0L
        )

        vm.startSetup()
        assertEquals(OnboardingStep.CREATE_KEY, vm.uiState.value.step)

        "123456".forEach { vm.onCreateDigit(it.digitToInt()) }
        advanceUntilIdle()
        assertEquals(OnboardingStep.CONFIRM_KEY, vm.uiState.value.step)

        "123456".forEach { vm.onConfirmDigit(it.digitToInt()) }
        advanceUntilIdle()
        assertEquals(OnboardingStep.RECOVERY_ACCESS, vm.uiState.value.step)
        assertNotNull(repo.current.pinRecord)
        assertTrue(crypto.verifyPin("123456", repo.current.pinRecord))

        vm.updateEnvironment(BiometricAvailability.NO_HARDWARE, hasUsageAccess = false, hasOverlayPermission = false)
        vm.completeOnboarding()
        advanceUntilIdle()
        assertEquals(OnboardingStep.COMPLETED, vm.uiState.value.step)
        assertTrue(repo.current.onboardingCompleted)
    }

    @Test
    fun confirmMismatch_triggersShakeAndClearsInput() = runTest {
        val repo = FakeSettingsRepository()
        val crypto = PinCryptoManager(cipher = FakePinKeyCipher(), iterations = 1_000)
        val vm = OnboardingViewModel(
            settingsRepository = repo,
            pinCryptoManager = crypto,
            sessionUnlockStore = SessionUnlockStore(),
            cryptoDispatcher = dispatcher,
            stepDelayMs = 0L
        )

        vm.startSetup()
        "123456".forEach { vm.onCreateDigit(it.digitToInt()) }
        advanceUntilIdle()
        "654321".forEach { vm.onConfirmDigit(it.digitToInt()) }
        advanceUntilIdle()

        assertEquals(OnboardingStep.CONFIRM_KEY, vm.uiState.value.step)
        assertTrue(vm.uiState.value.isError)
        assertEquals(1, vm.uiState.value.shakeTrigger)
        assertEquals("", vm.uiState.value.confirmPin)
        assertFalse(repo.current.onboardingCompleted)
    }
}
