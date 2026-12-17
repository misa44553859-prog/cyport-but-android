package com.cyberpunk.launcher

import android.app.ActivityManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class SettingsActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        prefs = Prefs(this)

        val accentRow = findViewById<LinearLayout>(R.id.accent_row)
        val selected = AccentTheme.color(this, prefs)
        Prefs.ACCENTS.forEach { (name, hex) ->
            val swatch = View(this)
            val color = try {
                android.graphics.Color.parseColor(hex)
            } catch (_: Exception) {
                return@forEach
            }
            swatch.layoutParams = LinearLayout.LayoutParams(64, 64).apply {
                marginEnd = 16
            }
            swatch.setBackgroundColor(color)
            swatch.alpha = if (color == selected) 1f else 0.4f
            swatch.setOnClickListener {
                prefs.accent = name
                renderAccentRow()
                ToastCompat.show(this, getString(R.string.settings_accent_set))
            }
            accentRow.addView(swatch)
        }

        val device = findViewById<TextView>(R.id.device_info)
        val report = DeviceCheck.report(this)
        val vulkan = try {
            val pm = packageManager
            if (pm.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_VERSION, 0x401000)) "1.3+"
            else if (pm.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_VERSION)) "есть"
            else "не найден"
        } catch (_: Exception) {
            "неизвестно"
        }
        val am = getSystemService(ACTIVITY_SERVICE) as ActivityManager
        val cores = Runtime.getRuntime().availableProcessors()
        device.text = getString(
            R.string.settings_device_info,
            Build.MODEL ?: "?",
            "Android ${Build.VERSION.RELEASE ?: "??"} (API ${Build.VERSION.SDK_INT})",
            report.hardware.ifEmpty { Build.SOC_MODEL ?: "?" },
            "${report.totalRamGb.toInt()} ГБ",
            "$cores ядер",
            vulkan
        )

        val vaultEmail = findViewById<android.widget.EditText>(R.id.vault_email)
        val vaultPassword = findViewById<android.widget.EditText>(R.id.vault_password)
        val vaultKey = findViewById<android.widget.EditText>(R.id.vault_key)
        val vaultState = findViewById<TextView>(R.id.vault_state)
        fun renderVaultState() {
            val saved = LicenseVault.load(this)
            vaultState.text = if (saved == null) {
                getString(R.string.vault_state_stored, "пусто")
            } else {
                getString(R.string.vault_state_stored, saved.email.ifBlank { "без email" })
            }
        }
        LicenseVault.load(this)?.let {
            vaultEmail.setText(it.email)
            vaultKey.setText(it.key)
        }
        renderVaultState()

        findViewById<Button>(R.id.vault_save).setOnClickListener {
            LicenseVault.save(
                this,
                GogLicense(
                    email = vaultEmail.text.toString().trim(),
                    password = vaultPassword.text.toString(),
                    key = vaultKey.text.toString().trim()
                )
            )
            vaultPassword.setText("")
            renderVaultState()
            ToastCompat.show(this, getString(R.string.vault_saved))
        }

        findViewById<Button>(R.id.vault_copy).setOnClickListener {
            val saved = LicenseVault.load(this)
            if (saved == null) {
                ToastCompat.show(this, getString(R.string.vault_empty))
            } else {
                val text = buildString {
                    if (saved.email.isNotBlank()) append(saved.email)
                    if (saved.password.isNotBlank()) append("\n" + saved.password)
                    if (saved.key.isNotBlank()) append("\n" + saved.key)
                }
                val cm = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
                cm.setPrimaryClip(android.content.ClipData.newPlainText("gog", text))
                ToastCompat.show(this, getString(R.string.vault_copied))
            }
        }

        findViewById<Button>(R.id.vault_clear).setOnClickListener {
            LicenseVault.clear(this)
            vaultEmail.setText("")
            vaultPassword.setText("")
            vaultKey.setText("")
            renderVaultState()
            ToastCompat.show(this, getString(R.string.vault_cleared))
        }

        findViewById<TextView>(R.id.link_machlator).setOnClickListener {
            try {
                startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(UpdateCheck.MACHLATOR_RELEASES_URL))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (_: Exception) {
                ToastCompat.show(this, getString(R.string.toast_no_browser))
            }
        }
        findViewById<TextView>(R.id.link_license).setOnClickListener {
            AlertDialog.Builder(this, R.style.DialogCyberpunk)
                .setTitle(R.string.license_title)
                .setMessage(R.string.license_text)
                .setPositiveButton(R.string.cancel, null)
                .show()
        }

        findViewById<TextView>(R.id.link_backup).setOnClickListener { showBackupDialog() }
        findViewById<TextView>(R.id.link_changelog).setOnClickListener { showChangelog() }

        val version = try {
            packageManager.getPackageInfo(packageName, 0).versionName
        } catch (_: Exception) {
            "?"
        }
        findViewById<TextView>(R.id.about_version).text =
            getString(R.string.settings_version, version)

        findViewById<Button>(R.id.settings_back).setOnClickListener { finish() }
    }

    private fun renderAccentRow() {
        recreate()
    }

    private fun showBackupDialog() {
        val options = arrayOf(getString(R.string.backup_export), getString(R.string.backup_import))
        AlertDialog.Builder(this, R.style.DialogCyberpunk)
            .setTitle(R.string.backup_title)
            .setItems(options) { _, which ->
                if (which == 0) exportBackup() else importBackup()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun exportBackup() {
        try {
            val dir = android.os.Environment.getExternalStoragePublicDirectory(
                android.os.Environment.DIRECTORY_DOWNLOADS
            )
            dir.mkdirs()
            val file = java.io.File(dir, "cp2077-launcher-backup.json")
            file.writeText(prefs.exportJson())
            ToastCompat.show(this, getString(R.string.backup_exported, file.absolutePath))
        } catch (_: Exception) {
            ToastCompat.show(this, getString(R.string.backup_failed))
        }
    }

    private fun importBackup() {
        try {
            val file = java.io.File(
                android.os.Environment.getExternalStoragePublicDirectory(
                    android.os.Environment.DIRECTORY_DOWNLOADS
                ),
                "cp2077-launcher-backup.json"
            )
            if (!file.isFile) {
                ToastCompat.show(this, getString(R.string.backup_missing))
                return
            }
            val ok = prefs.importJson(file.readText())
            ToastCompat.show(
                this,
                getString(if (ok) R.string.backup_imported else R.string.backup_failed)
            )
            if (ok) recreate()
        } catch (_: Exception) {
            ToastCompat.show(this, getString(R.string.backup_failed))
        }
    }

    private fun showChangelog() {
        AlertDialog.Builder(this, R.style.DialogCyberpunk)
            .setTitle(R.string.changelog_title)
            .setMessage(R.string.changelog_text)
            .setPositiveButton(R.string.cancel, null)
            .show()
    }
}
