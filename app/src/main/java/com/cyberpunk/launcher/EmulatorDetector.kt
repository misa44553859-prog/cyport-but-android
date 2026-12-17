package com.cyberpunk.launcher

import android.content.Context
import android.content.Intent
import android.net.Uri

data class EmulatorInfo(val packageName: String, val activityName: String, val displayName: String)

object EmulatorDetector {

    val KNOWN = listOf(
        EmulatorInfo("com.bruteforce.winlator", "com.winlator.MainActivity", "Winlator"),
        EmulatorInfo("com.bruteforce.winlator.mod", "com.winlator.MainActivity", "Winlator (Mod)"),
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
