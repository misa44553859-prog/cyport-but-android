package com.cyberpunk.launcher

import android.content.Context
import android.content.Intent
import android.net.Uri

data class EmulatorInfo(val packageName: String, val activityName: String, val displayName: String)

object EmulatorDetector {

    val KNOWN = listOf(
        EmulatorInfo("com.bruteforce.winlator", "com.winlator.MainActivity", "Winlator"),
        EmulatorInfo("com.bruteforce.winlator.mod", "com.winlator.MainActivity", "Winlator (Mod)"),
        EmulatorInfo("com.winlator.cmod", "com.winlator.MainActivity", "Winlator Cmod"),
        EmulatorInfo("com.winlator.lite", "com.winlator.MainActivity", "Winlator Lite"),
        EmulatorInfo("net.kctor.reid.winlator", "com.winlator.MainActivity", "Winlator (Fork)"),
        EmulatorInfo("com.mobozub.winlator", "com.winlator.MainActivity", "Winlator (Fork)")
    )

    fun installed(context: Context): List<EmulatorInfo> =
        KNOWN.filter { isInstalled(context, it.packageName) }

    fun isInstalled(context: Context, packageName: String): Boolean = try {
        context.packageManager.getPackageInfo(packageName, 0)
        true
    } catch (_: Exception) {
        false
    }

    fun fuzzyFind(context: Context): EmulatorInfo? {
        return try {
            val pm = context.packageManager
            for (app in pm.getInstalledApplications(0)) {
                val label = pm.getApplicationLabel(app).toString()
                val matches = label.contains("winlator", ignoreCase = true) ||
                    app.packageName.contains("winlator", ignoreCase = true)
                if (!matches) continue
                val launch = pm.getLaunchIntentForPackage(app.packageName) ?: continue
                val activity = launch.component?.className ?: continue
                return EmulatorInfo(app.packageName, activity, label)
            }
            null
        } catch (_: Exception) {
            null
        }
    }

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

    fun openPlayStore(context: Context, packageName: String) {
        val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(market)
        } catch (_: Exception) {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$packageName"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}
