package com.cyberpunk.launcher

import java.io.File

enum class GameType { WINDOWS, MAC }

data class GameEntry(
    val title: String,
    val type: GameType,
    val launchFile: File?,
    val bundle: File?,
    val root: File
) {
    var sizeBytes: Long = -1L

    val id: String get() = (bundle ?: launchFile ?: root).absolutePath

    val folder: File get() = bundle?.parentFile ?: launchFile?.parentFile?.parentFile?.parentFile ?: root
}
