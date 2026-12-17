package com.cyberpunk.launcher

import android.content.Context
import android.os.Environment
import java.io.File

object GameFinder {

    private val EXE_CANDIDATES = listOf(
        "bin/x64/Cyberpunk2077.exe",
        "Cyberpunk2077.exe"
    )

    fun roots(context: Context): List<File> = listOf(
        File(Environment.getExternalStorageDirectory(), "games"),
        File(Environment.getExternalStorageDirectory(), "Download/games"),
        File(context.getExternalFilesDir(null), "games")
    ).distinct()

    data class Found(val exe: File, val root: File)

    data class MacFound(val appBundle: File, val executable: File?, val root: File)

    fun findMacGame(context: Context): MacFound? {
        for (root in roots(context)) {
            if (!root.isDirectory) continue
            val found = findAppBundle(root, 0)
            if (found != null) return MacFound(found, macExecutable(found), root)
        }
        return null
    }

    private fun findAppBundle(dir: File, depth: Int): File? {
        if (depth > 3) return null
        val sub = dir.listFiles() ?: return null
        for (child in sub) {
            if (!child.isDirectory) continue
            if (child.name.endsWith(".app") && File(child, "Contents/MacOS").isDirectory) return child
            val inner = findAppBundle(child, depth + 1)
            if (inner != null) return inner
        }
        return null
    }

    private fun macExecutable(appBundle: File): File? {
        val dir = File(appBundle, "Contents/MacOS")
        val candidates = dir.listFiles() ?: return null
        return candidates.firstOrNull { it.isFile && it.canExecute() && !it.name.endsWith(".dylib") }
            ?: candidates.firstOrNull { it.isFile }
    }

    fun find(context: Context): Found? {
        for (root in roots(context)) {
            if (!root.isDirectory) continue
            for (candidate in EXE_CANDIDATES) {
                val direct = findUp(root, candidate, 0)
                if (direct != null) return Found(direct, root)
            }
        }
        return null
    }

    private fun findUp(dir: File, relative: String, depth: Int): File? {
        if (depth > 3) return null
        val f = File(dir, relative)
        if (f.isFile) return f
        val sub = dir.listFiles() ?: return null
        for (child in sub) {
            if (child.isDirectory) {
                val found = findUp(child, relative, depth + 1)
                if (found != null) return found
            }
        }
        return null
    }

    fun windowsPath(exe: File, root: File, driveLetter: String): String {
        val relative = exe.absolutePath.removePrefix(root.absolutePath).trimStart('/')
        val win = relative.replace('/', '\\')
        return "${driveLetter.uppercase().trim()}:\\$win"
    }
}
