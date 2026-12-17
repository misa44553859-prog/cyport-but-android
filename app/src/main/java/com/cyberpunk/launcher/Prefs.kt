package com.cyberpunk.launcher

import android.content.Context

class Prefs(context: Context) {

    private val sp = context.getSharedPreferences("cyberpunk_launcher", Context.MODE_PRIVATE)

    var deviceDialogSeen: Boolean
        get() = sp.getBoolean(KEY_DEVICE_SEEN, false)
        set(value) = sp.edit().putBoolean(KEY_DEVICE_SEEN, value).apply()

    companion object {
        private const val KEY_DEVICE_SEEN = "device_dialog_seen"
    }
}
