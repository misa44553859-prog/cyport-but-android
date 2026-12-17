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

        val boostBtn = findViewById<Button>(R.id.boost_button)
        boostBtn.setOnClickListener {
            val freed = Performance.boost(this)
            val after = Performance.ram(this)
            ToastCompat.show(this, getString(R.string.perf_boost_done, freed, after.freeMb))
            findViewById<TextView>(R.id.perf_ram).text =
                getString(R.string.perf_ram_state, after.usedMb, after.totalMb, after.freeMb)
        }

        findViewById<Button>(R.id.perf_back).setOnClickListener { finish() }
    }
}
