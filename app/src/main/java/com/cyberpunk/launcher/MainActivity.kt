package com.cyberpunk.launcher

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.animation.AlphaAnimation
import android.view.animation.Animation
import android.view.animation.AnimationSet
import android.view.animation.TranslateAnimation
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private lateinit var statusText: TextView
    private lateinit var emptyHint: TextView
    private lateinit var playButton: Button
    private lateinit var adapter: GameAdapter
    private val prefs by lazy { Prefs(this) }

    private val scanExecutor = Executors.newSingleThreadExecutor()
    private var games: List<GameEntry> = emptyList()
    private var scanPending = false
    private var updateDialogShown = false
    private var deviceDialogShown = false
    private var query = ""
    private var sortByName = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        statusText = findViewById(R.id.status_text)
        emptyHint = findViewById(R.id.empty_hint)
        playButton = findViewById(R.id.play_button)

        val grid = findViewById<RecyclerView>(R.id.games_grid)
        grid.layoutManager = LinearLayoutManager(this)
        grid.layoutAnimation =
            android.view.animation.AnimationUtils.loadLayoutAnimation(this, R.anim.grid_appear)
        adapter = GameAdapter(
            prefs,
            onOpen = { openDetails(it) },
            onPlay = { onPlayClicked(it) },
            onLongPress = { showGameActions(it) }
        )
        grid.adapter = adapter

        playButton.setOnClickListener {
            val pinned = prefs.pinnedGame
            val target = games.firstOrNull { it.id == pinned } ?: games.firstOrNull()
            onPlayClicked(target)
        }
        findViewById<Button>(R.id.rescan_button).setOnClickListener { scan(force = true) }
        findViewById<Button>(R.id.perf_entry_button).setOnClickListener {
            startActivity(android.content.Intent(this, PerformanceActivity::class.java))
        }
        findViewById<TextView>(R.id.license_text).setOnClickListener { showLicenseDialog() }
        findViewById<Button>(R.id.setup_button).setOnClickListener { showSetupDialog() }
        findViewById<TextView>(R.id.chip_machlator).setOnClickListener { openSettings() }
        findViewById<TextView>(R.id.sort_chip).setOnClickListener {
            sortByName = !sortByName
            renderList()
        }
        val search = findViewById<android.widget.EditText>(R.id.search_input)
        search.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                query = s?.toString()?.trim() ?: ""
                renderList()
            }
        })
        val swipe = findViewById<androidx.swiperefreshlayout.widget.SwipeRefreshLayout>(R.id.swipe)
        swipe.setColorSchemeColors(getColor(R.color.neon_yellow))
        swipe.setOnRefreshListener { scan(force = true) }

        startGlitch()
        applyAccent()
        refresh()
    }

    private fun applyAccent() {
        val prefs = Prefs(this)
        val accent = AccentTheme.color(this, prefs)
        playButton.background?.setTintList(android.content.res.ColorStateList.valueOf(accent))
        findViewById<TextView>(R.id.title_glitch_yellow).setTextColor(accent)
        findViewById<TextView>(R.id.license_text).setTextColor(accent)
        playButton.setTextColor(getColor(R.color.black))
    }

    private fun openSettings() {
        startActivity(Intent(this, SettingsActivity::class.java))
    }

    private fun renderList() {
        var list = games
        if (query.isNotEmpty()) {
            list = list.filter { it.title.contains(query, ignoreCase = true) }
        }
        list = if (sortByName) list.sortedBy { it.title.lowercase() }
        else list.sortedByDescending { it.sizeBytes }
        adapter.submit(list)
        emptyHint.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        findViewById<RecyclerView>(R.id.games_grid).scheduleLayoutAnimation()
    }

    override fun onResume() {
        super.onResume()
        refresh()
        maybeCheckUpdates()
    }

    override fun onDestroy() {
        scanExecutor.shutdown()
        super.onDestroy()
    }

    private fun startGlitch() {
        val yellow = findViewById<TextView>(R.id.title_glitch_yellow)
        val cyan = findViewById<TextView>(R.id.title_glitch_cyan)
        val jitter = TranslateAnimation(-2f, 2f, 0f, 0f).apply {
            duration = 90
            repeatMode = Animation.REVERSE
            repeatCount = Animation.INFINITE
            startOffset = 1400
        }
        val blink = AlphaAnimation(0.45f, 0.75f).apply {
            duration = 120
            repeatMode = Animation.REVERSE
            repeatCount = Animation.INFINITE
            startOffset = 1400
        }
        cyan.startAnimation(AnimationSet(true).apply { addAnimation(jitter); addAnimation(blink) })
        yellow.startAnimation(jitter)
    }

    private fun refresh() {
        if (StorageAccess.has(this)) {
            scan()
        } else {
            statusText.text = getString(R.string.status_no_storage)
        }
        renderChips()
    }

    private fun scan(force: Boolean = false) {
        if (scanPending) return
        scanPending = true
        if (force) GameFinder.invalidate()
        statusText.text = getString(R.string.status_scanning)
        scanExecutor.execute {
            val found = if (StorageAccess.has(this)) GameFinder.findGames(this, force) else emptyList()
            runOnUiThread {
                games = found
                scanPending = false
                findViewById<androidx.swiperefreshlayout.widget.SwipeRefreshLayout>(R.id.swipe).isRefreshing = false
                statusText.text = when {
                    !StorageAccess.has(this) -> getString(R.string.status_no_storage)
                    found.isEmpty() -> getString(R.string.status_game_missing)
                    else -> getString(R.string.status_games_found, found.size)
                }
                renderChips()
                renderList()
            }
        }
    }

    private fun renderChips() {
        val gamesChip = findViewById<TextView>(R.id.chip_games)
        val machlatorChip = findViewById<TextView>(R.id.chip_machlator)
        gamesChip.text = getString(R.string.chip_games, games.size)
        val machlator = EmulatorDetector.findMachlator(this)
        machlatorChip.text = if (machlator != null) getString(R.string.chip_machlator_ok)
        else getString(R.string.chip_machlator_no)
        machlatorChip.setTextColor(getColor(if (machlator != null) R.color.neon_cyan else R.color.text_dim))
        findViewById<View>(R.id.chip_winlator).visibility = View.GONE
    }

    private fun openDetails(game: GameEntry) {
        startActivity(Intent(this, DetailsActivity::class.java).putExtra("path", game.id))
    }

    private fun onPlayClicked(game: GameEntry?) {
        if (!StorageAccess.has(this)) {
            ToastCompat.show(this, getString(R.string.toast_need_storage))
            requestStorageAccess()
            return
        }
        playButton.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
        if (game != null) prefs.recordLaunch(game.id)
        when (GameLauncher.launch(this, game)) {
            LaunchResult.Launched -> maybeDeviceWarning()
            LaunchResult.NoStorage -> {
                ToastCompat.show(this, getString(R.string.toast_need_storage))
                requestStorageAccess()
            }
            LaunchResult.NoEngine -> showEngineMissingDialog(game)
            LaunchResult.Failed -> ToastCompat.show(this, getString(R.string.toast_launch_failed))
        }
    }

    private fun showGameActions(game: GameEntry) {
        val pinned = prefs.pinnedGame == game.id
        val options = mutableListOf(
            if (pinned) getString(R.string.action_unpin) else getString(R.string.action_pin),
            getString(R.string.action_note),
            getString(R.string.action_details)
        )
        val checked = booleanArrayOf(false, false, false)
        androidx.appcompat.app.AlertDialog.Builder(this, R.style.DialogCyberpunk)
            .setTitle(game.title)
            .setItems(options.toTypedArray()) { _, which ->
                when (which) {
                    0 -> {
                        prefs.pinnedGame = if (pinned) null else game.id
                        renderList()
                    }
                    1 -> showNoteEditor(game)
                    2 -> openDetails(game)
                }
            }
            .show()
    }

    private fun showNoteEditor(game: GameEntry) {
        val input = android.widget.EditText(this)
        input.setText(prefs.note(game.id) ?: "")
        input.hint = getString(R.string.note_hint)
        androidx.appcompat.app.AlertDialog.Builder(this, R.style.DialogCyberpunk)
            .setTitle(getString(R.string.note_title, game.title))
            .setView(input)
            .setPositiveButton(R.string.save) { _, _ ->
                prefs.setNote(game.id, input.text.toString().trim().ifEmpty { null })
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun showEngineMissingDialog(game: GameEntry?) {
        if (game?.type == GameType.WINDOWS) {
            AlertDialog.Builder(this, R.style.DialogCyberpunk)
                .setTitle(R.string.winlator_missing_title)
                .setMessage(R.string.winlator_missing_message)
                .setPositiveButton(R.string.winlator_get) { _, _ ->
                    openUrl(UpdateCheck.WINLATOR_RELEASES_URL)
                }
                .setNeutralButton(R.string.mobox_get) { _, _ ->
                    openUrl(UpdateCheck.MOBOX_URL)
                }
                .setNegativeButton(R.string.cancel, null)
                .show()
            return
        }
        showMachlatorMissingDialog()
    }

    private fun openUrl(url: String) {
        try {
            startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: Exception) {
            ToastCompat.show(this, getString(R.string.toast_no_browser))
        }
    }

    private fun showMachlatorMissingDialog() {
        AlertDialog.Builder(this, R.style.DialogCyberpunk)
            .setTitle(R.string.machlator_missing_title)
            .setMessage(R.string.machlator_missing_message)
            .setPositiveButton(R.string.missing_download_github) { _, _ ->
                try {
                    startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse(UpdateCheck.MACHLATOR_RELEASES_URL))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                } catch (_: Exception) {
                    ToastCompat.show(this, getString(R.string.toast_no_browser))
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun showSetupDialog() {
        AlertDialog.Builder(this, R.style.DialogCyberpunk)
            .setTitle(R.string.setup_title)
            .setMessage(R.string.setup_message)
            .setPositiveButton(R.string.setup_open_machlator) { _, _ ->
                val machlator = EmulatorDetector.findMachlator(this)
                if (machlator == null) {
                    showMachlatorMissingDialog()
                } else {
                    try {
                        startActivity(
                            packageManager.getLaunchIntentForPackage(machlator.packageName)
                                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    } catch (_: Exception) {
                        ToastCompat.show(this, getString(R.string.toast_launch_failed))
                    }
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun maybeCheckUpdates() {
        if (updateDialogShown) return
        val machlator = EmulatorDetector.findMachlator(this) ?: return
        val installed = UpdateCheck.installedVersion(this, machlator.packageName) ?: return
        scanExecutor.execute {
            val latest = UpdateCheck.fetchLatestVersion(UpdateCheck.MACHLATOR_REPO) ?: return@execute
            if (!UpdateCheck.isOlder(installed, latest)) return@execute
            runOnUiThread {
                if (updateDialogShown || isFinishing || isDestroyed) return@runOnUiThread
                updateDialogShown = true
                AlertDialog.Builder(this, R.style.DialogCyberpunk)
                    .setTitle(getString(R.string.update_title_generic, "Machlator"))
                    .setMessage(getString(R.string.update_message_generic, installed, latest))
                    .setPositiveButton(R.string.update_download) { _, _ ->
                        try {
                            startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(UpdateCheck.MACHLATOR_RELEASES_URL))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        } catch (_: Exception) {
                            ToastCompat.show(this, getString(R.string.toast_no_browser))
                        }
                    }
                    .setNegativeButton(R.string.cancel, null)
                    .show()
            }
        }
    }

    private fun maybeDeviceWarning() {
        if (deviceDialogShown) return
        val report = DeviceCheck.report(this)
        val key = DeviceCheck.warning(report) ?: return
        deviceDialogShown = true
        val message = when (key) {
            "low_ram" -> getString(
                R.string.device_low_ram,
                String.format("%.1f", report.totalRamGb)
            )
            "not_snapdragon" -> getString(R.string.device_not_snapdragon, report.hardware)
            else -> getString(R.string.device_not_arm64)
        }
        AlertDialog.Builder(this, R.style.DialogCyberpunk)
            .setTitle(R.string.device_title)
            .setMessage(message)
            .setPositiveButton(R.string.cancel, null)
            .show()
    }

    private fun requestStorageAccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                        Uri.parse("package:$packageName")
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (_: Exception) {
                try {
                    startActivity(
                        Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                } catch (_: Exception) {
                    ToastCompat.show(this, getString(R.string.toast_storage_failed))
                }
            }
        } else {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE),
                REQUEST_STORAGE
            )
        }
    }

    private fun showLicenseDialog() {
        AlertDialog.Builder(this, R.style.DialogCyberpunk)
            .setTitle(R.string.license_title)
            .setMessage(R.string.license_text)
            .setPositiveButton(R.string.cancel, null)
            .show()
    }

    companion object {
        private const val REQUEST_STORAGE = 1
    }
}
