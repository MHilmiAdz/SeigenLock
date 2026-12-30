package com.example.seigenlock.service

import android.app.ForegroundServiceStartNotAllowedException
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.seigenlock.LockGateActivity
import com.example.seigenlock.MainActivity
import com.example.seigenlock.R
import com.example.seigenlock.SeigenLockApplication
import com.example.seigenlock.data.AppSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

class AppLockMonitorService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var pollingJob: Job? = null
    private var screenReceiver: ScreenStateReceiver? = null
    private var latestSettings: AppSettings = AppSettings()
    private var lastForegroundPackage: String? = null
    private var lastGateLaunchMs: Long = 0L
    private var lastGatePackage: String? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()
        startForegroundSafe(0)

        val container = (application as SeigenLockApplication).container
        screenReceiver = ScreenStateReceiver(
            onScreenOff = {
                stopPolling()
                container.sessionUnlockStore.onScreenOff()
                lastForegroundPackage = null
            },
            onScreenOn = {
                startPollingIfInteractive()
            }
        )
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        ContextCompat.registerReceiver(this, screenReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)

        serviceScope.launch {
            container.settingsRepository.settings.collectLatest { settings ->
                latestSettings = settings
                if (!settings.onboardingCompleted || settings.lockedPackages.isEmpty()) {
                    stopPolling()
                    stopSelf()
                } else {
                    updateNotification(settings.lockedPackages.size)
                    startPollingIfInteractive()
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startPollingIfInteractive()
        return START_STICKY
    }

    override fun onDestroy() {
        stopPolling()
        screenReceiver?.let {
            runCatching { unregisterReceiver(it) }
            screenReceiver = null
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startPollingIfInteractive() {
        val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
        if (powerManager != null && !powerManager.isInteractive) return
        if (pollingJob?.isActive == true) return

        val container = (application as SeigenLockApplication).container
        val usageStats = getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return

        pollingJob = serviceScope.launch {
            while (isActive) {
                if (container.permissionChecker.hasUsageStatsAccess(this@AppLockMonitorService) &&
                    container.permissionChecker.hasOverlayPermission(this@AppLockMonitorService)
                ) {
                    val topPkg = queryForegroundPackage(usageStats)
                    if (topPkg != null && topPkg != packageName) {
                        val prev = lastForegroundPackage
                        if (prev != null && prev != topPkg) {
                            container.sessionUnlockStore.onPackageLeftForeground(prev)
                        }
                        lastForegroundPackage = topPkg

                        val settings = latestSettings
                        if (topPkg in settings.lockedPackages &&
                            !container.sessionUnlockStore.isUnlocked(topPkg, settings.reLockTiming)
                        ) {
                            val now = SystemClock.elapsedRealtime()
                            val debounced = topPkg == lastGatePackage && (now - lastGateLaunchMs) < GATE_DEBOUNCE_MS
                            if (!debounced) {
                                lastGatePackage = topPkg
                                lastGateLaunchMs = now
                                val label = container.installedAppsRepository.getAppLabel(topPkg)
                                startActivity(LockGateActivity.createIntent(this@AppLockMonitorService, topPkg, label))
                            }
                        }
                    }
                }
                delay(POLL_INTERVAL_MS.milliseconds)
            }
        }
    }

    private fun stopPolling() {
        pollingJob?.cancel()
        pollingJob = null
    }

    @Suppress("DEPRECATION")
    private fun queryForegroundPackage(usageStats: UsageStatsManager): String? {
        return try {
            val end = System.currentTimeMillis()
            val events = usageStats.queryEvents(end - QUERY_WINDOW_MS, end)
            val event = UsageEvents.Event()
            var latestPkg: String? = null
            var latestTs = 0L
            val targetType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                UsageEvents.Event.ACTIVITY_RESUMED
            } else {
                UsageEvents.Event.MOVE_TO_FOREGROUND
            }
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                if (event.eventType == targetType && event.timeStamp >= latestTs) {
                    latestTs = event.timeStamp
                    latestPkg = event.packageName
                }
            }
            latestPkg
        } catch (_: Exception) {
            null
        }
    }

    private fun startForegroundSafe(lockedCount: Int) {
        val notification = buildNotification(lockedCount)
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
    }

    private fun updateNotification(lockedCount: Int) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        nm.notify(NOTIFICATION_ID, buildNotification(lockedCount))
    }

    private fun buildNotification(lockedCount: Int): Notification {
        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_seigenlock)
            .setContentTitle(getString(R.string.monitor_notification_title))
            .setContentText(getString(R.string.monitor_notification_text, lockedCount))
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.monitor_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.monitor_channel_desc)
                setShowBadge(false)
            }
            nm.createNotificationChannel(channel)
        }
    }

    companion object {
        private const val CHANNEL_ID = "seigenlock_monitor"
        private const val NOTIFICATION_ID = 1001
        private const val POLL_INTERVAL_MS = 350L
        private const val QUERY_WINDOW_MS = 2_000L
        private const val GATE_DEBOUNCE_MS = 600L

        fun syncServiceState(context: Context, settings: AppSettings) {
            val app = context.applicationContext as? SeigenLockApplication ?: return
            val shouldRun = settings.onboardingCompleted &&
                settings.lockedPackages.isNotEmpty() &&
                app.container.permissionChecker.hasUsageStatsAccess(context) &&
                app.container.permissionChecker.hasOverlayPermission(context)

            val intent = Intent(context, AppLockMonitorService::class.java)
            if (shouldRun) {
                try {
                    ContextCompat.startForegroundService(context, intent)
                } catch (_: Exception) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        // Ignore ForegroundServiceStartNotAllowedException when started from background
                        runCatching { ForegroundServiceStartNotAllowedException::class.java }
                    }
                }
            } else {
                context.stopService(intent)
            }
        }
    }
}
