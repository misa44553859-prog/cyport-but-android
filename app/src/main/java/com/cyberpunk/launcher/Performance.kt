package com.cyberpunk.launcher

import android.app.ActivityManager
import android.content.Context
import java.io.File

data class RamState(
    val totalMb: Long,
    val freeMb: Long,
    val low: Boolean
) {
    val usedMb: Long get() = (totalMb - freeMb).coerceAtLeast(0)
}

data class GamePreset(
    val name: String,
    val resolutionScale: String,
    val fpsCap: String,
    val details: String
)

object Performance {

    fun ram(context: Context): RamState {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mem = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mem)
        return RamState(
            totalMb = mem.totalMem / (1024 * 1024),
            freeMb = mem.availMem / (1024 * 1024),
            low = mem.lowMemory
        )
    }

    fun ownFootprintMb(): Long {
        val rt = Runtime.getRuntime()
        return (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024)
    }

    fun boost(context: Context): Long {
        val before = ownFootprintMb()
        runCatching {
            context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
            context.externalCacheDir?.listFiles()?.forEach { it.deleteRecursively() }
        }
        runCatching { java.lang.Runtime.getRuntime().gc() }
        Thread.sleep(120)
        return (before - ownFootprintMb()).coerceAtLeast(0)
    }

    fun deepBoost(context: Context): Long {
        val before = Performance.ram(context).freeMb
        runCatching {
            context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
            context.externalCacheDir?.listFiles()?.forEach { it.deleteRecursively() }
        }
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val pm = context.packageManager
        val self = context.packageName
        val engine = runCatching { EmulatorDetector.findMachlator(context)?.packageName }.getOrNull()
        runCatching {
            for (app in pm.getInstalledPackages(0)) {
                val pkg = app.packageName
                if (pkg == self || pkg == engine) continue
                if (pm.getLaunchIntentForPackage(pkg) == null) continue
                runCatching { am.killBackgroundProcesses(pkg) }
            }
        }
        runCatching { java.lang.Runtime.getRuntime().gc() }
        Thread.sleep(200)
        return (Performance.ram(context).freeMb - before).coerceAtLeast(0)
    }

    fun preset(totalRamGb: Double): GamePreset = when {
        totalRamGb < 7.5 -> GamePreset(
            name = "НИЗКИЙ",
            resolutionScale = "720p, масштаб 50%",
            fpsCap = "30 FPS",
            details = "Тени: выкл · Сглаживание: выкл · Трассировка: выкл · Толпа: низкая · Качество текстур: низкое"
        )
        totalRamGb < 11.5 -> GamePreset(
            name = "СРЕДНИЙ",
            resolutionScale = "900p, масштаб 75%",
            fpsCap = "40 FPS",
            details = "Тени: низкие · Сглаживание: FXAA · Трассировка: выкл · Толпа: средняя · Текстуры: средние"
        )
        else -> GamePreset(
            name = "ВЫСОКИЙ",
            resolutionScale = "нативное, масштаб 100%",
            fpsCap = "60 FPS",
            details = "Тени: средние · Сглаживание: TAA · Трассировка: выкл · Толпа: высокая · Текстуры: высокие"
        )
    }
}
