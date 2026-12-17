package com.cyberpunk.launcher

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class PerformanceActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_performance)

        val ram = Performance.ram(this)
        val report = DeviceCheck.report(this)
        val preset = Performance.preset(report.totalRamGb)

        findViewById<TextView>(R.id.perf_ram).text =
            getString(R.string.perf_ram_state, ram.usedMb, ram.totalMb, ram.freeMb)

        findViewById<TextView>(R.id.perf_preset_name).text =
            getString(R.string.perf_preset_name, preset.name)
        findViewById<TextView>(R.id.perf_preset_details).text =
            getString(R.string.perf_preset_details, preset.resolutionScale, preset.fpsCap, preset.details)

        findViewById<TextView>(R.id.perf_tips).text = getString(R.string.perf_tips)

        val prefs = Prefs(this)
        val modeBtn = findViewById<Button>(R.id.game_mode_button)
        fun renderMode() {
            modeBtn.text = if (prefs.gameMode) getString(R.string.perf_mode_on) else getString(R.string.perf_mode_off)
        }
        renderMode()
        modeBtn.setOnClickListener {
            prefs.gameMode = !prefs.gameMode
            renderMode()
            ToastCompat.show(
                this,
                if (prefs.gameMode) getString(R.string.perf_mode_enabled) else getString(R.string.perf_mode_disabled)
            )
        }

        val boostBtn = findViewById<Button>(R.id.boost_button)
        boostBtn.setOnClickListener {
            boostBtn.isEnabled = false
            boostBtn.text = getString(R.string.perf_boost_running)
            Thread {
                val freed = Performance.deepBoost(this)
                runOnUiThread {
                    val after = Performance.ram(this)
                    ToastCompat.show(this, getString(R.string.perf_boost_done, freed, after.freeMb))
                    findViewById<TextView>(R.id.perf_ram).text =
                        getString(R.string.perf_ram_state, after.usedMb, after.totalMb, after.freeMb)
                    boostBtn.isEnabled = true
                    boostBtn.text = getString(R.string.perf_boost)
                }
            }.start()
        }

        findViewById<Button>(R.id.perf_back).setOnClickListener { finish() }
    }
}
