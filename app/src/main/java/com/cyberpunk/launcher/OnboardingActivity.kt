package com.cyberpunk.launcher

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat

class OnboardingActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs
    private lateinit var titleView: TextView
    private lateinit var bodyView: TextView
    private lateinit var actionView: TextView
    private lateinit var progressView: TextView
    private lateinit var nextButton: Button
    private var step = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_onboarding)
        prefs = Prefs(this)

        titleView = findViewById(R.id.onboard_step_title)
        bodyView = findViewById(R.id.onboard_step_body)
        actionView = findViewById(R.id.onboard_action)
        progressView = findViewById(R.id.onboard_progress)
        nextButton = findViewById(R.id.onboard_next)

        actionView.setOnClickListener {
            when (step) {
                1 -> if (StorageAccess.has(this)) render() else requestStorageAccess()
                2 -> try {
                    startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse(UpdateCheck.MACHLATOR_RELEASES_URL))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                } catch (_: Exception) {
                    ToastCompat.show(this, getString(R.string.toast_no_browser))
                }
            }
        }
        nextButton.setOnClickListener { advance() }
        render()
    }

    private fun advance() {
        when (step) {
            1 -> if (!StorageAccess.has(this)) {
                requestStorageAccess()
                return
            }
        }
        step++
        if (step > 3) {
            prefs.onboarded = true
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        } else {
            render()
        }
    }

    override fun onResume() {
        super.onResume()
        if (step == 1 || step == 2) render()
    }

    private fun render() {
        val machlator = EmulatorDetector.findMachlator(this)
        when (step) {
            0 -> {
                titleView.text = getString(R.string.onboard_1_title)
                bodyView.text = getString(R.string.onboard_1_body)
                actionView.visibility = View.GONE
                nextButton.text = getString(R.string.onboard_next)
                progressView.text = getString(R.string.onboard_step_of, 1, 3)
            }
            1 -> {
                titleView.text = getString(R.string.onboard_2_title)
                bodyView.text = getString(R.string.onboard_2_body)
                actionView.visibility = View.VISIBLE
                actionView.text = if (StorageAccess.has(this)) getString(R.string.onboard_storage_ok)
                else getString(R.string.onboard_storage_grant)
                nextButton.text = getString(R.string.onboard_next)
                progressView.text = getString(R.string.onboard_step_of, 2, 3)
            }
            else -> {
                titleView.text = getString(R.string.onboard_3_title)
                bodyView.text = getString(R.string.onboard_3_body)
                actionView.visibility = View.VISIBLE
                actionView.text = if (machlator != null) getString(R.string.onboard_machlator_ok, machlator.displayName)
                else getString(R.string.onboard_machlator_get)
                nextButton.text = getString(R.string.onboard_finish)
                progressView.text = getString(R.string.onboard_step_of, 3, 3)
            }
        }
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
                2
            )
        }
    }
}
