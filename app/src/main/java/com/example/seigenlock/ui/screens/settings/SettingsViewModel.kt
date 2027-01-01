package com.example.seigenlock.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.seigenlock.data.AppSettings
import com.example.seigenlock.data.AppearanceMode
import com.example.seigenlock.data.ReLockTiming
import com.example.seigenlock.data.SettingsRepository
import com.example.seigenlock.security.BiometricAvailability
import com.example.seigenlock.security.PinCryptoManager
import com.example.seigenlock.ui.components.SEIGEN_PIN_LENGTH
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds

enum class ChangeKeyStep {
    VERIFY_CURRENT,
    CREATE_NEW,
    CONFIRM_NEW,
    DONE
}

data class ChangeKeyUiState(
    val step: ChangeKeyStep = ChangeKeyStep.VERIFY_CURRENT,
    val enteredPin: String = "",
    val newPinDraft: String = "",
    val isBusy: Boolean = false,
    val isError: Boolean = false,
    val mismatchError: Boolean = false,
    val shakeTrigger: Int = 0
)

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val pinCryptoManager: PinCryptoManager,
    private val onRemoveFingerprintKey: () -> Unit = {},
    private val cryptoDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val stepDelayMs: Long = 120L
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppSettings()
    )

    private val _biometricAvailability = MutableStateFlow(BiometricAvailability.UNAVAILABLE)
    val biometricAvailability: StateFlow<BiometricAvailability> = _biometricAvailability.asStateFlow()

    private val _biometricMessage = MutableStateFlow<String?>(null)
    val biometricMessage: StateFlow<String?> = _biometricMessage.asStateFlow()

    private val _changeKeyState = MutableStateFlow(ChangeKeyUiState())
    val changeKeyState: StateFlow<ChangeKeyUiState> = _changeKeyState.asStateFlow()

    fun setBiometricAvailability(availability: BiometricAvailability) {
        _biometricAvailability.value = availability
    }

    fun setFingerprintLinked(linked: Boolean) {
        viewModelScope.launch {
            if (!linked) onRemoveFingerprintKey()
            settingsRepository.setCreatorFingerprintLinked(linked)
            _biometricMessage.value = null
        }
    }

    fun setBiometricMessage(message: String?) {
        _biometricMessage.value = message
    }

    fun setReLockTiming(timing: ReLockTiming) {
        viewModelScope.launch { settingsRepository.setReLockTiming(timing) }
    }

    fun setScrambleKeypad(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setScrambleKeypad(enabled) }
    }

    fun setHideInRecents(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setHideInRecents(enabled) }
    }

    fun setAppearanceMode(mode: AppearanceMode) {
        viewModelScope.launch { settingsRepository.setAppearanceMode(mode) }
    }

    fun resetChangeKeyFlow() {
        _changeKeyState.value = ChangeKeyUiState()
    }

    fun onChangeKeyDigit(digit: Int) {
        val current = _changeKeyState.value
        if (current.isBusy || current.enteredPin.length >= SEIGEN_PIN_LENGTH) return
        val next = current.enteredPin + digit
        _changeKeyState.update { it.copy(enteredPin = next, isError = false, mismatchError = false) }

        if (next.length == SEIGEN_PIN_LENGTH) {
            when (current.step) {
                ChangeKeyStep.VERIFY_CURRENT -> verifyCurrentPin(next)
                ChangeKeyStep.CREATE_NEW -> viewModelScope.launch {
                    _changeKeyState.update { it.copy(isBusy = true) }
                    if (stepDelayMs > 0) delay(stepDelayMs.milliseconds)
                    _changeKeyState.update {
                        it.copy(
                            step = ChangeKeyStep.CONFIRM_NEW,
                            newPinDraft = next,
                            enteredPin = "",
                            isBusy = false
                        )
                    }
                }
                ChangeKeyStep.CONFIRM_NEW -> confirmNewPin(next, current.newPinDraft)
                ChangeKeyStep.DONE -> Unit
            }
        }
    }

    fun onChangeKeyBackspace() {
        val current = _changeKeyState.value
        if (current.isBusy || current.enteredPin.isEmpty()) return
        _changeKeyState.update { it.copy(enteredPin = it.enteredPin.dropLast(1), isError = false) }
    }

    private fun verifyCurrentPin(pin: String) {
        viewModelScope.launch {
            _changeKeyState.update { it.copy(isBusy = true) }
            if (stepDelayMs > 0) delay(stepDelayMs.milliseconds)
            val stored = settingsRepository.settings.first().pinRecord
            val valid = withContext(cryptoDispatcher) { pinCryptoManager.verifyPin(pin, stored) }
            if (valid) {
                _changeKeyState.update {
                    it.copy(
                        step = ChangeKeyStep.CREATE_NEW,
                        enteredPin = "",
                        isBusy = false,
                        isError = false
                    )
                }
            } else {
                _changeKeyState.update {
                    it.copy(isError = true, mismatchError = false, shakeTrigger = it.shakeTrigger + 1)
                }
                if (stepDelayMs > 0) delay(360L.milliseconds)
                _changeKeyState.update { it.copy(enteredPin = "", isBusy = false) }
            }
        }
    }

    private fun confirmNewPin(pin: String, draft: String) {
        viewModelScope.launch {
            _changeKeyState.update { it.copy(isBusy = true) }
            if (stepDelayMs > 0) delay(stepDelayMs.milliseconds)
            if (pin == draft) {
                val record = withContext(cryptoDispatcher) { pinCryptoManager.hashPin(pin) }
                settingsRepository.savePinRecord(record)
                settingsRepository.clearLockoutState()
                _changeKeyState.update {
                    it.copy(
                        step = ChangeKeyStep.DONE,
                        enteredPin = "",
                        newPinDraft = "",
                        isBusy = false,
                        isError = false
                    )
                }
            } else {
                _changeKeyState.update {
                    it.copy(isError = true, mismatchError = true, shakeTrigger = it.shakeTrigger + 1)
                }
                if (stepDelayMs > 0) delay(360L.milliseconds)
                _changeKeyState.update { it.copy(enteredPin = "", isBusy = false) }
            }
        }
    }
}
