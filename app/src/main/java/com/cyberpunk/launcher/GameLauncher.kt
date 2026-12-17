package com.cyberpunk.launcher

import android.content.Context
import android.content.Intent

sealed class LaunchResult {
    object Launched : LaunchResult()
    object NoStorage : LaunchResult()
    object NoEngine : LaunchResult()
    object Failed : LaunchResult()
}

object GameLauncher {

    fun launch(context: Context, entry: GameEntry?): LaunchResult {
        if (!StorageAccess.has(context)) return LaunchResult.NoStorage

        val machlator = EmulatorDetector.findMachlator(context) ?: return LaunchResult.NoEngine

        val prefs = Prefs(context)
        if (prefs.gameMode) {
            runCatching { Performance.deepBoost(context) }
        } else {
            runCatching {
                context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
                java.lang.Runtime.getRuntime().gc()
            }
        }

        return try {
            context.startActivity(
                context.packageManager.getLaunchIntentForPackage(machlator.packageName)
                    ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            LaunchResult.Launched
        } catch (_: Exception) {
            LaunchResult.Failed
        }
    }
}
