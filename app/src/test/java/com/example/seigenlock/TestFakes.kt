package com.example.seigenlock

import com.example.seigenlock.data.AppSettings
import com.example.seigenlock.data.AppearanceMode
import com.example.seigenlock.data.ReLockTiming
import com.example.seigenlock.data.SettingsRepository
import com.example.seigenlock.security.LockoutState
import com.example.seigenlock.security.PinKeyCipher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class FakePinKeyCipher : PinKeyCipher {
    override fun encrypt(plaintext: ByteArray): ByteArray {
        return ByteArray(plaintext.size) { idx -> (plaintext[idx].toInt() xor 0x5A).toByte() }
    }

    override fun decrypt(ciphertext: ByteArray): ByteArray {
        return ByteArray(ciphertext.size) { idx -> (ciphertext[idx].toInt() xor 0x5A).toByte() }
    }
}

class FakeSettingsRepository(
    initial: AppSettings = AppSettings()
) : SettingsRepository {
    private val state = MutableStateFlow(
        initial.copy(watchlistPackages = initial.watchlistPackages + initial.lockedPackages)
    )
    override val settings: Flow<AppSettings> = state.asStateFlow()

    val current: AppSettings get() = state.value

    override suspend fun savePinRecord(pinRecord: String) {
        state.update { it.copy(pinRecord = pinRecord) }
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        state.update { it.copy(onboardingCompleted = completed) }
    }

    override suspend fun setCreatorFingerprintLinked(linked: Boolean) {
        state.update { it.copy(creatorFingerprintLinked = linked) }
    }

    override suspend fun setLockedPackages(packages: Set<String>) {
        state.update {
            it.copy(
                lockedPackages = packages,
                watchlistPackages = it.watchlistPackages + packages
            )
        }
    }

    override suspend fun togglePackageLocked(packageName: String) {
        state.update {
            val next = it.lockedPackages.toMutableSet()
            if (!next.add(packageName)) next.remove(packageName)
            it.copy(
                lockedPackages = next,
                watchlistPackages = it.watchlistPackages + packageName
            )
        }
    }

    override suspend fun addAppsToWatchlist(packages: Set<String>) {
        if (packages.isEmpty()) return
        state.update {
            it.copy(
                watchlistPackages = it.watchlistPackages + packages,
                lockedPackages = it.lockedPackages + packages
            )
        }
    }

    override suspend fun setPackagePaused(packageName: String, paused: Boolean) {
        state.update {
            val nextLocked = it.lockedPackages.toMutableSet()
            if (paused) nextLocked.remove(packageName) else nextLocked.add(packageName)
            it.copy(
                watchlistPackages = it.watchlistPackages + packageName,
                lockedPackages = nextLocked
            )
        }
    }

    override suspend fun removeAppsFromWatchlist(packages: Set<String>) {
        if (packages.isEmpty()) return
        state.update {
            it.copy(
                watchlistPackages = it.watchlistPackages - packages,
                lockedPackages = it.lockedPackages - packages
            )
        }
    }

    override suspend fun setReLockTiming(timing: ReLockTiming) {
        state.update { it.copy(reLockTiming = timing) }
    }

    override suspend fun setScrambleKeypad(enabled: Boolean) {
        state.update { it.copy(scrambleKeypad = enabled) }
    }

    override suspend fun setHideInRecents(enabled: Boolean) {
        state.update { it.copy(hideInRecents = enabled) }
    }

    override suspend fun setAppearanceMode(mode: AppearanceMode) {
        state.update { it.copy(appearanceMode = mode) }
    }

    override suspend fun updateLockoutState(state: LockoutState) {
        this.state.update {
            it.copy(
                failedAttempts = state.failedAttempts,
                lockoutUntilElapsedMs = state.lockoutUntilElapsedMs
            )
        }
    }

    override suspend fun clearLockoutState() {
        state.update { it.copy(failedAttempts = 0, lockoutUntilElapsedMs = 0L) }
    }
}
