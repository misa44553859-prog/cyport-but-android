package com.cyberpunk.launcher

import android.content.Context
import android.os.Environment
import java.io.File

object GameFinder {

    private const val SCAN_CACHE_MS = 120_000L
    private const val SIZE_TTL_MS = 6 * 60 * 60 * 1000L

    @Volatile private var scanCache: List<GameEntry>? = null
    @Volatile private var scanCacheAt = 0L

    fun roots(context: Context): List<File> = listOf(
        File(Environment.getExternalStorageDirectory(), "games"),
        File(Environment.getExternalStorageDirectory(), "Download/games"),
        File(context.getExternalFilesDir(null), "games")
    ).distinct()

    fun findGames(context: Context, force: Boolean = false): List<GameEntry> {
        val now = System.currentTimeMillis()
        val cached = scanCache
        if (!force && cached != null && now - scanCacheAt < SCAN_CACHE_MS) return cached

        val sp = context.getSharedPreferences("cyberpunk_launcher", Context.MODE_PRIVATE)
        val out = LinkedHashMap<String, GameEntry>()
        for (root in roots(context)) {
            if (!root.isDirectory) continue
            scan(root, 0, root, out)
        }
        val list = out.values.toList()
        for (entry in list) {
            val key = "size_" + entry.id.hashCode()
            val saved = sp.getLong(key, -1L)
            val savedAt = sp.getLong(key + "_at", 0L)
            entry.sizeBytes = saved
            if (force || saved < 0 || now - savedAt > SIZE_TTL_MS) {
                try {
                    entry.sizeBytes = folderSize(entry.folder)
                    sp.edit().putLong(key, entry.sizeBytes).putLong(key + "_at", now).apply()
                } catch (_: Exception) {
                }
            }
        }
        scanCache = list
        scanCacheAt = now
        return list
    }

    fun invalidate() {
        scanCache = null
    }

    private val EXE_SKIP = listOf("unins", "redist", "setup", "vcredist", "dxsetup", "crash", "dotnet", "unrar")
    private val SYSTEM_DIRS = setOf("bin", "x64", "x86", "win64", "win32", "binaries", "wingw", "engine", "plugins")

    private fun scan(dir: File, depth: Int, root: File, out: LinkedHashMap<String, GameEntry>) {
        if (depth > 4) return
        val sub = dir.listFiles() ?: return
        for (child in sub) {
            if (child.isFile && child.name.endsWith(".exe", ignoreCase = true)) {
                val lower = child.name.lowercase()
                if (EXE_SKIP.any { lower.contains(it) }) continue
                var gameDir = child.parentFile
                var guard = 0
                while (gameDir != null && gameDir.name.lowercase() in SYSTEM_DIRS && gameDir != root && guard < 3) {
                    gameDir = gameDir.parentFile
                    guard++
                }
                if (gameDir == null || gameDir == root) continue
                val key = gameDir.absolutePath
                val existing = out[key]
                val better = when {
                    existing == null -> true
                    lower.contains("cyberpunk") -> true
                    child.length() > (existing.launchFile?.length() ?: 0) -> true
                    else -> false
                }
                if (better) out[key] = GameEntry(
                    title = gameDir.name,
                    type = GameType.WINDOWS,
                    launchFile = child,
                    bundle = null,
                    root = root
                )
                continue
            }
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
