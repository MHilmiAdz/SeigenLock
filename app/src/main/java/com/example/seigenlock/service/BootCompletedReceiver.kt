package com.example.seigenlock.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.seigenlock.SeigenLockApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        val app = context.applicationContext as? SeigenLockApplication
        if (app == null) {
            pendingResult.finish()
            return
        }
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = app.container.settingsRepository.settings.first()
                AppLockMonitorService.syncServiceState(context.applicationContext, settings)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
