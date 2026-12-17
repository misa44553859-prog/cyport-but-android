package com.cyberpunk.launcher

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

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

    private fun refreshStatus() {
        val installed = EmulatorDetector.installed(this)
        val configured = EmulatorDetector.isInstalled(this, prefs.emulatorPackage)
        statusText.text = when {
            configured -> getString(R.string.status_ready, prefs.emulatorPackage)
            installed.isNotEmpty() -> getString(
                R.string.status_detected,
                installed.joinToString { it.displayName }
            )
            else -> getString(R.string.status_missing)
        }
        playButton.isEnabled = configured || installed.isNotEmpty()
    }

    private fun launchGame() {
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

        val exePath = prefs.exePath.trim()
        if (exePath.isNotEmpty()) intent.putExtra("exec", exePath)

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
        val exeInput = makeInput(container, getString(R.string.hint_exe), prefs.exePath)

        AlertDialog.Builder(this, R.style.DialogCyberpunk)
            .setTitle(R.string.settings_title)
            .setView(container)
            .setPositiveButton(R.string.save) { _, _ ->
                prefs.emulatorPackage = packageInput.text.toString().trim()
                prefs.emulatorActivity = activityInput.text.toString().trim()
                prefs.containerId = containerInput.text.toString().trim().toIntOrNull() ?: -1
                prefs.exePath = exeInput.text.toString().trim()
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
