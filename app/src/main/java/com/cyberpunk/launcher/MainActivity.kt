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
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs
    private lateinit var statusText: TextView
    private lateinit var playButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        prefs = Prefs(this)

        statusText = findViewById(R.id.status_text)
        playButton = findViewById(R.id.play_button)
        val settingsButton = findViewById<Button>(R.id.settings_button)

        playButton.setOnClickListener { launchGame() }
        settingsButton.setOnClickListener { showSettingsDialog() }

        refreshStatus()
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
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
                    Toast.makeText(this, R.string.toast_storage_failed, Toast.LENGTH_LONG).show()
                }
            }
        } else {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE),
                1
            )
        }
    }

    private fun refreshStatus() {
        val installed = EmulatorDetector.installed(this)
        val configured = EmulatorDetector.isInstalled(this, prefs.emulatorPackage)
        val emulator = when {
            configured -> getString(R.string.status_ready, prefs.emulatorPackage)
            installed.isNotEmpty() -> getString(
                R.string.status_detected,
                installed.joinToString { it.displayName }
            )
            else -> getString(R.string.status_missing)
        }
        val game = when {
            !hasStorageAccess() -> getString(R.string.status_no_storage)
            else -> {
                val found = GameFinder.find(this)
                if (found != null) getString(R.string.status_game_found, found.exe.absolutePath)
                else getString(R.string.status_game_missing)
            }
        }
        statusText.text = "$emulator\n$game"
        playButton.isEnabled = configured || installed.isNotEmpty()
    }

    private fun resolveExePath(): String? {
        prefs.exePath.trim().takeIf { it.isNotEmpty() }?.let { return it }
        val found = GameFinder.find(this) ?: return null
        return GameFinder.windowsPath(found.exe, found.root, prefs.driveLetter)
    }

    private fun launchGame() {
        if (!hasStorageAccess()) {
            Toast.makeText(this, R.string.toast_need_storage, Toast.LENGTH_LONG).show()
            requestStorageAccess()
            return
        }

        val packageName: String
        val activityName: String
        if (EmulatorDetector.isInstalled(this, prefs.emulatorPackage)) {
            packageName = prefs.emulatorPackage
            activityName = prefs.emulatorActivity
        } else {
            val found = EmulatorDetector.installed(this).firstOrNull()
            if (found == null) {
                Toast.makeText(this, R.string.toast_no_emulator, Toast.LENGTH_LONG).show()
                EmulatorDetector.openPlayStore(this, "com.bruteforce.winlator")
                return
            }
            packageName = found.packageName
            activityName = found.activityName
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
                Toast.makeText(this, R.string.toast_launch_failed, Toast.LENGTH_LONG).show()
            }
        }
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
                prefs.exePath = exeInput.text.toString().trim()
                prefs.customExtras = extrasInput.text.toString().trim()
                prefs.virtualGamepad = gamepadBox.isChecked
                refreshStatus()
            }
            .setNegativeButton(R.string.cancel, null)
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
}
