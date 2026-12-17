package com.cyberpunk.launcher

import android.content.Context

class Prefs(context: Context) {

    private val sp = context.getSharedPreferences("cyberpunk_launcher", Context.MODE_PRIVATE)

    var onboarded: Boolean
        get() = sp.getBoolean(KEY_ONBOARDED, false)
        set(value) = sp.edit().putBoolean(KEY_ONBOARDED, value).apply()

    var accent: String
        get() = sp.getString(KEY_ACCENT, "yellow")!!
        set(value) = sp.edit().putString(KEY_ACCENT, value).apply()

    companion object {
        private const val KEY_ONBOARDED = "onboarded"
        private const val KEY_ACCENT = "accent"

        val ACCENTS = mapOf(
            "yellow" to "#FCEE0A",
            "cyan" to "#00F0FF",
            "red" to "#FF003C",
            "purple" to "#BD00FF",
            "green" to "#00FF9C"
        )
    }
}
