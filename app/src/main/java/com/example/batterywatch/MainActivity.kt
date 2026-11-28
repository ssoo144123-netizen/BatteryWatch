package com.example.batterywatch

import android.app.Activity
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.os.BatteryManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var infoText: TextView
    private val handler = Handler(Looper.getMainLooper())

    private var prevTotal = 0L
    private val prevProc = HashMap<Int, Long>()

    private val refreshMs = 5000L

    private val ticker = object : Runnable {
        override fun run() {
            refresh()
            handler.postDelayed(this, refreshMs)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        infoText = TextView(this).apply {
            textSize = 15f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.DKGRAY)
            setPadding(32, 32, 32, 32)
        }

        val scroll = ScrollView(this).apply { addView(infoText) }
        setContentView(scroll)
    }

    override fun onResume() {
        super.onResume()
        prevTotal = 0L
        prevProc.clear()
        handler.post(ticker)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(ticker)
    }

    private fun refresh() {
        val battery = readBattery()
        val cpuReport = readCpuReport()
        infoText.text = battery + "\n\n" + cpuReport
    }

    private fun readBattery(): String {
        val intent = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            ?: return "اطلاعات باتری در دسترس نیست"

        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        val temp = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10.0
        val volt = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)

        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
        val percent = if (scale > 0) level * 100 / scale else -1

        return buildString {
            appendLine("🔋 باتری: $percent%")
            appendLine("🌡 دما: ${temp}°C")
            appendLine("⚡ ولتاژ: ${volt} mV")
            append(if (charging) "🔌 در حال شارژ" else "📉 در حال تخلیه")
        }
    }

    private fun readCpuReport(): String {
        val total = ProcessMonitor.totalCpuTicks()
        val procs = ProcessMonitor.readProcesses()

        val totalDelta = total - prevTotal
        val usage = ArrayList<Pair<String, Long>>()

        if (prevTotal != 0L && totalDelta > 0) {
            for ((pid, info) in procs) {
                val before = prevProc[pid] ?: continue
                val delta = info.cpuTicks - before
                if (delta > 0) {
                    usage.add(info.name to delta * 100 / totalDelta)
                }
            }
        }

        prevTotal = total
        prevProc.clear()
        procs.forEach { (pid, info) -> prevProc[pid] = info.cpuTicks }

        val sorted = usage.sortedByDescending { it.second }.take(10)

        return buildString {
            appendLine("🔥 پردازه‌های پرمصرف CPU (۵ ثانیه‌ی اخیر):")
            if (sorted.isEmpty()) {
                appendLine("در حال جمع‌آوری داده... ۵ ثانیه صبر کنید")
            } else {
                sorted.forEach { (name, pct) ->
                    appendLine("• $name : $pct%")
                }
            }
        }
    }
}
