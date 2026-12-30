package com.example.seigenlock.security

import kotlin.math.ceil

data class LockoutState(
    val failedAttempts: Int = 0,
    val lockoutUntilElapsedMs: Long = 0L
)

class LockoutPolicy(
    private val attemptsPerLockout: Int = ATTEMPTS_PER_LOCKOUT,
    private val lockoutDurationMs: Long = LOCKOUT_DURATION_MS
) {
    fun recordFailure(state: LockoutState, nowElapsedMs: Long): LockoutState {
        val newAttempts = state.failedAttempts + 1
        val newLockoutUntil = if (newAttempts % attemptsPerLockout == 0) {
            nowElapsedMs + lockoutDurationMs
        } else {
            0L
        }
        return LockoutState(
            failedAttempts = newAttempts,
            lockoutUntilElapsedMs = newLockoutUntil
        )
    }

    fun remainingSeconds(state: LockoutState, nowElapsedMs: Long): Int {
        val until = state.lockoutUntilElapsedMs
        if (until <= 0L) return 0
        // If elapsedRealtime reset after reboot, treat stale future timestamp as expired.
        if (until > nowElapsedMs + lockoutDurationMs) return 0
        val remainingMs = until - nowElapsedMs
        if (remainingMs <= 0L) return 0
        val maxSeconds = ceil(lockoutDurationMs / 1000.0).toInt()
        return ceil(remainingMs / 1000.0).toInt().coerceIn(1, maxSeconds)
    }

    fun isLockedOut(state: LockoutState, nowElapsedMs: Long): Boolean {
        return remainingSeconds(state, nowElapsedMs) > 0
    }

    companion object {
        const val ATTEMPTS_PER_LOCKOUT = 3
        const val LOCKOUT_DURATION_MS = 5_000L
    }
}
