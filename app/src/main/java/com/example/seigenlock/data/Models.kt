package com.example.seigenlock.data

enum class AppearanceMode {
    DARK,
    LIGHT,
    SYSTEM
}

enum class ReLockTiming(val gracePeriodMs: Long?) {
    SCREEN_OFF(null),
    IMMEDIATELY(0L),
    AFTER_1_MIN(60_000L),
    AFTER_5_MIN(300_000L)
}

data class AppSettings(
    val onboardingCompleted: Boolean = false,
    val pinRecord: String? = null,
    val creatorFingerprintLinked: Boolean = false,
    val watchlistPackages: Set<String> = emptySet(),
    val lockedPackages: Set<String> = emptySet(),
    val reLockTiming: ReLockTiming = ReLockTiming.SCREEN_OFF,
    val scrambleKeypad: Boolean = false,
    val hideInRecents: Boolean = true,
    val appearanceMode: AppearanceMode = AppearanceMode.DARK,
    val failedAttempts: Int = 0,
    val lockoutUntilElapsedMs: Long = 0L
)
