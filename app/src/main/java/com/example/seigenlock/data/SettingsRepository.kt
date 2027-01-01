package com.example.seigenlock.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.seigenlock.security.LockoutState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.seigenDataStore: DataStore<Preferences> by preferencesDataStore(name = "seigenlock_prefs")

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun savePinRecord(pinRecord: String)
    suspend fun setOnboardingCompleted(completed: Boolean)
    suspend fun setCreatorFingerprintLinked(linked: Boolean)
    suspend fun setLockedPackages(packages: Set<String>)
    suspend fun togglePackageLocked(packageName: String)
    suspend fun addAppsToWatchlist(packages: Set<String>)
    suspend fun setPackagePaused(packageName: String, paused: Boolean)
    suspend fun removeAppsFromWatchlist(packages: Set<String>)
    suspend fun setReLockTiming(timing: ReLockTiming)
    suspend fun setScrambleKeypad(enabled: Boolean)
    suspend fun setHideInRecents(enabled: Boolean)
    suspend fun setAppearanceMode(mode: AppearanceMode)
    suspend fun updateLockoutState(state: LockoutState)
    suspend fun clearLockoutState()
}

class DataStoreSettingsRepository(
    context: Context
) : SettingsRepository {
    private val dataStore = context.applicationContext.seigenDataStore

    override val settings: Flow<AppSettings> = dataStore.data.map { prefs ->
        val locked = prefs[KEY_LOCKED_PACKAGES] ?: emptySet()
        // Backward compatibility: any previously locked app is always part of the watchlist.
        val watchlist = (prefs[KEY_WATCHLIST_PACKAGES] ?: emptySet()) + locked
        AppSettings(
            onboardingCompleted = prefs[KEY_ONBOARDING_COMPLETED] ?: false,
            pinRecord = prefs[KEY_PIN_RECORD],
            creatorFingerprintLinked = prefs[KEY_FP_LINKED] ?: false,
            watchlistPackages = watchlist,
            lockedPackages = locked,
            reLockTiming = prefs[KEY_RELOCK_TIMING]
                ?.let { runCatching { ReLockTiming.valueOf(it) }.getOrNull() }
                ?: ReLockTiming.SCREEN_OFF,
            scrambleKeypad = prefs[KEY_SCRAMBLE_KEYPAD] ?: false,
            hideInRecents = prefs[KEY_HIDE_IN_RECENTS] ?: true,
            appearanceMode = prefs[KEY_APPEARANCE_MODE]
                ?.let { runCatching { AppearanceMode.valueOf(it) }.getOrNull() }
                ?: AppearanceMode.DARK,
            failedAttempts = prefs[KEY_FAILED_ATTEMPTS] ?: 0,
            lockoutUntilElapsedMs = prefs[KEY_LOCKOUT_UNTIL_MS] ?: 0L
        )
    }

    override suspend fun savePinRecord(pinRecord: String) {
        dataStore.edit { it[KEY_PIN_RECORD] = pinRecord }
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { it[KEY_ONBOARDING_COMPLETED] = completed }
    }

    override suspend fun setCreatorFingerprintLinked(linked: Boolean) {
        dataStore.edit { it[KEY_FP_LINKED] = linked }
    }

    override suspend fun setLockedPackages(packages: Set<String>) {
        dataStore.edit { prefs ->
            prefs[KEY_LOCKED_PACKAGES] = packages
            prefs[KEY_WATCHLIST_PACKAGES] = (prefs[KEY_WATCHLIST_PACKAGES] ?: emptySet()) + packages
        }
    }

    override suspend fun togglePackageLocked(packageName: String) {
        dataStore.edit { prefs ->
            val current = prefs[KEY_LOCKED_PACKAGES]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(packageName)) {
                current.remove(packageName)
            }
            prefs[KEY_LOCKED_PACKAGES] = current
            prefs[KEY_WATCHLIST_PACKAGES] = (prefs[KEY_WATCHLIST_PACKAGES] ?: emptySet()) + packageName
        }
    }

    override suspend fun addAppsToWatchlist(packages: Set<String>) {
        if (packages.isEmpty()) return
        dataStore.edit { prefs ->
            val watchlist = (prefs[KEY_WATCHLIST_PACKAGES] ?: emptySet()) + packages
            val locked = (prefs[KEY_LOCKED_PACKAGES] ?: emptySet()) + packages
            prefs[KEY_WATCHLIST_PACKAGES] = watchlist
            prefs[KEY_LOCKED_PACKAGES] = locked
        }
    }

    override suspend fun setPackagePaused(packageName: String, paused: Boolean) {
        dataStore.edit { prefs ->
            val watchlist = (prefs[KEY_WATCHLIST_PACKAGES] ?: emptySet()) + packageName
            val locked = (prefs[KEY_LOCKED_PACKAGES] ?: emptySet()).toMutableSet()
            if (paused) {
                locked.remove(packageName)
            } else {
                locked.add(packageName)
            }
            prefs[KEY_WATCHLIST_PACKAGES] = watchlist
            prefs[KEY_LOCKED_PACKAGES] = locked
        }
    }

    override suspend fun removeAppsFromWatchlist(packages: Set<String>) {
        if (packages.isEmpty()) return
        dataStore.edit { prefs ->
            val currentLocked = prefs[KEY_LOCKED_PACKAGES] ?: emptySet()
            val currentWatchlist = (prefs[KEY_WATCHLIST_PACKAGES] ?: emptySet()) + currentLocked
            prefs[KEY_WATCHLIST_PACKAGES] = currentWatchlist - packages
            prefs[KEY_LOCKED_PACKAGES] = currentLocked - packages
        }
    }

    override suspend fun setReLockTiming(timing: ReLockTiming) {
        dataStore.edit { it[KEY_RELOCK_TIMING] = timing.name }
    }

    override suspend fun setScrambleKeypad(enabled: Boolean) {
        dataStore.edit { it[KEY_SCRAMBLE_KEYPAD] = enabled }
    }

    override suspend fun setHideInRecents(enabled: Boolean) {
        dataStore.edit { it[KEY_HIDE_IN_RECENTS] = enabled }
    }

    override suspend fun setAppearanceMode(mode: AppearanceMode) {
        dataStore.edit { it[KEY_APPEARANCE_MODE] = mode.name }
    }

    override suspend fun updateLockoutState(state: LockoutState) {
        dataStore.edit {
            it[KEY_FAILED_ATTEMPTS] = state.failedAttempts
            it[KEY_LOCKOUT_UNTIL_MS] = state.lockoutUntilElapsedMs
        }
    }

    override suspend fun clearLockoutState() {
        dataStore.edit {
            it[KEY_FAILED_ATTEMPTS] = 0
            it[KEY_LOCKOUT_UNTIL_MS] = 0L
        }
    }

    private companion object {
        val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val KEY_PIN_RECORD = stringPreferencesKey("pin_record")
        val KEY_FP_LINKED = booleanPreferencesKey("creator_fingerprint_linked")
        val KEY_WATCHLIST_PACKAGES = stringSetPreferencesKey("watchlist_packages")
        val KEY_LOCKED_PACKAGES = stringSetPreferencesKey("locked_packages")
        val KEY_RELOCK_TIMING = stringPreferencesKey("relock_timing")
        val KEY_SCRAMBLE_KEYPAD = booleanPreferencesKey("scramble_keypad")
        val KEY_HIDE_IN_RECENTS = booleanPreferencesKey("hide_in_recents")
        val KEY_APPEARANCE_MODE = stringPreferencesKey("appearance_mode")
        val KEY_FAILED_ATTEMPTS = intPreferencesKey("failed_attempts")
        val KEY_LOCKOUT_UNTIL_MS = longPreferencesKey("lockout_until_elapsed_ms")
    }
}
