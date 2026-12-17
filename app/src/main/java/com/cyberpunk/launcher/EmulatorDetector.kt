package com.cyberpunk.launcher

import android.content.Context

data class EmulatorInfo(val packageName: String, val activityName: String, val displayName: String)

object EmulatorDetector {

    val MACHLATOR_PACKAGES = listOf(
        "com.K1rAQu.Machlator",
        "com.ludashi.benchmark",
        "com.tencent.ig"
    )

    fun findMachlator(context: Context): EmulatorInfo? {
        val pm = context.packageManager
        for (pkg in MACHLATOR_PACKAGES) {
            if (!isInstalled(context, pkg)) continue
            val launch = pm.getLaunchIntentForPackage(pkg) ?: continue
            val activity = launch.component?.className ?: continue
            val label = try {
                pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
            } catch (_: Exception) {
                "Machlator"
            }
            return EmulatorInfo(pkg, activity, label)
        }
        return fuzzyFindMachlator(context)
    }

    fun fuzzyFindMachlator(context: Context): EmulatorInfo? {
        return try {
            val pm = context.packageManager
            for (app in pm.getInstalledApplications(0)) {
                val label = pm.getApplicationLabel(app).toString()
                if (!label.contains("machlator", ignoreCase = true)) continue
                val launch = pm.getLaunchIntentForPackage(app.packageName) ?: continue
                val activity = launch.component?.className ?: continue
                return EmulatorInfo(app.packageName, activity, label)
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    fun isInstalled(context: Context, packageName: String): Boolean = try {
        context.packageManager.getPackageInfo(packageName, 0)
        true
    } catch (_: Exception) {
        false
    }
}
