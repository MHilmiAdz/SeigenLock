package com.example.seigenlock.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

data class InstalledApp(
    val packageName: String,
    val label: String,
    val initials: String
)

interface AppCatalog {
    suspend fun getLaunchableApps(): List<InstalledApp>
    fun getAppIcon(packageName: String): Drawable?
    fun getAppLabel(packageName: String): String
}

class InstalledAppsRepository(
    context: Context
) : AppCatalog {
    private val appContext = context.applicationContext
    private val pm: PackageManager = appContext.packageManager
    private val iconCache = ConcurrentHashMap<String, Drawable>()

    override suspend fun getLaunchableApps(): List<InstalledApp> = withContext(Dispatchers.IO) {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

        val ownPackage = appContext.packageName
        val seen = HashSet<String>()
        val result = ArrayList<InstalledApp>(resolved.size)

        for (info in resolved) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (pkg == ownPackage || !seen.add(pkg)) continue
            val label = info.loadLabel(pm)?.toString()?.trim().takeUnless { it.isNullOrEmpty() } ?: pkg
            result.add(
                InstalledApp(
                    packageName = pkg,
                    label = label,
                    initials = computeInitials(label)
                )
            )
        }

        result.sortBy { it.label.lowercase() }
        result
    }

    override fun getAppIcon(packageName: String): Drawable? {
        iconCache[packageName]?.let { return it }
        return try {
            pm.getApplicationIcon(packageName).also { iconCache[packageName] = it }
        } catch (_: Exception) {
            null
        }
    }

    override fun getAppLabel(packageName: String): String {
        return try {
            val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(packageName, 0)
            }
            pm.getApplicationLabel(appInfo).toString()
        } catch (_: Exception) {
            packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }
        }
    }

    private fun computeInitials(label: String): String {
        val words = label.split(" ", "-", "_").filter { it.isNotBlank() }
        return when {
            words.size >= 2 -> "${words[0][0]}${words[1][0]}".uppercase()
            label.length >= 2 -> label.take(2).uppercase()
            label.isNotEmpty() -> label.uppercase()
            else -> "AP"
        }
    }
}
