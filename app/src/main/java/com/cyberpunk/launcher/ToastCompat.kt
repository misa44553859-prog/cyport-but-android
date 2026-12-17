package com.cyberpunk.launcher

import android.content.Context
import android.widget.Toast

object ToastCompat {
    fun show(context: Context, text: String) {
        Toast.makeText(context, text, Toast.LENGTH_LONG).show()
    }
}
