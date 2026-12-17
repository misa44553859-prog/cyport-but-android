package com.cyberpunk.launcher

import android.content.Context
import android.content.Intent
import android.net.Uri
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object WinlatorUpdate {

    const val GITHUB_RELEASES_URL = "https://github.com/brunodev85/winlator/releases/latest"
    private const val API_URL = "https://api.github.com/repos/brunodev85/winlator/releases/latest"

    fun openGithubReleases(context: Context) {
        try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(GITHUB_RELEASES_URL))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: Exception) {
            ToastCompat.show(context, context.getString(R.string.toast_no_browser))
        }
    }

    fun installedVersion(context: Context, packageName: String): String? = try {
        context.packageManager.getPackageInfo(packageName, 0).versionName
    } catch (_: Exception) {
        null
    }

    fun fetchLatestVersion(): String? = try {
        val conn = URL(API_URL).openConnection() as HttpURLConnection
        conn.connectTimeout = 8000
        conn.readTimeout = 8000
        conn.setRequestProperty("Accept", "application/vnd.github+json")
        conn.setRequestProperty("User-Agent", "CP2077-Launcher")
        if (conn.responseCode != 200) null
        else JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            .optString("tag_name", "")
            .takeIf { it.isNotBlank() }
    } catch (_: Exception) {
        null
    }

    private fun parse(version: String): List<Int> =
        version.trim().removePrefix("v").removePrefix("V")
            .split('.', '-')
            .takeWhile { it.isNotEmpty() && it.all { c -> c.isDigit() } }
            .map { it.toInt() }

    fun isOlder(installed: String, latest: String): Boolean {
        val a = parse(installed)
        val b = parse(latest)
        if (a.isEmpty() || b.isEmpty()) return false
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x < y
        }
        return false
    }
}
