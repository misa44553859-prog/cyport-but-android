package com.cyberpunk.launcher

import android.content.Context
import android.util.Base64

class Prefs(context: Context) {

    private val sp = context.getSharedPreferences("cyberpunk_launcher", Context.MODE_PRIVATE)

    var onboarded: Boolean
        get() = sp.getBoolean(KEY_ONBOARDED, false)
        set(value) = sp.edit().putBoolean(KEY_ONBOARDED, value).apply()

    var accent: String
        get() = sp.getString(KEY_ACCENT, "yellow")!!
        set(value) = sp.edit().putString(KEY_ACCENT, value).apply()

    var gameMode: Boolean
        get() = sp.getBoolean(KEY_GAME_MODE, true)
        set(value) = sp.edit().putBoolean(KEY_GAME_MODE, value).apply()

    var pinnedGame: String?
        get() = sp.getString(KEY_PINNED, null)
        set(value) = sp.edit().putString(KEY_PINNED, value).apply()

    fun launchCount(gameId: String): Int = sp.getInt(KEY_LAUNCH_PREFIX + gameId.hashCode(), 0)

    fun recordLaunch(gameId: String) {
        sp.edit()
            .putInt(KEY_LAUNCH_PREFIX + gameId.hashCode(), launchCount(gameId) + 1)
            .putLong(KEY_LAST_PREFIX + gameId.hashCode(), System.currentTimeMillis())
            .apply()
    }

    fun lastLaunch(gameId: String): Long = sp.getLong(KEY_LAST_PREFIX + gameId.hashCode(), 0L)

    fun note(gameId: String): String? = sp.getString(KEY_NOTE_PREFIX + gameId.hashCode(), null)

    fun setNote(gameId: String, note: String?) {
        val key = KEY_NOTE_PREFIX + gameId.hashCode()
        if (note.isNullOrBlank()) sp.edit().remove(key).apply() else sp.edit().putString(key, note).apply()
    }

    fun totalLaunches(): Int {
        var total = 0
        for (entry in sp.all) {
            if (entry.key.startsWith(KEY_LAUNCH_PREFIX) && entry.value is Int) total += entry.value as Int
        }
        return total
    }

    fun exportJson(): String {
        val obj = org.json.JSONObject()
        for ((key, value) in sp.all) {
            when (value) {
                is String -> obj.put(key, value)
                is Boolean -> obj.put(key, value)
                is Int -> obj.put(key, value)
                is Long -> obj.put(key, value)
            }
        }
        return obj.toString(2)
    }

    fun importJson(json: String): Boolean = try {
        val obj = org.json.JSONObject(json)
        val editor = sp.edit()
        for (key in obj.keys()) {
            when (val value = obj.get(key)) {
                is String -> editor.putString(key, value)
                is Boolean -> editor.putBoolean(key, value)
                is Int -> editor.putInt(key, value)
                is Long -> editor.putLong(key, value)
            }
        }
        editor.commit()
    } catch (_: Exception) {
        false
    }

    companion object {
        private const val KEY_ONBOARDED = "onboarded"
        private const val KEY_ACCENT = "accent"
        private const val KEY_PINNED = "pinned_game"
        private const val KEY_GAME_MODE = "game_mode"
        private const val KEY_LAUNCH_PREFIX = "launch_count_"
        private const val KEY_LAST_PREFIX = "last_launch_"
        private const val KEY_NOTE_PREFIX = "note_"

        val ACCENTS = mapOf(
            "yellow" to "#FCEE0A",
            "cyan" to "#00F0FF",
            "red" to "#FF003C",
            "purple" to "#BD00FF",
            "green" to "#00FF9C"
        )
    }
}
