package com.cyberpunk.launcher

import android.content.Context
import android.util.Base64

data class GogLicense(
    val email: String,
    val password: String,
    val key: String
)

object LicenseVault {

    private const val K_EMAIL = "gog_email_b64"
    private const val K_PASS = "gog_pass_b64"
    private const val K_KEY = "gog_key_b64"

    fun save(context: Context, license: GogLicense) {
        val sp = context.getSharedPreferences("cyberpunk_launcher", Context.MODE_PRIVATE)
        sp.edit()
            .putString(K_EMAIL, encode(license.email))
            .putString(K_PASS, encode(license.password))
            .putString(K_KEY, encode(license.key))
            .apply()
    }

    fun load(context: Context): GogLicense? {
        val sp = context.getSharedPreferences("cyberpunk_launcher", Context.MODE_PRIVATE)
        val email = decode(sp.getString(K_EMAIL, null)) ?: return null
        val pass = decode(sp.getString(K_PASS, null)) ?: ""
        val key = decode(sp.getString(K_KEY, null)) ?: ""
        if (email.isBlank() && pass.isBlank() && key.isBlank()) return null
        return GogLicense(email, pass, key)
    }

    fun clear(context: Context) {
        val sp = context.getSharedPreferences("cyberpunk_launcher", Context.MODE_PRIVATE)
        sp.edit().remove(K_EMAIL).remove(K_PASS).remove(K_KEY).apply()
    }

    private fun encode(raw: String): String =
        Base64.encodeToString(raw.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)

    private fun decode(b64: String?): String? {
        if (b64.isNullOrBlank()) return null
        return try {
            String(Base64.decode(b64, Base64.NO_WRAP), Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }
}
