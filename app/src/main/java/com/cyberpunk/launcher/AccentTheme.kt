package com.cyberpunk.launcher

import android.content.Context
import android.graphics.Color

object AccentTheme {

    fun color(context: Context, prefs: Prefs): Int {
        val hex = Prefs.ACCENTS[prefs.accent] ?: Prefs.ACCENTS.entries.first().value
        return try {
            Color.parseColor(hex)
        } catch (_: Exception) {
            context.getColor(R.color.neon_yellow)
        }
    }
}
