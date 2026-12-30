package com.example.seigenlock

import android.app.Application
import android.content.Context
import com.example.seigenlock.data.DataStoreSettingsRepository
import com.example.seigenlock.data.InstalledAppsRepository
import com.example.seigenlock.data.PermissionChecker
import com.example.seigenlock.data.SessionUnlockStore
import com.example.seigenlock.data.SettingsRepository
import com.example.seigenlock.security.BiometricRecoveryManager
import com.example.seigenlock.security.LockoutPolicy
import com.example.seigenlock.security.PinCryptoManager

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val settingsRepository: SettingsRepository by lazy { DataStoreSettingsRepository(appContext) }
    val pinCryptoManager: PinCryptoManager by lazy { PinCryptoManager() }
    val lockoutPolicy: LockoutPolicy by lazy { LockoutPolicy() }
    val biometricRecoveryManager: BiometricRecoveryManager by lazy { BiometricRecoveryManager() }
    val permissionChecker: PermissionChecker by lazy { PermissionChecker() }
    val sessionUnlockStore: SessionUnlockStore by lazy { SessionUnlockStore() }
    val installedAppsRepository: InstalledAppsRepository by lazy { InstalledAppsRepository(appContext) }
}

class SeigenLockApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
