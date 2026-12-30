package com.example.seigenlock

import com.example.seigenlock.security.LockoutPolicy
import com.example.seigenlock.security.LockoutState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LockoutPolicyTest {
    private val policy = LockoutPolicy()

    @Test
    fun locksOutEveryThirdFailureForFiveSeconds() {
        var state = LockoutState()
        state = policy.recordFailure(state, nowElapsedMs = 1_000L)
        assertEquals(1, state.failedAttempts)
        assertFalse(policy.isLockedOut(state, 1_000L))

        state = policy.recordFailure(state, nowElapsedMs = 2_000L)
        assertEquals(2, state.failedAttempts)
        assertFalse(policy.isLockedOut(state, 2_000L))

        state = policy.recordFailure(state, nowElapsedMs = 3_000L)
        assertEquals(3, state.failedAttempts)
        assertEquals(8_000L, state.lockoutUntilElapsedMs)
        assertTrue(policy.isLockedOut(state, 3_000L))
        assertEquals(5, policy.remainingSeconds(state, 3_000L))
        assertEquals(4, policy.remainingSeconds(state, 4_001L))
        assertEquals(1, policy.remainingSeconds(state, 7_100L))
        assertEquals(0, policy.remainingSeconds(state, 8_000L))
        assertFalse(policy.isLockedOut(state, 8_000L))
    }

    @Test
    fun triggersAgainOnSixthFailure() {
        var state = LockoutState(failedAttempts = 5, lockoutUntilElapsedMs = 0L)
        state = policy.recordFailure(state, nowElapsedMs = 10_000L)
        assertEquals(6, state.failedAttempts)
        assertEquals(5, policy.remainingSeconds(state, 10_000L))
    }

    @Test
    fun handlesRebootStaleElapsedTimestamp() {
        val state = LockoutState(failedAttempts = 3, lockoutUntilElapsedMs = 999_000L)
        assertEquals(0, policy.remainingSeconds(state, nowElapsedMs = 1_000L))
    }
}
