package com.example.seigenlock

import android.Manifest
import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.seigenlock.data.AppSettings
import com.example.seigenlock.data.AppearanceMode
import com.example.seigenlock.data.SessionUnlockStore
import com.example.seigenlock.service.AppLockMonitorService
import com.example.seigenlock.ui.screens.apps.AddAppsScreen
import com.example.seigenlock.ui.screens.apps.AppListViewModel
import com.example.seigenlock.ui.screens.apps.ProtectedAppsScreen
import com.example.seigenlock.ui.screens.lockgate.LockGateContent
import com.example.seigenlock.ui.screens.lockgate.LockGateViewModel
import com.example.seigenlock.ui.screens.onboarding.ConfirmKeyScreen
import com.example.seigenlock.ui.screens.onboarding.CreateKeyScreen
import com.example.seigenlock.ui.screens.onboarding.OnboardingStep
import com.example.seigenlock.ui.screens.onboarding.OnboardingViewModel
import com.example.seigenlock.ui.screens.onboarding.RecoveryAccessScreen
import com.example.seigenlock.ui.screens.onboarding.WelcomeScreen
import com.example.seigenlock.ui.screens.settings.ChangeKeyScreen
import com.example.seigenlock.ui.screens.settings.ChangeKeyStep
import com.example.seigenlock.ui.screens.settings.SettingsScreen
import com.example.seigenlock.ui.screens.settings.SettingsViewModel
import com.example.seigenlock.ui.theme.SeigenLockTheme
import com.example.seigenlock.ui.theme.SeigenMotion
import com.example.seigenlock.ui.theme.SeigenTheme
import kotlinx.coroutines.flow.first

private object Routes {
    const val WELCOME = "welcome"
    const val CREATE_KEY = "create_key"
    const val CONFIRM_KEY = "confirm_key"
    const val RECOVERY_ACCESS = "recovery_access"
    const val PROTECTED_APPS = "protected_apps"
    const val ADD_APPS = "add_apps"
    const val SETTINGS = "settings"
    const val CHANGE_KEY = "change_key"
}

class MainActivity : AppCompatActivity() {

    private lateinit var container: AppContainer
    private var hasPromptedNotifications = false
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    private var resumeTick by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        container = (application as SeigenLockApplication).container

        setContent {
            var initialLoaded by remember { mutableStateOf(false) }
            var initialSettings by remember { mutableStateOf(AppSettings()) }

            LaunchedEffect(Unit) {
                initialSettings = container.settingsRepository.settings.first()
                initialLoaded = true
            }

            if (!initialLoaded) {
                SeigenLockTheme(appearanceMode = AppearanceMode.DARK) {
                    Surface(modifier = Modifier.fillMaxSize(), color = SeigenTheme.colors.surface) {}
                }
                return@setContent
            }

            val settings by container.settingsRepository.settings.collectAsStateWithLifecycle(
                initialValue = initialSettings
            )

            val isDark = when (settings.appearanceMode) {
                AppearanceMode.DARK -> true
                AppearanceMode.LIGHT -> false
                AppearanceMode.SYSTEM -> isSystemInDarkTheme()
            }

            val selfLocked = remember(settings.onboardingCompleted, settings.reLockTiming, resumeTick) {
                settings.onboardingCompleted &&
                    !container.sessionUnlockStore.isUnlocked(
                        SessionUnlockStore.SELF_PACKAGE_KEY,
                        settings.reLockTiming
                    )
            }

            LaunchedEffect(isDark) {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
            }

            LaunchedEffect(settings.hideInRecents, selfLocked) {
                val shouldSecure = settings.hideInRecents || selfLocked
                if (shouldSecure) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
                val am = getSystemService(ACTIVITY_SERVICE) as? ActivityManager
                am?.appTasks?.forEach { task ->
                    try {
                        task.setExcludeFromRecents(settings.hideInRecents)
                    } catch (_: Exception) {
                    }
                }
            }

            LaunchedEffect(settings) {
                AppLockMonitorService.syncServiceState(this@MainActivity, settings)
            }

            SeigenLockTheme(appearanceMode = settings.appearanceMode) {
                val reducedMotion = SeigenTheme.reducedMotion
                Surface(modifier = Modifier.fillMaxSize(), color = SeigenTheme.colors.surface) {
                    Box(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
                        AnimatedContent(
                            targetState = selfLocked,
                            transitionSpec = {
                                if (!targetState) {
                                    (SeigenMotion.vaultUnlockRevealEnter(reducedMotion) togetherWith
                                        SeigenMotion.vaultUnlockRevealExit(reducedMotion)).apply {
                                        targetContentZIndex = 0f
                                    }
                                } else {
                                    (SeigenMotion.vaultSealEnter(reducedMotion) togetherWith
                                        ExitTransition.None).apply {
                                        targetContentZIndex = 1f
                                    }
                                }
                            },
                            label = "self_lock_reveal"
                        ) { locked ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(SeigenTheme.colors.surface)
                            ) {
                                if (locked) {
                                    SelfLockGate(
                                        activity = this@MainActivity,
                                        container = container,
                                        onUnlocked = { resumeTick++ }
                                    )
                                } else {
                                    SeigenNavHost(
                                        activity = this@MainActivity,
                                        container = container,
                                        initialOnboardingDone = settings.onboardingCompleted,
                                        resumeTick = resumeTick,
                                        onRequestNotifications = {
                                            if (!hasPromptedNotifications &&
                                                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                                !container.permissionChecker.hasNotificationPermission(this@MainActivity)
                                            ) {
                                                hasPromptedNotifications = true
                                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        resumeTick++
    }

    override fun onStop() {
        container.sessionUnlockStore.onPackageLeftForeground(SessionUnlockStore.SELF_PACKAGE_KEY)
        super.onStop()
    }
}

@Composable
private fun SelfLockGate(
    activity: AppCompatActivity,
    container: AppContainer,
    onUnlocked: () -> Unit
) {
    val gateViewModel: LockGateViewModel = viewModel(
        key = "self_lock_gate_${System.identityHashCode(activity)}",
        factory = viewModelFactory {
            initializer {
                LockGateViewModel(
                    targetPackage = SessionUnlockStore.SELF_PACKAGE_KEY,
                    targetAppLabel = activity.getString(R.string.app_name),
                    settingsRepository = container.settingsRepository,
                    pinCryptoManager = container.pinCryptoManager,
                    lockoutPolicy = container.lockoutPolicy,
                    sessionUnlockStore = container.sessionUnlockStore
                )
            }
        }
    )
    val uiState by gateViewModel.uiState.collectAsStateWithLifecycle()

    LockGateContent(
        uiState = uiState,
        onDigitPress = gateViewModel::onDigitPress,
        onBackspacePress = gateViewModel::onBackspacePress,
        onForgotKeyClick = gateViewModel::openForgotKey,
        onVerifyFingerprint = {
            container.biometricRecoveryManager.verifyCreatorFingerprint(
                activity = activity,
                title = activity.getString(R.string.biometric_verify_title),
                subtitle = activity.getString(R.string.biometric_verify_subtitle),
                negativeButtonText = activity.getString(R.string.biometric_cancel),
                onSuccess = gateViewModel::onFingerprintVerified,
                onKeyInvalidated = gateViewModel::onFingerprintInvalidated,
                onError = gateViewModel::onFingerprintError
            )
        },
        onBackFromForgotKey = gateViewModel::backFromForgotKey,
        onUnlockComplete = onUnlocked
    )
}

@Composable
private fun SeigenNavHost(
    activity: AppCompatActivity,
    container: AppContainer,
    initialOnboardingDone: Boolean,
    resumeTick: Int,
    onRequestNotifications: () -> Unit
) {
    val navController = rememberNavController()
    val reducedMotion = SeigenTheme.reducedMotion
    val startRoute = remember(initialOnboardingDone) {
        if (initialOnboardingDone) Routes.PROTECTED_APPS else Routes.WELCOME
    }

    val onboardingVm: OnboardingViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                OnboardingViewModel(
                    settingsRepository = container.settingsRepository,
                    pinCryptoManager = container.pinCryptoManager,
                    sessionUnlockStore = container.sessionUnlockStore
                )
            }
        }
    )

    val appListVm: AppListViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                AppListViewModel(
                    appCatalog = container.installedAppsRepository,
                    settingsRepository = container.settingsRepository
                )
            }
        }
    )

    val settingsVm: SettingsViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                SettingsViewModel(
                    settingsRepository = container.settingsRepository,
                    pinCryptoManager = container.pinCryptoManager,
                    onRemoveFingerprintKey = container.biometricRecoveryManager::removeCreatorFingerprintKey
                )
            }
        }
    )

    val lifecycleOwner = LocalLifecycleOwner.current
    fun refreshEnv() {
        val bio = container.biometricRecoveryManager.checkAvailability(activity)
        val usage = container.permissionChecker.hasUsageStatsAccess(activity)
        val overlay = container.permissionChecker.hasOverlayPermission(activity)
        onboardingVm.updateEnvironment(bio, usage, overlay)
        appListVm.updatePermissions(usage, overlay)
        settingsVm.setBiometricAvailability(bio)
    }

    LaunchedEffect(resumeTick) { refreshEnv() }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshEnv()
                appListVm.refreshApps()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    NavHost(
        navController = navController,
        startDestination = startRoute,
        enterTransition = { SeigenMotion.slideForwardEnter(reducedMotion) },
        exitTransition = { SeigenMotion.slideForwardExit(reducedMotion) },
        popEnterTransition = { SeigenMotion.slideBackEnter(reducedMotion) },
        popExitTransition = { SeigenMotion.slideBackExit(reducedMotion) }
    ) {
        composable(Routes.WELCOME) {
            OpaqueScreenContainer {
                WelcomeScreen(
                    onGetStarted = {
                        onboardingVm.startSetup()
                        navController.navigate(Routes.CREATE_KEY)
                    }
                )
            }
        }

        composable(Routes.CREATE_KEY) {
            OpaqueScreenContainer {
                val state by onboardingVm.uiState.collectAsStateWithLifecycle()
                LaunchedEffect(state.step) {
                    if (state.step == OnboardingStep.CONFIRM_KEY) {
                        navController.navigate(Routes.CONFIRM_KEY)
                    }
                }
                CreateKeyScreen(
                    uiState = state,
                    onDigitPress = onboardingVm::onCreateDigit,
                    onBackspacePress = onboardingVm::onCreateBackspace
                )
            }
        }

        composable(Routes.CONFIRM_KEY) {
            OpaqueScreenContainer {
                val state by onboardingVm.uiState.collectAsStateWithLifecycle()
                LaunchedEffect(state.step) {
                    if (state.step == OnboardingStep.RECOVERY_ACCESS) {
                        navController.navigate(Routes.RECOVERY_ACCESS) {
                            popUpTo(Routes.WELCOME) { inclusive = true }
                        }
                    }
                }
                ConfirmKeyScreen(
                    uiState = state,
                    onDigitPress = onboardingVm::onConfirmDigit,
                    onBackspacePress = onboardingVm::onConfirmBackspace,
                    onBackClick = {
                        onboardingVm.backToCreateKey()
                        navController.popBackStack()
                    }
                )
            }
        }

        composable(
            route = Routes.RECOVERY_ACCESS,
            exitTransition = {
                if (targetState.destination.route == Routes.PROTECTED_APPS) {
                    SeigenMotion.vaultUnlockRevealExit(reducedMotion)
                } else {
                    SeigenMotion.slideForwardExit(reducedMotion)
                }
            }
        ) {
            OpaqueScreenContainer {
                val state by onboardingVm.uiState.collectAsStateWithLifecycle()
                LaunchedEffect(state.step) {
                    if (state.step == OnboardingStep.COMPLETED) {
                        navController.navigate(Routes.PROTECTED_APPS) {
                            popUpTo(Routes.RECOVERY_ACCESS) { inclusive = true }
                        }
                    }
                }
                RecoveryAccessScreen(
                    uiState = state,
                    onLinkFingerprint = {
                        container.biometricRecoveryManager.enrollCreatorFingerprint(
                            activity = activity,
                            title = activity.getString(R.string.biometric_enroll_title),
                            subtitle = activity.getString(R.string.biometric_enroll_subtitle),
                            negativeButtonText = activity.getString(R.string.biometric_cancel),
                            onSuccess = onboardingVm::onFingerprintLinked,
                            onError = onboardingVm::onFingerprintError
                        )
                    },
                    onRequestUsageAccess = {
                        try {
                            activity.startActivity(container.permissionChecker.usageAccessSettingsIntent())
                        } catch (_: Exception) {
                        }
                    },
                    onRequestOverlayPermission = {
                        try {
                            activity.startActivity(container.permissionChecker.overlaySettingsIntent(activity))
                        } catch (_: Exception) {
                        }
                    },
                    onContinue = onboardingVm::completeOnboarding
                )
            }
        }

        composable(
            route = Routes.PROTECTED_APPS,
            enterTransition = {
                if (initialState.destination.route == Routes.RECOVERY_ACCESS) {
                    SeigenMotion.vaultUnlockRevealEnter(reducedMotion)
                } else {
                    SeigenMotion.slideForwardEnter(reducedMotion)
                }
            },
            exitTransition = {
                if (targetState.destination.route == Routes.ADD_APPS) {
                    SeigenMotion.modalBackdropExit(reducedMotion)
                } else {
                    SeigenMotion.slideForwardExit(reducedMotion)
                }
            },
            popEnterTransition = {
                if (initialState.destination.route == Routes.ADD_APPS) {
                    SeigenMotion.modalBackdropEnter(reducedMotion)
                } else {
                    SeigenMotion.slideBackEnter(reducedMotion)
                }
            }
        ) {
            OpaqueScreenContainer {
                val state by appListVm.uiState.collectAsStateWithLifecycle()
                ProtectedAppsScreen(
                    uiState = state,
                    loadIcon = container.installedAppsRepository::getAppIcon,
                    onSetAppPaused = appListVm::setAppPaused,
                    onAddAppsClick = {
                        appListVm.beginAddApps()
                        navController.navigate(Routes.ADD_APPS)
                    },
                    onEnterEditMode = appListVm::enterEditMode,
                    onExitEditMode = appListVm::exitEditMode,
                    onToggleEditSelection = appListVm::toggleEditSelection,
                    onToggleSelectAll = appListVm::toggleSelectAllForEdit,
                    onConfirmRemoveSelected = appListVm::removeSelectedFromWatchlist,
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                    onFixPermissions = {
                        val checker = container.permissionChecker
                        val intent = if (!checker.hasUsageStatsAccess(activity)) {
                            checker.usageAccessSettingsIntent()
                        } else {
                            checker.overlaySettingsIntent(activity)
                        }
                        try {
                            activity.startActivity(intent)
                        } catch (_: Exception) {
                        }
                    }
                )
            }
        }

        composable(
            route = Routes.ADD_APPS,
            enterTransition = { SeigenMotion.modalSheetEnter(reducedMotion) },
            popExitTransition = { SeigenMotion.modalSheetExit(reducedMotion) }
        ) {
            OpaqueScreenContainer {
                val state by appListVm.uiState.collectAsStateWithLifecycle()
                AddAppsScreen(
                    uiState = state,
                    loadIcon = container.installedAppsRepository::getAppIcon,
                    onSearchChange = appListVm::onAddSearchQueryChange,
                    onToggleSelect = appListVm::toggleAddSelection,
                    onBackClick = { navController.popBackStack() },
                    onAddSelectedClick = {
                        if (appListVm.commitAddApps()) {
                            onRequestNotifications()
                        }
                        navController.popBackStack()
                    }
                )
            }
        }

        composable(Routes.SETTINGS) {
            OpaqueScreenContainer {
                val settings by settingsVm.settings.collectAsStateWithLifecycle()
                val bioAvail by settingsVm.biometricAvailability.collectAsStateWithLifecycle()
                val bioMsg by settingsVm.biometricMessage.collectAsStateWithLifecycle()
                SettingsScreen(
                    settings = settings,
                    biometricAvailability = bioAvail,
                    biometricMessage = bioMsg,
                    onBackToApps = { navController.popBackStack() },
                    onChangeKeyClick = {
                        settingsVm.resetChangeKeyFlow()
                        navController.navigate(Routes.CHANGE_KEY)
                    },
                    onLinkFingerprint = {
                        container.biometricRecoveryManager.enrollCreatorFingerprint(
                            activity = activity,
                            title = activity.getString(R.string.biometric_enroll_title),
                            subtitle = activity.getString(R.string.biometric_enroll_subtitle),
                            negativeButtonText = activity.getString(R.string.biometric_cancel),
                            onSuccess = { settingsVm.setFingerprintLinked(true) },
                            onError = settingsVm::setBiometricMessage
                        )
                    },
                    onUnlinkFingerprint = { settingsVm.setFingerprintLinked(false) },
                    onSelectReLockTiming = settingsVm::setReLockTiming,
                    onToggleScrambleKeypad = settingsVm::setScrambleKeypad,
                    onToggleHideInRecents = settingsVm::setHideInRecents,
                    onSelectAppearanceMode = settingsVm::setAppearanceMode
                )
            }
        }

        composable(Routes.CHANGE_KEY) {
            OpaqueScreenContainer {
                val state by settingsVm.changeKeyState.collectAsStateWithLifecycle()
                LaunchedEffect(state.step) {
                    if (state.step == ChangeKeyStep.DONE) {
                        navController.popBackStack()
                    }
                }
                ChangeKeyScreen(
                    uiState = state,
                    onDigitPress = settingsVm::onChangeKeyDigit,
                    onBackspacePress = settingsVm::onChangeKeyBackspace,
                    onBackClick = { navController.popBackStack() }
                )
            }
        }
    }
}

@Composable
private fun OpaqueScreenContainer(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SeigenTheme.colors.surface)
    ) {
        content()
    }
}
