package com.cyberpunk.launcher

import android.content.Context

class Prefs(context: Context) {

    private val sp = context.getSharedPreferences("cyberpunk_launcher", Context.MODE_PRIVATE)

    var emulatorPackage: String
        get() = sp.getString(KEY_EMULATOR_PACKAGE, EmulatorDetector.KNOWN.first().packageName)!!
        set(value) = sp.edit().putString(KEY_EMULATOR_PACKAGE, value).apply()

    var emulatorActivity: String
        get() = sp.getString(KEY_EMULATOR_ACTIVITY, EmulatorDetector.KNOWN.first().activityName)!!
        set(value) = sp.edit().putString(KEY_EMULATOR_ACTIVITY, value).apply()

    var containerId: Int
        get() = sp.getInt(KEY_CONTAINER_ID, -1)
        set(value) = sp.edit().putInt(KEY_CONTAINER_ID, value).apply()

    var exePath: String
        get() = sp.getString(KEY_EXE_PATH, "")!!
        set(value) = sp.edit().putString(KEY_EXE_PATH, value).apply()

    var driveLetter: String
        get() = sp.getString(KEY_DRIVE_LETTER, "D")!!
        set(value) = sp.edit().putString(KEY_DRIVE_LETTER, value).apply()

    var virtualGamepad: Boolean
        get() = sp.getBoolean(KEY_VIRTUAL_GAMEPAD, true)
        set(value) = sp.edit().putBoolean(KEY_VIRTUAL_GAMEPAD, value).apply()

    var customExtras: String
        get() = sp.getString(KEY_CUSTOM_EXTRAS, "")!!
        set(value) = sp.edit().putString(KEY_CUSTOM_EXTRAS, value).apply()

    var engine: String
        get() = sp.getString(KEY_ENGINE, "auto")!!
        set(value) = sp.edit().putString(KEY_ENGINE, value).apply()

    fun gameEngine(gameId: String): String? = sp.getString(KEY_GAME_ENGINE_PREFIX + gameId.hashCode(), null)

    fun setGameEngine(gameId: String, engine: String?) {
        val key = KEY_GAME_ENGINE_PREFIX + gameId.hashCode()
        if (engine == null) sp.edit().remove(key).apply() else sp.edit().putString(key, engine).apply()
    }

    companion object {
        private const val KEY_EMULATOR_PACKAGE = "emulator_package"
        private const val KEY_EMULATOR_ACTIVITY = "emulator_activity"
        private const val KEY_CONTAINER_ID = "container_id"
        private const val KEY_EXE_PATH = "exe_path"
        private const val KEY_DRIVE_LETTER = "drive_letter"
        private const val KEY_VIRTUAL_GAMEPAD = "virtual_gamepad"
        private const val KEY_CUSTOM_EXTRAS = "custom_extras"
        private const val KEY_ENGINE = "engine"
        private const val KEY_GAME_ENGINE_PREFIX = "game_engine_"
    }
}
