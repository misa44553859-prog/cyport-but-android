package com.cyberpunk.launcher

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs
    private lateinit var statusText: TextView
    private lateinit var playButton: Button

    private val scanExecutor = Executors.newSingleThreadExecutor()
    private var gameFound: GameFinder.Found? = null
    private var macGameFound: GameFinder.MacFound? = null
    private var gameScanPending = false
    private var updateDialogShown = false
    private var deviceDialogShown = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        prefs = Prefs(this)

        statusText = findViewById(R.id.status_text)
        playButton = findViewById(R.id.play_button)
        val settingsButton = findViewById<Button>(R.id.settings_button)

        playButton.setOnClickListener { launchGame() }
        settingsButton.setOnClickListener { showSettingsDialog() }
        findViewById<TextView>(R.id.license_text).setOnClickListener { showLicenseDialog() }

        refreshStatus()
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
        maybeCheckWinlatorVersion()
    }

    private fun hasStorageAccess(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE) ==
                PackageManager.PERMISSION_GRANTED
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

    private fun startGameScan() {
        if (gameScanPending) return
        gameScanPending = true
        scanExecutor.execute {
            val result = GameFinder.find(this)
            val mac = GameFinder.findMacGame(this)
            runOnUiThread {
                gameFound = result
                macGameFound = mac
                gameScanPending = false
                renderStatus()
            }
        }
    }

    private fun refreshStatus() {
        if (hasStorageAccess()) startGameScan() else renderStatus()
    }

    private fun renderStatus() {
        val machlator = EmulatorDetector.findMachlator(this)
        val installed = EmulatorDetector.installed(this)
        val configured = EmulatorDetector.isInstalled(this, prefs.emulatorPackage)
        val engineLine = when (prefs.engine) {
            "machlator" -> getString(R.string.status_engine_machlator)
            "winlator" -> getString(R.string.status_engine_winlator)
            else -> getString(
                R.string.status_engine_auto,
                machlator?.displayName ?: getString(R.string.engine_none),
                if (configured || installed.isNotEmpty()) "Winlator" else getString(R.string.engine_none)
            )
        }
        val emulator = when {
            configured -> getString(R.string.status_ready, prefs.emulatorPackage)
            installed.isNotEmpty() -> getString(
                R.string.status_detected,
                installed.joinToString { it.displayName }
            )
            machlator != null -> getString(R.string.status_ready, machlator.displayName)
            else -> getString(R.string.status_missing)
        }
        val game = when {
            !hasStorageAccess() -> getString(R.string.status_no_storage)
            gameScanPending -> getString(R.string.status_scanning)
            else -> {
                val found = gameFound
                val macGame = macGameFound
                when {
                    found != null -> getString(R.string.status_game_found, found.exe.absolutePath)
                    macGame != null -> getString(
                        R.string.status_mac_game_found,
                        macGame.appBundle.name
                    )
                    else -> getString(R.string.status_game_missing)
                }
            }
        }
        statusText.text = "$engineLine\n$emulator\n$game"
        playButton.isEnabled = true
        playButton.alpha = if (configured || installed.isNotEmpty() || machlator != null) 1f else 0.55f
    }

    private fun maybeCheckWinlatorVersion() {
        if (updateDialogShown) return
        val installed = EmulatorDetector.installed(this)
        if (installed.isEmpty()) return
        scanExecutor.execute {
            val latest = WinlatorUpdate.fetchLatestVersion()
            if (latest == null) return@execute
            val packageName = if (EmulatorDetector.isInstalled(this, prefs.emulatorPackage)) {
                prefs.emulatorPackage
            } else {
                installed.first().packageName
            }
            val current = WinlatorUpdate.installedVersion(this, packageName) ?: return@execute
            if (!WinlatorUpdate.isOlder(current, latest)) return@execute
            runOnUiThread {
                if (updateDialogShown || isFinishing || isDestroyed) return@runOnUiThread
                updateDialogShown = true
                AlertDialog.Builder(this, R.style.DialogCyberpunk)
                    .setTitle(R.string.update_title)
                    .setMessage(getString(R.string.update_message, current, latest))
                    .setPositiveButton(R.string.update_download) { _, _ ->
                        WinlatorUpdate.openGithubReleases(this)
                    }
                    .setNegativeButton(R.string.cancel, null)
                    .show()
            }
        }
    }

    private fun showWinlatorMissingDialog() {
        AlertDialog.Builder(this, R.style.DialogCyberpunk)
            .setTitle(R.string.missing_title)
            .setMessage(R.string.missing_message)
            .setPositiveButton(R.string.missing_download_github) { _, _ ->
                WinlatorUpdate.openGithubReleases(this)
            }
            .setNeutralButton(R.string.missing_download_play) { _, _ ->
                EmulatorDetector.openPlayStore(this, "com.bruteforce.winlator")
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun showMachlatorMissingDialog() {
        AlertDialog.Builder(this, R.style.DialogCyberpunk)
            .setTitle(R.string.machlator_missing_title)
            .setMessage(R.string.machlator_missing_message)
            .setPositiveButton(R.string.missing_download_github) { _, _ ->
                try {
                    startActivity(
                        Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("https://github.com/K1rAQu/Machlator/releases/latest")
                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                } catch (_: Exception) {
                    ToastCompat.show(this, getString(R.string.toast_no_browser))
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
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

    private fun resolveEmulator(): Pair<String, String>? {
        val pm = packageManager
        if (EmulatorDetector.isInstalled(this, prefs.emulatorPackage)) {
            pm.getLaunchIntentForPackage(prefs.emulatorPackage)?.component?.className?.let {
                return prefs.emulatorPackage to it
            }
            return prefs.emulatorPackage to prefs.emulatorActivity
        }
        EmulatorDetector.installed(this).firstOrNull()?.let { known ->
            pm.getLaunchIntentForPackage(known.packageName)?.component?.className?.let {
                return known.packageName to it
            }
            return known.packageName to known.activityName
        }
        EmulatorDetector.fuzzyFind(this)?.let { return it.packageName to it.activityName }
        return null
    }

    private fun launchGame() {
        val engine = prefs.engine
        val machlator = EmulatorDetector.findMachlator(this)
        val winlator = resolveEmulator()

        val useMachlator = when (engine) {
            "machlator" -> true
            "winlator" -> false
            else -> machlator != null && (macGameFound != null || winlator == null)
        }

        if (useMachlator) {
            if (machlator == null) {
                showMachlatorMissingDialog()
                return
            }
            maybeDeviceWarning()
            try {
                startActivity(
                    packageManager.getLaunchIntentForPackage(machlator.packageName)
                        ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (_: Exception) {
                ToastCompat.show(this, getString(R.string.toast_launch_failed))
            }
            return
        }

        val emulator = winlator
        if (emulator == null) {
            if (machlator != null) {
                maybeDeviceWarning()
                try {
                    startActivity(
                        packageManager.getLaunchIntentForPackage(machlator.packageName)
                            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                } catch (_: Exception) {
                    ToastCompat.show(this, getString(R.string.toast_launch_failed))
                }
            } else {
                showWinlatorMissingDialog()
            }
            return
        }
        val (packageName, activityName) = emulator

        if (!hasStorageAccess()) {
            ToastCompat.show(this, getString(R.string.toast_need_storage))
            requestStorageAccess()
            return
        }

        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setClassName(packageName, activityName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)

        val containerId = prefs.containerId
        if (containerId >= 0) intent.putExtra("container", containerId)

        resolveExePath()?.let { intent.putExtra("exec", it) }

        if (prefs.virtualGamepad) intent.putExtra("inputType", "virtualGamepad")

        prefs.customExtras.trim().takeIf { it.isNotEmpty() }?.let { raw ->
            raw.split(';', '\n').forEach { pair ->
                val kv = pair.split('=', limit = 2)
                if (kv.size == 2 && kv[0].isNotBlank()) {
                    intent.putExtra(kv[0].trim(), kv[1].trim())
                }
            }
        }

        try {
            startActivity(intent)
        } catch (_: Exception) {
            try {
                startActivity(
                    packageManager.getLaunchIntentForPackage(packageName)
                        ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (_: Exception) {
                ToastCompat.show(this, getString(R.string.toast_launch_failed))
            }
        }
    }

    private fun resolveExePath(): String? {
        prefs.exePath.trim().takeIf { it.isNotEmpty() }?.let { return it }
        val found = gameFound ?: return null
        return GameFinder.windowsPath(found.exe, found.root, prefs.driveLetter)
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

        val gamepadBox = CheckBox(this).apply {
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
                refreshStatus()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun showLicenseDialog() {
        AlertDialog.Builder(this, R.style.DialogCyberpunk)
            .setTitle(R.string.license_title)
            .setMessage(R.string.license_text)
            .setPositiveButton(R.string.cancel, null)
            .show()
    }

    private fun makeInput(parent: LinearLayout, hint: String, value: String): EditText {
        val input = EditText(this)
        input.hint = hint
        input.setText(value)
        input.setSingleLine(true)
        parent.addView(input)
        return input
    }

    override fun onDestroy() {
        scanExecutor.shutdown()
        super.onDestroy()
    }

    companion object {
        private const val REQUEST_STORAGE = 1
    }
}
