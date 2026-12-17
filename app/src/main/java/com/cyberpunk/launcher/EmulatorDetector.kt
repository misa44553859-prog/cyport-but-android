package com.cyberpunk.launcher

import android.content.Context

data class EmulatorInfo(val packageName: String, val activityName: String, val displayName: String)

object EmulatorDetector {

    val MACHLATOR_PACKAGES = listOf(
        "com.K1rAQu.Machlator",
        "com.ludashi.benchmark",
        "com.tencent.ig"
    )

    val WINLATOR_PACKAGES = listOf(
        "com.winlator",
        "com.winlator.xmod",
        "com.winlator.cmod",
        "com.bruteforce.winlator",
        "com.bruteforce.winlator.mod",
        "net.kctor.reid.winlator",
        "com.mobozub.winlator"
    )

    @Volatile private var winlatorCache: EmulatorInfo? = null
    @Volatile private var winlatorCacheAt = 0L

    fun findWinlator(context: Context): EmulatorInfo? {
        val cached = winlatorCache
        if (cached != null && System.currentTimeMillis() - winlatorCacheAt < 30_000) return cached
        val pm = context.packageManager
        var result: EmulatorInfo? = null
        for (pkg in WINLATOR_PACKAGES) {
            if (!isInstalled(context, pkg)) continue
            val launch = pm.getLaunchIntentForPackage(pkg) ?: continue
            val activity = launch.component?.className ?: continue
            result = EmulatorInfo(pkg, activity, "Winlator")
            break
        }
        if (result == null) {
            result = runCatching {
                for (app in pm.getInstalledApplications(0)) {
                    val label = pm.getApplicationLabel(app).toString()
                    if (!label.contains("winlator", ignoreCase = true)) continue
                    val launch = pm.getLaunchIntentForPackage(app.packageName) ?: continue
                    val activity = launch.component?.className ?: continue
                    return@runCatching EmulatorInfo(app.packageName, activity, label)
                }
                null
            }.getOrNull()
        }
        winlatorCache = result
        winlatorCacheAt = System.currentTimeMillis()
        return result
    }

    @Volatile private var machlatorCache: EmulatorInfo? = null
    @Volatile private var machlatorCacheAt = 0L

    fun findMachlator(context: Context): EmulatorInfo? {
        val cached = machlatorCache
        if (cached != null && System.currentTimeMillis() - machlatorCacheAt < 30_000) return cached
        val result = findMachlatorInternal(context)
        machlatorCache = result
        machlatorCacheAt = System.currentTimeMillis()
        return result
    }

    private fun findMachlatorInternal(context: Context): EmulatorInfo? {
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
