package com.cyberpunk.launcher

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import java.util.concurrent.Executors

class DetailsActivity : AppCompatActivity() {

    private lateinit var sizeText: TextView
    private var entry: GameEntry? = null
    private val executor = Executors.newSingleThreadExecutor()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_details)

        val path = intent.getStringExtra("path") ?: ""
        val candidates = GameFinder.findGames(this)
        entry = candidates.firstOrNull { it.id == path }

        val title = findViewById<TextView>(R.id.detail_title)
        val badge = findViewById<TextView>(R.id.detail_badge)
        val pathView = findViewById<TextView>(R.id.detail_path)
        sizeText = findViewById(R.id.detail_size)

        val game = entry
        if (game == null) {
            title.text = getString(R.string.status_game_missing)
            return
        }

        title.text = game.title
        pathView.text = game.id
        badge.text = getString(R.string.badge_mac)
        badge.setBackgroundResource(R.drawable.badge_mac)
        badge.setTextColor(getColor(R.color.neon_cyan))

        executor.execute {
            val bytes = GameFinder.folderSize(game.folder)
            runOnUiThread {
                sizeText.text = getString(R.string.detail_size, formatSize(bytes))
            }
        }

        findViewById<Button>(R.id.detail_launch).setOnClickListener { launch() }
        findViewById<Button>(R.id.detail_back).setOnClickListener { finish() }

        findViewById<TextView>(R.id.detail_copy).setOnClickListener {
            val clipboard = getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            clipboard.setPrimaryClip(
                android.content.ClipData.newPlainText("game_path", game.id)
            )
            Toast.makeText(this, R.string.detail_copied, Toast.LENGTH_SHORT).show()
        }

        val plist = java.io.File(game.bundle, "Contents/Info.plist")
        val bundleId = readPlistValue(plist, "CFBundleIdentifier")
        val version = readPlistValue(plist, "CFBundleShortVersionString")
        val info = listOfNotNull(
            bundleId?.let { getString(R.string.detail_bundle_id, it) },
            version?.let { getString(R.string.detail_bundle_version, it) }
        ).joinToString("\n")
        if (info.isNotEmpty()) {
            val bundleView = findViewById<TextView>(R.id.detail_bundle)
            bundleView.text = info
            bundleView.visibility = android.view.View.VISIBLE
        }
    }

    private fun readPlistValue(plist: java.io.File, key: String): String? = try {
        val text = plist.readText()
        val regex = Regex("<key>${Regex.escape(key)}</key>\\s*<string>([^<]+)</string>")
        regex.find(text)?.groupValues?.get(1)
    } catch (_: Exception) {
        null
    }

    private fun launch() {
        when (GameLauncher.launch(this, entry)) {
            LaunchResult.Launched -> { }
            LaunchResult.NoStorage -> Toast.makeText(this, R.string.toast_need_storage, Toast.LENGTH_LONG).show()
            LaunchResult.NoEngine -> AlertDialog.Builder(this, R.style.DialogCyberpunk)
                .setTitle(R.string.machlator_missing_title)
                .setMessage(R.string.machlator_missing_message)
                .setPositiveButton(R.string.missing_download_github) { _, _ -> }
                .setNegativeButton(R.string.cancel, null)
                .show()
            LaunchResult.Failed -> Toast.makeText(this, R.string.toast_launch_failed, Toast.LENGTH_LONG).show()
        }
    }

    private fun formatSize(bytes: Long): String = when {
        bytes >= 1L shl 30 -> String.format("%.1f ГБ", bytes / 1073741824.0)
        bytes >= 1L shl 20 -> String.format("%.0f МБ", bytes / 1048576.0)
        bytes >= 1L shl 10 -> String.format("%.0f КБ", bytes / 1024.0)
        else -> "$bytes Б"
    }
}
