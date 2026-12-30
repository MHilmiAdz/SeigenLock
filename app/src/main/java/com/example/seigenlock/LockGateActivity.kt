package com.example.seigenlock

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.ViewModelProvider
import com.example.seigenlock.data.AppSettings
import com.example.seigenlock.data.AppearanceMode
import com.example.seigenlock.ui.screens.lockgate.LockGateContent
import com.example.seigenlock.ui.screens.lockgate.LockGateViewModel
import com.example.seigenlock.ui.theme.SeigenLockTheme

class LockGateActivity : AppCompatActivity() {

    private lateinit var viewModel: LockGateViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val targetPackage = intent.getStringExtra(EXTRA_TARGET_PACKAGE).orEmpty()
        val targetAppLabel = intent.getStringExtra(EXTRA_TARGET_APP_LABEL)
            ?.takeIf { it.isNotBlank() }
            ?: targetPackage

        val container = (application as SeigenLockApplication).container
        val factory = viewModelFactory {
            initializer {
                LockGateViewModel(
                    targetPackage = targetPackage,
                    targetAppLabel = targetAppLabel,
                    settingsRepository = container.settingsRepository,
                    pinCryptoManager = container.pinCryptoManager,
                    lockoutPolicy = container.lockoutPolicy,
                    sessionUnlockStore = container.sessionUnlockStore
                )
            }
        }
        viewModel = ViewModelProvider(this, factory)[LockGateViewModel::class.java]

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                navigateHomeAndFinish()
            }
        })

        setContent {
            val settings by container.settingsRepository.settings.collectAsStateWithLifecycle(
                initialValue = AppSettings()
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val isDark = when (settings.appearanceMode) {
                AppearanceMode.DARK -> true
                AppearanceMode.LIGHT -> false
                AppearanceMode.SYSTEM -> isSystemInDarkTheme()
            }

            LaunchedEffect(isDark) {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
            }

            val biometricManager = remember { container.biometricRecoveryManager }

            SeigenLockTheme(appearanceMode = settings.appearanceMode) {
                Box(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
                    LockGateContent(
                        uiState = uiState,
                        onDigitPress = viewModel::onDigitPress,
                        onBackspacePress = viewModel::onBackspacePress,
                        onForgotKeyClick = viewModel::openForgotKey,
                        onVerifyFingerprint = {
                            biometricManager.verifyCreatorFingerprint(
                                activity = this@LockGateActivity,
                                title = getString(R.string.biometric_verify_title),
                                subtitle = getString(R.string.biometric_verify_subtitle),
                                negativeButtonText = getString(R.string.biometric_cancel),
                                onSuccess = viewModel::onFingerprintVerified,
                                onKeyInvalidated = viewModel::onFingerprintInvalidated,
                                onError = viewModel::onFingerprintError
                            )
                        },
                        onBackFromForgotKey = viewModel::backFromForgotKey,
                        onUnlockComplete = { finish() }
                    )
                }
            }
        }
    }

    private fun navigateHomeAndFinish() {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(homeIntent)
        finish()
    }

    companion object {
        const val EXTRA_TARGET_PACKAGE = "extra_target_package"
        const val EXTRA_TARGET_APP_LABEL = "extra_target_app_label"

        fun createIntent(context: Context, packageName: String, appLabel: String): Intent {
            return Intent(context, LockGateActivity::class.java).apply {
                putExtra(EXTRA_TARGET_PACKAGE, packageName)
                putExtra(EXTRA_TARGET_APP_LABEL, appLabel)
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
                )
            }
        }
    }
}
