package com.example.seigenlock.ui.screens.lockgate

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.seigenlock.data.SessionUnlockStore
import com.example.seigenlock.data.SettingsRepository
import com.example.seigenlock.security.LockoutPolicy
import com.example.seigenlock.security.LockoutState
import com.example.seigenlock.security.PinCryptoManager
import com.example.seigenlock.ui.components.DEFAULT_KEYPAD_DIGITS
import com.example.seigenlock.ui.components.SEIGEN_PIN_LENGTH
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds

enum class LockGatePhase {
    PIN_INPUT,
    UNLOCK_SUCCESS,
    LOCKOUT_PAUSE,
    FORGOT_KEY,
    RESET_PIN_CREATE,
    RESET_PIN_CONFIRM
}

data class LockGateUiState(
    val targetPackage: String = "",
    val targetAppLabel: String = "",
    val phase: LockGatePhase = LockGatePhase.PIN_INPUT,
    val enteredPin: String = "",
    val resetPinDraft: String = "",
    val digitsOrder: List<Int> = DEFAULT_KEYPAD_DIGITS,
    val isValidating: Boolean = false,
    val isError: Boolean = false,
    val failedAttempts: Int = 0,
    val lockoutRemainingSeconds: Int = 0,
    val shakeTrigger: Int = 0,
    val creatorFingerprintLinked: Boolean = false,
    val forgotKeyMessage: String? = null,
    val fingerprintInvalidated: Boolean = false,
    val scrambleEnabled: Boolean = false
)

class LockGateViewModel(
    private val targetPackage: String,
    private val targetAppLabel: String,
    private val settingsRepository: SettingsRepository,
    private val pinCryptoManager: PinCryptoManager,
    private val lockoutPolicy: LockoutPolicy,
    private val sessionUnlockStore: SessionUnlockStore,
    private val elapsedClock: () -> Long = { SystemClock.elapsedRealtime() },
    private val cryptoDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val validationDelayMs: Long = 100L,
    private val shuffler: (List<Int>) -> List<Int> = { it.shuffled() }
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        LockGateUiState(targetPackage = targetPackage, targetAppLabel = targetAppLabel)
    )
    val uiState: StateFlow<LockGateUiState> = _uiState.asStateFlow()

    private var countdownJob: Job? = null

    init {
        viewModelScope.launch {
            val settings = settingsRepository.settings.first()
            val order = if (settings.scrambleKeypad) shuffler(DEFAULT_KEYPAD_DIGITS) else DEFAULT_KEYPAD_DIGITS
            val lockout = LockoutState(settings.failedAttempts, settings.lockoutUntilElapsedMs)
            val remaining = lockoutPolicy.remainingSeconds(lockout, elapsedClock())

            _uiState.update {
                it.copy(
                    digitsOrder = order,
                    scrambleEnabled = settings.scrambleKeypad,
                    creatorFingerprintLinked = settings.creatorFingerprintLinked,
                    failedAttempts = settings.failedAttempts,
                    lockoutRemainingSeconds = remaining,
                    phase = if (remaining > 0) LockGatePhase.LOCKOUT_PAUSE else LockGatePhase.PIN_INPUT,
                    isError = remaining > 0
                )
            }
            if (remaining > 0) {
                startLockoutCountdown(lockout)
            }
        }
    }

    fun onDigitPress(digit: Int) {
        val current = _uiState.value
        if (current.isValidating || current.enteredPin.length >= SEIGEN_PIN_LENGTH) return
        when (current.phase) {
            LockGatePhase.PIN_INPUT -> {
                val next = current.enteredPin + digit
                _uiState.update { it.copy(enteredPin = next, isError = false) }
                if (next.length == SEIGEN_PIN_LENGTH) {
                    validatePin(next)
                }
            }
            LockGatePhase.RESET_PIN_CREATE -> {
                val next = current.enteredPin + digit
                _uiState.update { it.copy(enteredPin = next, isError = false) }
                if (next.length == SEIGEN_PIN_LENGTH) {
                    viewModelScope.launch {
                        _uiState.update { it.copy(isValidating = true) }
                        if (validationDelayMs > 0) delay(validationDelayMs.milliseconds)
                        _uiState.update {
                            it.copy(
                                phase = LockGatePhase.RESET_PIN_CONFIRM,
                                resetPinDraft = next,
                                enteredPin = "",
                                isValidating = false
                            )
                        }
                    }
                }
            }
            LockGatePhase.RESET_PIN_CONFIRM -> {
                val next = current.enteredPin + digit
                _uiState.update { it.copy(enteredPin = next, isError = false) }
                if (next.length == SEIGEN_PIN_LENGTH) {
                    confirmResetPin(next, current.resetPinDraft)
                }
            }
            else -> Unit
        }
    }

    fun onBackspacePress() {
        val current = _uiState.value
        if (current.isValidating || current.enteredPin.isEmpty()) return
        if (current.phase == LockGatePhase.PIN_INPUT ||
            current.phase == LockGatePhase.RESET_PIN_CREATE ||
            current.phase == LockGatePhase.RESET_PIN_CONFIRM
        ) {
            _uiState.update { it.copy(enteredPin = it.enteredPin.dropLast(1), isError = false) }
        }
    }

    fun openForgotKey() {
        _uiState.update {
            it.copy(
                phase = LockGatePhase.FORGOT_KEY,
                forgotKeyMessage = null,
                fingerprintInvalidated = false
            )
        }
    }

    fun backFromForgotKey() {
        val hasLockout = _uiState.value.lockoutRemainingSeconds > 0
        _uiState.update {
            it.copy(
                phase = if (hasLockout) LockGatePhase.LOCKOUT_PAUSE else LockGatePhase.PIN_INPUT,
                enteredPin = if (hasLockout) it.enteredPin else "",
                isError = hasLockout,
                forgotKeyMessage = null
            )
        }
    }

    fun onFingerprintVerified() {
        countdownJob?.cancel()
        _uiState.update {
            it.copy(
                phase = LockGatePhase.RESET_PIN_CREATE,
                enteredPin = "",
                resetPinDraft = "",
                isError = false,
                isValidating = false,
                forgotKeyMessage = null
            )
        }
    }

    fun onFingerprintInvalidated() {
        viewModelScope.launch {
            settingsRepository.setCreatorFingerprintLinked(false)
            _uiState.update {
                it.copy(
                    creatorFingerprintLinked = false,
                    fingerprintInvalidated = true,
                    forgotKeyMessage = null
                )
            }
        }
    }

    fun onFingerprintError(message: String) {
        _uiState.update { it.copy(forgotKeyMessage = message) }
    }

    private fun validatePin(pin: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isValidating = true) }
            if (validationDelayMs > 0) delay(validationDelayMs.milliseconds)

            val settings = settingsRepository.settings.first()
            val valid = withContext(cryptoDispatcher) {
                pinCryptoManager.verifyPin(pin, settings.pinRecord)
            }

            if (valid) {
                countdownJob?.cancel()
                settingsRepository.clearLockoutState()
                sessionUnlockStore.markUnlocked(targetPackage)
                _uiState.update {
                    it.copy(
                        phase = LockGatePhase.UNLOCK_SUCCESS,
                        failedAttempts = 0,
                        lockoutRemainingSeconds = 0,
                        isValidating = false,
                        isError = false
                    )
                }
            } else {
                val updated = lockoutPolicy.recordFailure(
                    LockoutState(settings.failedAttempts, settings.lockoutUntilElapsedMs),
                    elapsedClock()
                )
                settingsRepository.updateLockoutState(updated)
                val remaining = lockoutPolicy.remainingSeconds(updated, elapsedClock())
                val nextOrder = if (settings.scrambleKeypad) {
                    shuffler(DEFAULT_KEYPAD_DIGITS)
                } else {
                    DEFAULT_KEYPAD_DIGITS
                }

                if (remaining > 0) {
                    _uiState.update {
                        it.copy(
                            phase = LockGatePhase.LOCKOUT_PAUSE,
                            failedAttempts = updated.failedAttempts,
                            lockoutRemainingSeconds = remaining,
                            isError = true,
                            isValidating = false,
                            shakeTrigger = it.shakeTrigger + 1,
                            digitsOrder = nextOrder
                        )
                    }
                    startLockoutCountdown(updated)
                } else {
                    _uiState.update {
                        it.copy(
                            failedAttempts = updated.failedAttempts,
                            isError = true,
                            shakeTrigger = it.shakeTrigger + 1
                        )
                    }
                    if (validationDelayMs > 0) delay(320L.milliseconds)
                    _uiState.update {
                        it.copy(
                            enteredPin = "",
                            isValidating = false,
                            digitsOrder = nextOrder
                        )
                    }
                }
            }
        }
    }

    private fun confirmResetPin(pin: String, draft: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isValidating = true) }
            if (validationDelayMs > 0) delay(validationDelayMs.milliseconds)
            if (pin == draft) {
                val record = withContext(cryptoDispatcher) { pinCryptoManager.hashPin(pin) }
                settingsRepository.savePinRecord(record)
                settingsRepository.clearLockoutState()
                sessionUnlockStore.markUnlocked(targetPackage)
                _uiState.update {
                    it.copy(
                        phase = LockGatePhase.UNLOCK_SUCCESS,
                        enteredPin = "",
                        resetPinDraft = "",
                        failedAttempts = 0,
                        lockoutRemainingSeconds = 0,
                        isValidating = false,
                        isError = false
                    )
                }
            } else {
                _uiState.update {
                    it.copy(isError = true, shakeTrigger = it.shakeTrigger + 1)
                }
                if (validationDelayMs > 0) delay(340L.milliseconds)
                _uiState.update { it.copy(enteredPin = "", isValidating = false) }
            }
        }
    }

    private fun startLockoutCountdown(lockout: LockoutState) {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            while (true) {
                val remaining = lockoutPolicy.remainingSeconds(lockout, elapsedClock())
                if (remaining <= 0) {
                    val scramble = _uiState.value.scrambleEnabled
                    _uiState.update {
                        val returnToInput = it.phase == LockGatePhase.LOCKOUT_PAUSE
                        it.copy(
                            lockoutRemainingSeconds = 0,
                            phase = if (returnToInput) LockGatePhase.PIN_INPUT else it.phase,
                            enteredPin = if (returnToInput) "" else it.enteredPin,
                            isError = !returnToInput && it.isError,
                            digitsOrder = if (scramble) shuffler(DEFAULT_KEYPAD_DIGITS) else DEFAULT_KEYPAD_DIGITS
                        )
                    }
                    break
                }
                _uiState.update { it.copy(lockoutRemainingSeconds = remaining) }
                delay(200L.milliseconds)
            }
        }
    }
}
