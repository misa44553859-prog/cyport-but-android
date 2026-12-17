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

    fun resolveWinlator(context: Context, prefs: Prefs): Pair<String, String>? {
        val pm = context.packageManager
        if (EmulatorDetector.isInstalled(context, prefs.emulatorPackage)) {
            pm.getLaunchIntentForPackage(prefs.emulatorPackage)?.component?.className?.let {
                return prefs.emulatorPackage to it
            }
            return prefs.emulatorPackage to prefs.emulatorActivity
        }
        EmulatorDetector.installed(context).firstOrNull()?.let { known ->
            pm.getLaunchIntentForPackage(known.packageName)?.component?.className?.let {
                return known.packageName to it
            }
            return known.packageName to known.activityName
        }
        EmulatorDetector.fuzzyFind(context)?.let { return it.packageName to it.activityName }
        return null
    }

    fun launch(context: Context, prefs: Prefs, entry: GameEntry?): LaunchResult {
        val hasStorage = StorageAccess.has(context)
        if (!hasStorage) return LaunchResult.NoStorage

        val machlator = EmulatorDetector.findMachlator(context)
        val winlator = resolveWinlator(context, prefs)

        val engine = when {
            entry != null && prefs.gameEngine(entry.id) != null -> prefs.gameEngine(entry.id)!!
            prefs.engine != "auto" -> prefs.engine
            else -> when {
                entry?.type == GameType.MAC && machlator != null -> "machlator"
                entry?.type == GameType.WINDOWS && winlator != null -> "winlator"
                machlator != null && winlator == null -> "machlator"
                winlator != null -> "winlator"
                machlator != null -> "machlator"
                else -> return LaunchResult.NoEngine
            }
        }

        return when (engine) {
            "machlator" -> {
                if (machlator == null) LaunchResult.NoEngine
                else try {
                    context.startActivity(
                        context.packageManager.getLaunchIntentForPackage(machlator.packageName)
                            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                    LaunchResult.Launched
                } catch (_: Exception) {
                    LaunchResult.Failed
                }
            }
            else -> {
                val emulator = winlator ?: return LaunchResult.NoEngine
                val intent = try {
                    context.packageManager.getLaunchIntentForPackage(emulator.first)
                        ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                        ?: Intent(Intent.ACTION_MAIN)
                            .addCategory(Intent.CATEGORY_LAUNCHER)
                            .setClassName(emulator.first, emulator.second)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                } catch (_: Exception) {
                    return LaunchResult.Failed
                }

                val containerId = prefs.containerId
                if (containerId >= 0) intent.putExtra("container", containerId)

                val exePath = entry?.let { e ->
                    if (e.type == GameType.WINDOWS) GameFinder.windowsPath(e, prefs.driveLetter)
                    else null
                } ?: prefs.exePath.trim().takeIf { it.isNotEmpty() }
                exePath?.let { intent.putExtra("exec", it) }

                if (prefs.virtualGamepad) intent.putExtra("inputType", "virtualGamepad")

                prefs.customExtras.trim().takeIf { it.isNotEmpty() }?.let { raw ->
                    raw.split(';', '\n').forEach { pair ->
                        val kv = pair.split('=', limit = 2)
                        if (kv.size == 2 && kv[0].isNotBlank()) {
                            intent.putExtra(kv[0].trim(), kv[1].trim())
                        }
                    }
                }

                try {
                    context.startActivity(intent)
                    LaunchResult.Launched
                } catch (_: Exception) {
                    LaunchResult.Failed
                }
            }
        }
    }
}
