package com.example.seigenlock

import com.example.seigenlock.data.ReLockTiming
import com.example.seigenlock.data.SessionUnlockStore
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionUnlockStoreTest {
    @Test
    fun screenOffTiming_staysUnlockedUntilScreenOff() {
        var now = 1_000L
        val store = SessionUnlockStore(clock = { now })
        store.markUnlocked("com.example.photos")
        store.onPackageLeftForeground("com.example.photos")
        now += 600_000L
        assertTrue(store.isUnlocked("com.example.photos", ReLockTiming.SCREEN_OFF))

        store.onScreenOff()
        assertFalse(store.isUnlocked("com.example.photos", ReLockTiming.SCREEN_OFF))
    }

    @Test
    fun immediatelyTiming_relocksOnLeaveForeground() {
        val store = SessionUnlockStore(clock = { 1_000L })
        store.markUnlocked("com.example.photos")
        assertTrue(store.isUnlocked("com.example.photos", ReLockTiming.IMMEDIATELY))

        store.onPackageLeftForeground("com.example.photos")
        assertFalse(store.isUnlocked("com.example.photos", ReLockTiming.IMMEDIATELY))
    }

    @Test
    fun afterOneMinute_respectsGracePeriod() {
        var now = 10_000L
        val store = SessionUnlockStore(clock = { now })
        store.markUnlocked("com.example.photos")
        store.onPackageLeftForeground("com.example.photos")

        now += 59_999L
        assertTrue(store.isUnlocked("com.example.photos", ReLockTiming.AFTER_1_MIN))

        now += 1L
        assertFalse(store.isUnlocked("com.example.photos", ReLockTiming.AFTER_1_MIN))
    }

    @Test
    fun afterFiveMinutes_respectsGracePeriod() {
        var now = 10_000L
        val store = SessionUnlockStore(clock = { now })
        store.markUnlocked("com.example.photos")
        store.onPackageLeftForeground("com.example.photos")

        now += 299_999L
        assertTrue(store.isUnlocked("com.example.photos", ReLockTiming.AFTER_5_MIN))

        now += 1L
        assertFalse(store.isUnlocked("com.example.photos", ReLockTiming.AFTER_5_MIN))
    }
}
