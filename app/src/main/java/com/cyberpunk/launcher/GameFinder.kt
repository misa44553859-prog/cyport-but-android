package com.cyberpunk.launcher

import android.content.Context
import android.os.Environment
import java.io.File

object GameFinder {

    private val WINDOWS_EXE = listOf("bin/x64/Cyberpunk2077.exe", "Cyberpunk2077.exe")

    fun roots(context: Context): List<File> = listOf(
        File(Environment.getExternalStorageDirectory(), "games"),
        File(Environment.getExternalStorageDirectory(), "Download/games"),
        File(context.getExternalFilesDir(null), "games")
    ).distinct()

    fun findGames(context: Context): List<GameEntry> {
        val out = LinkedHashMap<String, GameEntry>()
        for (root in roots(context)) {
            if (!root.isDirectory) continue
            scan(root, 0, root, out)
        }
        val list = out.values.toList()
        for (entry in list) {
            entry.sizeBytes = try {
                folderSize(entry.folder)
            } catch (_: Exception) {
                -1L
            }
        }
        return list
    }

    private fun scan(dir: File, depth: Int, root: File, out: LinkedHashMap<String, GameEntry>) {
        if (depth > 4) return
        val sub = dir.listFiles() ?: return
        for (child in sub) {
            if (!child.isDirectory) continue
            if (child.name.endsWith(".app")) {
                val macDir = File(child, "Contents/MacOS")
                if (macDir.isDirectory) {
                    val entry = GameEntry(
                        title = child.name.removeSuffix(".app"),
                        type = GameType.MAC,
                        launchFile = macExecutable(child),
                        bundle = child,
                        root = root
                    )
                    out.putIfAbsent(entry.id, entry)
                    continue
                }
            }
            for (rel in WINDOWS_EXE) {
                val exe = File(child, rel)
                if (exe.isFile) {
                    val title = when (rel) {
                        "bin/x64/Cyberpunk2077.exe" -> child.name
                        else -> child.name.ifEmpty { "Cyberpunk 2077" }
                    }
                    val entry = GameEntry(
                        title = title,
                        type = GameType.WINDOWS,
                        launchFile = exe,
                        bundle = null,
                        root = root
                    )
                    out.putIfAbsent(entry.id, entry)
                }
            }
            scan(child, depth + 1, root, out)
        }
    }

    private fun macExecutable(appBundle: File): File? {
        val dir = File(appBundle, "Contents/MacOS")
        val candidates = dir.listFiles() ?: return null
        return candidates.firstOrNull { it.isFile && it.canExecute() && !it.name.endsWith(".dylib") }
            ?: candidates.firstOrNull { it.isFile }
    }

    fun windowsPath(entry: GameEntry, driveLetter: String): String {
        val exe = entry.launchFile ?: return ""
        val relative = exe.absolutePath.removePrefix(entry.root.absolutePath).trimStart('/')
        return "${driveLetter.uppercase().trim()}:\\${relative.replace('/', '\\')}"
    }

    fun folderSize(dir: File): Long {
        var size = 0L
        val stack = ArrayDeque<File>()
        stack.add(dir)
        while (stack.isNotEmpty()) {
            val f = stack.removeLast()
            val files = f.listFiles() ?: continue
            for (child in files) {
                if (child.isDirectory) stack.add(child) else size += child.length()
            }
        }
        return size
    }
}
