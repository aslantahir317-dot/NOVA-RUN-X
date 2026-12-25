package com.kodturbo

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import android.os.Bundle
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.concurrent.TimeUnit
import kotlin.math.max

class MainActivity : Activity() {
    private lateinit var metrics: TextView
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(9, 15, 35)
        window.navigationBarColor = Color.rgb(9, 15, 35)
        buildScreen()
        refreshMetrics()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(22), dp(20), dp(18))
            setBackgroundColor(Color.rgb(9, 15, 35))
        }

        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val title = TextView(this).apply {
            text = "KOD TURBO"
            textSize = 28f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER_VERTICAL
        }
        content.addView(title)

        val subtitle = TextView(this).apply {
            text = "Cihaz performans paneli • Root gerekmez"
            textSize = 13f
            setTextColor(Color.rgb(170, 185, 215))
            setPadding(0, dp(5), 0, dp(18))
        }
        content.addView(subtitle)

        metrics = TextView(this).apply {
            textSize = 16f
            setTextColor(Color.WHITE)
            setPadding(dp(16), dp(16), dp(16), dp(16))
            setBackgroundColor(Color.rgb(23, 34, 63))
        }
        content.addView(metrics, LinearLayout.LayoutParams(-1, -2))

        status = TextView(this).apply {
            textSize = 13f
            setTextColor(Color.rgb(190, 205, 230))
            setPadding(dp(2), dp(14), dp(2), dp(14))
            text = "Bu uygulama ölçüm yapar; sistemin korumalı işlemlerini zorla değiştirmez."
        }
        content.addView(status)

        content.addView(makeButton("Ölçümleri yenile") { refreshMetrics() })
        content.addView(makeButton("Android ayarlarını aç") {
            openSettings(Intent(Settings.ACTION_SETTINGS))
        })
        content.addView(makeButton("Pil ayarlarını aç") {
            openSettings(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS))
        })
        content.addView(makeButton("Ekran ayarlarını aç") {
            openSettings(Intent(Settings.ACTION_DISPLAY_SETTINGS))
        })

        val note = TextView(this).apply {
            text = "Güvenli kullanım: Güç tasarrufunu kapatmak performansı artırabilir ancak pil daha hızlı tükenebilir. Samsung cihaz bakımında sunulan resmî optimizasyonu kullanabilirsin. Rastgele temizleyici uygulamalar RAM'i sürekli boş tutamaz."
            textSize = 12f
            setTextColor(Color.rgb(150, 165, 195))
            setPadding(0, dp(18), 0, dp(8))
        }
        content.addView(note)

        scroll.addView(content)
        root.addView(scroll)
        setContentView(root)
    }

    private fun makeButton(label: String, action: () -> Unit): Button {
        return Button(this).apply {
            text = label
            isAllCaps = false
            textSize = 15f
            setTextColor(Color.WHITE)
            setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(46, 91, 190)))
            setOnClickListener { action() }
            val params = LinearLayout.LayoutParams(-1, dp(52))
            params.topMargin = dp(9)
            layoutParams = params
        }
    }

    private fun refreshMetrics() {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memory = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memory)

        val stat = StatFs(Environment.getDataDirectory().absolutePath)
        val totalStorage = stat.totalBytes
        val freeStorage = stat.availableBytes

        val batteryIntent = registerReceiver(null, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val battery = if (level >= 0 && scale > 0) level * 100 / scale else -1

        val uptimeMs = android.os.SystemClock.elapsedRealtime()
        val uptimeHours = TimeUnit.MILLISECONDS.toHours(uptimeMs)
        val uptimeMinutes = TimeUnit.MILLISECONDS.toMinutes(uptimeMs) % 60

        metrics.text = buildString {
            appendLine("CANLI CİHAZ DURUMU")
            appendLine()
            appendLine("RAM")
            appendLine("Kullanılabilir: ${formatBytes(memory.availMem)}")
            appendLine("Toplam: ${formatBytes(memory.totalMem)}")
            appendLine("Düşük RAM uyarısı: ${if (memory.lowMemory) "Evet" else "Hayır"}")
            appendLine()
            appendLine("DAHİLİ DEPOLAMA")
            appendLine("Boş alan: ${formatBytes(freeStorage)}")
            appendLine("Toplam: ${formatBytes(totalStorage)}")
            appendLine()
            appendLine("PİL")
            appendLine(if (battery >= 0) "Seviye: %$battery" else "Seviye: Bilinmiyor")
            appendLine()
            append("AÇIK KALMA SÜRESİ")
            appendLine()
            append("${uptimeHours} saat ${uptimeMinutes} dakika")
        }

        status.text = if (memory.lowMemory) {
            "Android düşük bellek bildiriyor. Kullanmadığın uygulamaları normal şekilde kapatıp tekrar kontrol et."
        } else {
            "Ölçüm tamamlandı. Bu değerler anlık sistem bilgisidir; FPS garantisi veya donanım hız aşırtması değildir."
        }
    }

    private fun openSettings(intent: Intent) {
        try {
            startActivity(intent)
        } catch (_: Exception) {
            startActivity(Intent(Settings.ACTION_SETTINGS))
        }
    }

    private fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 MB"
        val mb = bytes.toDouble() / (1024.0 * 1024.0)
        return if (mb >= 1024.0) String.format("%.2f GB", mb / 1024.0)
        else String.format("%.0f MB", mb)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
