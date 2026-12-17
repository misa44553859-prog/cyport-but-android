package com.cyberpunk.launcher

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.animation.AlphaAnimation
import android.view.animation.Animation
import android.view.animation.AnimationSet
import android.view.animation.TranslateAnimation
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs
    private lateinit var statusText: TextView
    private lateinit var emptyHint: TextView
    private lateinit var playButton: Button
    private lateinit var adapter: GameAdapter

    private val scanExecutor = Executors.newSingleThreadExecutor()
    private var games: List<GameEntry> = emptyList()
    private var scanPending = false
    private var updateDialogShown = false
    private var deviceDialogShown = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        prefs = Prefs(this)

        statusText = findViewById(R.id.status_text)
        emptyHint = findViewById(R.id.empty_hint)
        playButton = findViewById(R.id.play_button)

        val grid = findViewById<RecyclerView>(R.id.games_grid)
        grid.layoutManager = LinearLayoutManager(this)
        grid.layoutAnimation =
            android.view.animation.AnimationUtils.loadLayoutAnimation(this, R.anim.grid_appear)
        adapter = GameAdapter(
            emptyList(),
            onOpen = { openDetails(it) },
            onPlay = { onPlayClicked(it) }
        )
        grid.adapter = adapter

        playButton.setOnClickListener { onPlayClicked(games.firstOrNull()) }
        findViewById<Button>(R.id.settings_button).setOnClickListener { showSettingsDialog() }
        findViewById<Button>(R.id.rescan_button).setOnClickListener { scan() }
        findViewById<TextView>(R.id.license_text).setOnClickListener { showLicenseDialog() }

        startGlitch()
        refresh()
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

    private fun renderChips() {
        val gamesChip = findViewById<TextView>(R.id.chip_games)
        val machlatorChip = findViewById<TextView>(R.id.chip_machlator)
        val winlatorChip = findViewById<TextView>(R.id.chip_winlator)
        gamesChip.text = getString(R.string.chip_games, games.size)
        val machlator = EmulatorDetector.findMachlator(this)
        machlatorChip.text = if (machlator != null) getString(R.string.chip_machlator_ok)
        else getString(R.string.chip_machlator_no)
        machlatorChip.setTextColor(getColor(if (machlator != null) R.color.neon_cyan else R.color.text_dim))
        val winlator = GameLauncher.resolveWinlator(this, prefs)
        winlatorChip.text = if (winlator != null) getString(R.string.chip_winlator_ok)
        else getString(R.string.chip_winlator_no)
        winlatorChip.setTextColor(getColor(if (winlator != null) R.color.neon_yellow else R.color.text_dim))
    }

    private fun refresh() {
        if (StorageAccess.has(this)) {
            scan()
        } else {
            statusText.text = getString(R.string.status_no_storage)
        }
    }

    private fun scan() {
        if (scanPending) return
        scanPending = true
        statusText.text = getString(R.string.status_scanning)
        scanExecutor.execute {
            val found = if (StorageAccess.has(this)) GameFinder.findGames(this) else emptyList()
            runOnUiThread {
                games = found
                scanPending = false
                adapter.submit(found)
                emptyHint.visibility = if (found.isEmpty()) View.VISIBLE else View.GONE
                statusText.text = when {
                    !StorageAccess.has(this) -> getString(R.string.status_no_storage)
                    found.isEmpty() -> getString(R.string.status_game_missing)
                    else -> getString(R.string.status_games_found, found.size)
                }
                renderChips()
                findViewById<RecyclerView>(R.id.games_grid).scheduleLayoutAnimation()
            }
        }
    }

    private fun openDetails(game: GameEntry) {
        val intent = Intent(this, DetailsActivity::class.java)
            .putExtra("path", game.id)
        startActivity(intent)
    }

    private fun onPlayClicked(game: GameEntry?) {
        if (!StorageAccess.has(this)) {
            ToastCompat.show(this, getString(R.string.toast_need_storage))
            requestStorageAccess()
            return
        }
        when (GameLauncher.launch(this, prefs, game)) {
            LaunchResult.Launched -> maybeDeviceWarning()
            LaunchResult.NoStorage -> {
                ToastCompat.show(this, getString(R.string.toast_need_storage))
                requestStorageAccess()
            }
            LaunchResult.NoEngine -> showEngineMissingDialog()
            LaunchResult.Failed -> ToastCompat.show(this, getString(R.string.toast_launch_failed))
        }
    }

    private fun showEngineMissingDialog() {
        AlertDialog.Builder(this, R.style.DialogCyberpunk)
            .setTitle(R.string.missing_title)
            .setMessage(R.string.missing_any_message)
            .setPositiveButton(R.string.missing_download_github) { _, _ ->
                try {
                    startActivity(
                        Intent(
                            Intent.ACTION_VIEW,
                            android.net.Uri.parse(UpdateCheck.MACHLATOR_RELEASES_URL)
                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                } catch (_: Exception) {
                    ToastCompat.show(this, getString(R.string.toast_no_browser))
                }
            }
            .setNeutralButton(R.string.missing_download_play) { _, _ ->
                EmulatorDetector.openPlayStore(this, "com.bruteforce.winlator")
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun maybeCheckUpdates() {
        if (updateDialogShown) return
        val checks = mutableListOf<Pair<String, String?>>()
        val machlator = EmulatorDetector.findMachlator(this)
        if (machlator != null) {
            checks.add("machlator" to WinlatorUpdate.installedVersion(this, machlator.packageName))
        }
        val winlatorPkg = prefs.emulatorPackage
        if (EmulatorDetector.isInstalled(this, winlatorPkg)) {
            checks.add("winlator" to WinlatorUpdate.installedVersion(this, winlatorPkg))
        }
        if (checks.isEmpty()) return
        scanExecutor.execute {
            for ((which, current) in checks) {
                val repo = if (which == "machlator") UpdateCheck.MACHLATOR_REPO else UpdateCheck.WINLATOR_REPO
                val latest = UpdateCheck.fetchLatestVersion(repo) ?: continue
                val installed = current ?: continue
                if (!UpdateCheck.isOlder(installed, latest)) continue
                runOnUiThread {
                    if (updateDialogShown || isFinishing || isDestroyed) return@runOnUiThread
                    updateDialogShown = true
                    val url = UpdateCheck.releasesUrl(repo)
                    AlertDialog.Builder(this, R.style.DialogCyberpunk)
                        .setTitle(getString(R.string.update_title_generic, which.replaceFirstChar { it.uppercase() }))
                        .setMessage(getString(R.string.update_message_generic, installed, latest))
                        .setPositiveButton(R.string.update_download) { _, _ ->
                            try {
                                startActivity(
                                    Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            } catch (_: Exception) {
                                ToastCompat.show(this, getString(R.string.toast_no_browser))
                            }
                        }
                        .setNegativeButton(R.string.cancel, null)
                        .show()
                }
                break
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
                        android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                        android.net.Uri.parse("package:$packageName")
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (_: Exception) {
                try {
                    startActivity(
                        Intent(android.provider.Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                } catch (_: Exception) {
                    ToastCompat.show(this, getString(R.string.toast_storage_failed))
                }
            }
        } else {
            androidx.core.app.ActivityCompat.requestPermissions(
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

    private fun showSettingsDialog() {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 0)
        }

        val packageInput = makeInput(container, getString(R.string.hint_package), prefs.emulatorPackage)
        val activityInput = makeInput(container, getString(R.string.hint_activity), prefs.emulatorActivity)
        val containerInput = makeInput(
            container,
            getString(R.string.hint_container),
            if (prefs.containerId >= 0) prefs.containerId.toString() else "-1"
        )
        val driveInput = makeInput(container, getString(R.string.hint_drive), prefs.driveLetter)
        val engineInput = makeInput(container, getString(R.string.hint_engine), prefs.engine)
        val exeInput = makeInput(container, getString(R.string.hint_exe), prefs.exePath)
        val extrasInput = makeInput(container, getString(R.string.hint_extras), prefs.customExtras)

        val gamepadBox = android.widget.CheckBox(this).apply {
            text = getString(R.string.hint_gamepad)
            isChecked = prefs.virtualGamepad
            setPadding(0, 16, 0, 0)
        }
        container.addView(gamepadBox)

        AlertDialog.Builder(this, R.style.DialogCyberpunk)
            .setTitle(R.string.settings_title)
            .setView(container)
            .setPositiveButton(R.string.save) { _, _ ->
                prefs.emulatorPackage = packageInput.text.toString().trim()
                prefs.emulatorActivity = activityInput.text.toString().trim()
                prefs.containerId = containerInput.text.toString().trim().toIntOrNull() ?: -1
                prefs.driveLetter = driveInput.text.toString().trim().ifEmpty { "D" }
                prefs.engine = engineInput.text.toString().trim().lowercase()
                    .takeIf { it == "auto" || it == "machlator" || it == "winlator" } ?: "auto"
                prefs.exePath = exeInput.text.toString().trim()
                prefs.customExtras = extrasInput.text.toString().trim()
                prefs.virtualGamepad = gamepadBox.isChecked
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun makeInput(parent: android.widget.LinearLayout, hint: String, value: String): android.widget.EditText {
        val input = android.widget.EditText(this)
        input.hint = hint
        input.setText(value)
        input.setSingleLine(true)
        parent.addView(input)
        return input
    }

    companion object {
        private const val REQUEST_STORAGE = 1
    }
}
