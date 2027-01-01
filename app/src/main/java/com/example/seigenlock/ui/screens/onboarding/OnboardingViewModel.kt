package com.example.seigenlock.ui.screens.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.seigenlock.data.SessionUnlockStore
import com.example.seigenlock.data.SettingsRepository
import com.example.seigenlock.security.BiometricAvailability
import com.example.seigenlock.security.PinCryptoManager
import com.example.seigenlock.ui.components.SEIGEN_PIN_LENGTH
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds

enum class OnboardingStep {
    WELCOME,
    CREATE_KEY,
    CONFIRM_KEY,
    RECOVERY_ACCESS,
    COMPLETED
}

data class OnboardingUiState(
    val step: OnboardingStep = OnboardingStep.WELCOME,
    val createPin: String = "",
    val confirmPin: String = "",
    val isBusy: Boolean = false,
    val isError: Boolean = false,
    val shakeTrigger: Int = 0,
    val biometricAvailability: BiometricAvailability = BiometricAvailability.UNAVAILABLE,
    val isFingerprintLinked: Boolean = false,
    val fingerprintMessage: String? = null,
    val hasUsageAccess: Boolean = false,
    val hasOverlayPermission: Boolean = false
)

class OnboardingViewModel(
    private val settingsRepository: SettingsRepository,
    private val pinCryptoManager: PinCryptoManager,
    private val sessionUnlockStore: SessionUnlockStore,
    private val cryptoDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val stepDelayMs: Long = 120L
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    fun startSetup() {
        _uiState.update { it.copy(step = OnboardingStep.CREATE_KEY, createPin = "", confirmPin = "", isError = false) }
    }

    fun onCreateDigit(digit: Int) {
        val current = _uiState.value
        if (current.isBusy || current.createPin.length >= SEIGEN_PIN_LENGTH) return
        val next = current.createPin + digit
        _uiState.update { it.copy(createPin = next, isError = false) }
        if (next.length == SEIGEN_PIN_LENGTH) {
            viewModelScope.launch {
                _uiState.update { it.copy(isBusy = true) }
                if (stepDelayMs > 0) delay(stepDelayMs.milliseconds)
                _uiState.update {
                    it.copy(
                        step = OnboardingStep.CONFIRM_KEY,
                        confirmPin = "",
                        isBusy = false,
                        isError = false
                    )
                }
            }
        }
    }

    fun onCreateBackspace() {
        val current = _uiState.value
        if (current.isBusy || current.createPin.isEmpty()) return
        _uiState.update { it.copy(createPin = it.createPin.dropLast(1), isError = false) }
    }

    fun onConfirmDigit(digit: Int) {
        val current = _uiState.value
        if (current.isBusy || current.confirmPin.length >= SEIGEN_PIN_LENGTH) return
        val next = current.confirmPin + digit
        _uiState.update { it.copy(confirmPin = next, isError = false) }
        if (next.length == SEIGEN_PIN_LENGTH) {
            viewModelScope.launch {
                _uiState.update { it.copy(isBusy = true) }
                if (stepDelayMs > 0) delay(stepDelayMs.milliseconds)
                if (next == current.createPin) {
                    val record = withContext(cryptoDispatcher) { pinCryptoManager.hashPin(next) }
                    settingsRepository.savePinRecord(record)
                    settingsRepository.clearLockoutState()
                    _uiState.update {
                        it.copy(
                            step = OnboardingStep.RECOVERY_ACCESS,
                            createPin = "",
                            confirmPin = "",
                            isBusy = false,
                            isError = false
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isError = true,
                            shakeTrigger = it.shakeTrigger + 1
                        )
                    }
                    if (stepDelayMs > 0) delay(360L.milliseconds)
                    _uiState.update {
                        it.copy(
                            confirmPin = "",
                            isBusy = false
                        )
                    }
                }
            }
        }
    }

    fun onConfirmBackspace() {
        val current = _uiState.value
        if (current.isBusy || current.confirmPin.isEmpty()) return
        _uiState.update { it.copy(confirmPin = it.confirmPin.dropLast(1), isError = false) }
    }

    fun backToCreateKey() {
        _uiState.update {
            it.copy(
                step = OnboardingStep.CREATE_KEY,
                createPin = "",
                confirmPin = "",
                isError = false,
                isBusy = false
            )
        }
    }

    fun updateEnvironment(
        biometricAvailability: BiometricAvailability,
        hasUsageAccess: Boolean,
        hasOverlayPermission: Boolean
    ) {
        _uiState.update {
            it.copy(
                biometricAvailability = biometricAvailability,
                hasUsageAccess = hasUsageAccess,
                hasOverlayPermission = hasOverlayPermission
            )
        }
    }

    fun onFingerprintLinked() {
        viewModelScope.launch {
            settingsRepository.setCreatorFingerprintLinked(true)
            _uiState.update { it.copy(isFingerprintLinked = true, fingerprintMessage = null) }
        }
    }

    fun onFingerprintError(message: String) {
        _uiState.update { it.copy(fingerprintMessage = message) }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            settingsRepository.setOnboardingCompleted(true)
            sessionUnlockStore.markUnlocked(SessionUnlockStore.SELF_PACKAGE_KEY)
            _uiState.update { it.copy(step = OnboardingStep.COMPLETED) }
        }
    }
}
