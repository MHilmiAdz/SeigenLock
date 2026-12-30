package com.example.seigenlock.data

import android.os.SystemClock
import java.util.concurrent.ConcurrentHashMap

class SessionUnlockStore(
    private val clock: () -> Long = { SystemClock.elapsedRealtime() }
) {
    private data class Entry(
        val leftForegroundAtMs: Long? = null
    )

    private val entries = ConcurrentHashMap<String, Entry>()

    fun markUnlocked(packageKey: String) {
        entries[packageKey] = Entry(leftForegroundAtMs = null)
    }

    fun onPackageLeftForeground(packageKey: String) {
        val existing = entries[packageKey] ?: return
        if (existing.leftForegroundAtMs == null) {
            entries[packageKey] = existing.copy(leftForegroundAtMs = clock())
        }
    }

    fun onScreenOff() {
        entries.clear()
    }

    fun isUnlocked(packageKey: String, timing: ReLockTiming): Boolean {
        val entry = entries[packageKey] ?: return false
        val leftAt = entry.leftForegroundAtMs ?: return true
        val graceMs = timing.gracePeriodMs ?: return true
        if (graceMs <= 0L) {
            entries.remove(packageKey)
            return false
        }
        val elapsed = clock() - leftAt
        return if (elapsed in 0 until graceMs) {
            true
        } else {
            entries.remove(packageKey)
            false
        }
    }

    companion object {
        const val SELF_PACKAGE_KEY = "__seigenlock_self__"
    }
}
