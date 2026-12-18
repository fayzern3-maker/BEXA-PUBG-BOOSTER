package com.bexa.pubgbooster

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.os.StatFs
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import java.util.Locale

class MainActivity : Activity() {
    private val dark = Color.rgb(12, 14, 18)
    private val cardColor = Color.rgb(27, 30, 36)
    private val silver = Color.rgb(220, 225, 233)
    private val muted = Color.rgb(150, 158, 170)
    private val accent = Color.rgb(190, 200, 215)
    private lateinit var dashboard: LinearLayout
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = dark
        window.navigationBarColor = dark
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LOW_PROFILE
        val scroll = ScrollView(this)
        dashboard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(28), dp(20), dp(28))
            setBackgroundColor(dark)
        }
        scroll.addView(dashboard)
        setContentView(scroll)
        buildScreen()
        refreshDashboard()
    }

    private fun buildScreen() {
        dashboard.removeAllViews()
        dashboard.addView(label("BEXA", 14, accent, true))
        dashboard.addView(label("PUBG BOOSTER", 28, Color.WHITE, true))
        dashboard.addView(label("${Build.MANUFACTURER} ${Build.MODEL}  •  Android ${Build.VERSION.RELEASE}", 12, muted))
        dashboard.addView(space(22))
        dashboard.addView(label("DEVICE HEALTH", 13, accent, true))
        status = label("Qurilma holati tekshirilmoqda...", 14, silver)
        panel(status)
        dashboard.addView(space(12))
        dashboard.addView(label("PERFORMANCE SNAPSHOT", 13, accent, true))
        val memory = memoryInfo()
        panel(label("RAM: ${memory.first}\nBo‘sh RAM: ${memory.second}", 15, silver))
        panel(label("Ichki xotira: ${storageInfo()}", 15, silver))
        panel(label("Android API: ${Build.VERSION.SDK_INT}\nModel: ${Build.MODEL}", 14, silver))
        dashboard.addView(space(12))
        dashboard.addView(label("GAME LAUNCHER", 13, accent, true))
        panel(label("PUBG Mobile global yoki boshqa o‘rnatilgan nashrni tanlangan ilovalar ro‘yxatidan ishga tushiring.", 13, muted))
        actionButton("PUBG MOBILE'NI ISHGA TUSHIRISH") { launchPubg() }
        actionButton("QURILMANI QAYTA TEKSHIRISH") { refreshDashboard() }
        dashboard.addView(space(12))
        dashboard.addView(label("SAFE OPTIMIZATION", 13, accent, true))
        panel(label("• O‘yin oldidan keraksiz ilovalarni yoping.\n• Batareya quvvati yetarli bo‘lsin.\n• Telefon qizib ketgan bo‘lsa sovishini kuting.\n• Grafikani PUBG ichidagi sozlamalardan moslang.\n• Barqaror FPS uchun fon yuklamasini kamaytiring.", 13, silver))
        dashboard.addView(space(10))
        dashboard.addView(label("Eslatma: ilova tizim yoki PUBG fayllarini o‘zgartirmaydi, root talab qilmaydi va FPSni kafolatlamaydi.", 11, muted))
    }

    private fun refreshDashboard() {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        val total = info.totalMem / 1024L / 1024L
        val free = info.availMem / 1024L / 1024L
        val used = (total - free).coerceAtLeast(0)
        val percent = if (total > 0) used * 100 / total else 0
        val thermal = if (Build.VERSION.SDK_INT >= 29) {
            when (getSystemService(android.os.PowerManager::class.java).currentThermalStatus) {
                0 -> "Normal"
                1 -> "Yengil"
                2 -> "O‘rtacha"
                3 -> "Yuqori"
                4 -> "Jiddiy"
                5 -> "Favqulodda"
                else -> "Noma’lum"
            }
        } else "Android API 29 dan past"
        status.text = "RAM ishlatilishi: $percent% ($used / $total MB)\nBo‘sh RAM: $free MB\nTermal holat: $thermal\nHolat: ${if (info.lowMemory) "RAM kam — fon ilovalarini yoping" else "Me’yoriy"}"
    }

    private fun memoryInfo(): Pair<String, String> {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        val total = info.totalMem / 1024L / 1024L
        val free = info.availMem / 1024L / 1024L
        return "${total} MB" to "${free} MB"
    }

    private fun storageInfo(): String = try {
        val stat = StatFs(filesDir.absolutePath)
        val free = stat.availableBytes / 1024L / 1024L / 1024L
        val total = stat.totalBytes / 1024L / 1024L / 1024L
        "${free} GB bo‘sh / ${total} GB"
    } catch (_: Exception) { "Aniqlanmadi" }

    private fun launchPubg() {
        val knownPackages = listOf(
            "com.tencent.ig",       // Global
            "com.tencent.igfit",    // PUBG MOBILE FLASH
            "com.pubg.imobile",     // BGMI
            "com.pubg.krmobile",    // Korea
            "com.vng.pubgmobile",   // Vietnam
            "com.rekoo.pubgm",      // Taiwan
            "com.tencent.iglite"    // Lite
        )

        val knownIntent = knownPackages.firstNotNullOfOrNull { packageName ->
            try { packageManager.getLaunchIntentForPackage(packageName) } catch (_: Exception) { null }
        }

        val fallbackIntent = if (knownIntent == null) {
            val launcherQuery = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            packageManager.queryIntentActivities(launcherQuery, 0)
                .asSequence()
                .filter { result ->
                    val appName = result.loadLabel(packageManager).toString()
                    appName.contains("PUBG", ignoreCase = true) &&
                        !appName.contains("NEW STATE", ignoreCase = true)
                }
                .mapNotNull { result ->
                    try {
                        packageManager.getLaunchIntentForPackage(result.activityInfo.packageName)
                    } catch (_: Exception) {
                        null
                    }
                }
                .firstOrNull()
        } else null

        val launchIntent = knownIntent ?: fallbackIntent
        if (launchIntent != null) {
            startActivity(launchIntent)
        } else {
            status.text = "PUBG Mobile aniqlanmadi. Global, BGMI, KR, VN, Taiwan yoki Lite versiyasi o‘rnatilganini tekshiring."
        }
    }

    private fun actionButton(title: String, action: () -> Unit) {
        val button = Button(this).apply {
            text = title
            setTextColor(Color.WHITE)
            textSize = 13f
            isAllCaps = false
            setBackgroundColor(Color.rgb(65, 73, 86))
            setOnClickListener { action() }
        }
        dashboard.addView(button, LinearLayout.LayoutParams(-1, dp(52)).apply { topMargin = dp(8) })
    }

    private fun panel(view: View) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(15), dp(14), dp(15), dp(14))
            setBackgroundColor(cardColor)
        }
        box.addView(view)
        dashboard.addView(box, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
    }

    private fun label(value: String, size: Int, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value
            textSize = size.toFloat()
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.START
            setLineSpacing(dp(3).toFloat(), 1f)
        }

    private fun space(height: Int) = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(1, dp(height))
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
