package com.cyberpunk.launcher

import android.app.ActivityManager
import android.content.Context
import android.os.Build

data class DeviceReport(
    val isArm64: Boolean,
    val totalRamGb: Double,
    val isSnapdragon: Boolean,
    val hardware: String
)

object DeviceCheck {

    fun report(context: Context): DeviceReport {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mem = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mem)
        val ramGb = mem.totalMem / (1024.0 * 1024.0 * 1024.0)
        val isArm64 = Build.SUPPORTED_ABIS.any { it == "arm64-v8a" }
        val hw = Build.HARDWARE ?: ""
        val isSnapdragon = hw.contains("qcom", ignoreCase = true) ||
            hw.contains("sdm", ignoreCase = true) ||
            hw.contains("sm", ignoreCase = true) ||
            hw.contains("kalama", ignoreCase = true) ||
            hw.contains("taro", ignoreCase = true) ||
            hw.contains("parrot", ignoreCase = true) ||
            hw.contains("pineapple", ignoreCase = true) ||
            hw.contains("sun", ignoreCase = true)
        return DeviceReport(isArm64, ramGb, isSnapdragon, hw)
    }

    fun warning(report: DeviceReport): String? = when {
        !report.isArm64 -> "not_arm64"
        report.totalRamGb < 7.5 -> "low_ram"
        !report.isSnapdragon -> "not_snapdragon"
        else -> null
    }
}
