package com.bexa.pubgbooster

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.os.Build
import android.os.Bundle
import android.os.StatFs
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.Locale

class MainActivity : Activity() {
    private val background = Color.rgb(5, 5, 7)
    private val panelColor = Color.rgb(19, 20, 23)
    private val silver = Color.rgb(232, 234, 238)
    private val muted = Color.rgb(145, 149, 157)
    private val green = Color.rgb(45, 220, 119)
    private val prefs by lazy { getSharedPreferences("booster_state", Context.MODE_PRIVATE) }

    private lateinit var boostButton: LightningToggleView
    private lateinit var stateLabel: TextView
    private lateinit var ramUsed: TextView
    private lateinit var ramFree: TextView
    private lateinit var temperature: TextView
    private lateinit var deviceState: TextView
    private lateinit var powerState: TextView
    private lateinit var pubgState: TextView
    private lateinit var storageState: TextView
    private lateinit var gameActionLabel: TextView
    private lateinit var fpsCapabilityLabel: TextView
    private lateinit var fpsProfileLabel: TextView

    private data class GamePackage(val id: String, val label: String)
    private val supportedGames = listOf(
        "com.tencent.igfit",
        "com.tencent.ig",
        "com.pubg.imobile",
        "com.pubg.krmobile",
        "com.vng.pubgmobile",
        "com.rekoo.pubgm",
        "com.tencent.iglite"
    )
    private var detectedGame: GamePackage? = null
    private var boostActive = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        boostActive = prefs.getBoolean("boost_active", false)
        window.statusBarColor = background
        window.navigationBarColor = background
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_LOW_PROFILE or View.SYSTEM_UI_FLAG_LAYOUT_STABLE

        val scroll = ScrollView(this).apply {
            setBackgroundColor(this@MainActivity.background)
            isFillViewport = true
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(18), dp(22), dp(18), dp(18))
            setBackgroundColor(this@MainActivity.background)
        }
        scroll.addView(content)
        setContentView(scroll)

        content.addView(text("PUBG BOOSTER", 27, silver, true, Gravity.CENTER))
        content.addView(text("LIGHTWEIGHT • SAFE MODE", 10, muted, true, Gravity.CENTER), margin(0, 3, 0, 12))

        stateLabel = text("", 13, muted, true, Gravity.CENTER)
        content.addView(stateLabel, margin(0, 0, 0, 3))

        boostButton = LightningToggleView(this).apply {
            isActive = boostActive
            contentDescription = "BOOST holatini almashtirish"
            setOnClickListener { toggleBoost() }
        }
        content.addView(boostButton, LinearLayout.LayoutParams(dp(236), dp(236)).apply {
            gravity = Gravity.CENTER
            topMargin = dp(2)
            bottomMargin = dp(16)
        })

        content.addView(text("QURILMA MA’LUMOTLARI", 12, muted, true, Gravity.START), margin(2, 0, 0, 5))
        val rowOne = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        ramUsed = text("--", 21, silver, true)
        ramFree = text("--", 21, silver, true)
        rowOne.addView(infoCard("RAM ISHLATILISHI", ramUsed), weightedCard())
        rowOne.addView(infoCard("BO‘SH RAM", ramFree), weightedCard())
        content.addView(rowOne)

        val rowTwo = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        temperature = text("--", 21, silver, true)
        deviceState = text("--", 18, green, true)
        rowTwo.addView(infoCard("HARORAT", temperature), weightedCard())
        rowTwo.addView(infoCard("QURILMA HOLATI", deviceState), weightedCard())
        content.addView(rowTwo)

        powerState = text("--", 17, silver, true)
        content.addView(infoCard("ENERGIYA TEJASH HOLATI", powerState), margin(0, 3, 0, 0))

        pubgState = text("--", 18, silver, true)
        content.addView(infoCard("PUBG / PUBG FLASH", pubgState), margin(0, 5, 0, 0))

        val gameActions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        gameActions.addView(actionButton("O‘YINNI OCHISH") { launchDetectedGame() }, weightedCard())
        gameActions.addView(actionButton("PUBG SOZLAMALARI") { openDetectedGameSettings() }, weightedCard())
        content.addView(gameActions, margin(0, 3, 0, 0))

        val systemActions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        systemActions.addView(actionButton("ENERGIYA SOZLAMALARI") { openBatterySettings() }, weightedCard())
        systemActions.addView(actionButton("EKRAN SOZLAMALARI") { openDisplaySettings() }, weightedCard())
        content.addView(systemActions, margin(0, 3, 0, 0))

        content.addView(text("FPS PROFILI", 12, muted, true, Gravity.START), margin(2, 12, 0, 5))
        fpsCapabilityLabel = text("--", 12, silver, true)
        content.addView(infoCard("EKRAN IMKONIYATI", fpsCapabilityLabel), margin(0, 2, 0, 0))
        fpsProfileLabel = text("--", 11, muted)
        content.addView(fpsProfileLabel, margin(3, 7, 3, 2))
        val fpsRows = listOf(listOf(30, 40, 60), listOf(90, 120))
        fpsRows.forEach { row ->
            val rowLayout = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            row.forEach { fps ->
                val button = actionButton("$fps FPS") { selectFpsProfile(fps) }
                button.isEnabled = fps <= getMaximumDisplayHz() + 0.5f
                rowLayout.addView(button, weightedCard())
            }
            if (row.size < 3) {
                rowLayout.addView(View(this), LinearLayout.LayoutParams(0, dp(1), (3 - row.size).toFloat()))
            }
            content.addView(rowLayout, margin(0, 1, 0, 0))
        }
        content.addView(actionButton("EKRAN YANGILANISHINI SOZLASH") { openDisplaySettings() }, margin(3, 3, 3, 0))

        gameActionLabel = text("BOOST: PUBG uchun tayyorgarlik holatini kuzatadi. Quvvat tejashni o‘chirish va ekran yangilanishini tekshirish tizim sozlamalarida bajariladi. Root bo‘lmasa boshqa ilovaning CPU/GPU/RAM resurslarini majburan o‘zgartirib bo‘lmaydi.", 10, muted)
        content.addView(gameActionLabel, margin(3, 7, 3, 0))

        storageState = text("--", 12, muted)
        content.addView(storageState, margin(2, 10, 2, 0))
        content.addView(text("OWNER AZAMJONOV", 18, silver, true, Gravity.CENTER), margin(0, 22, 0, 0))
        content.addView(text("PUBG BOOSTER", 10, muted, true, Gravity.CENTER), margin(0, 2, 0, 0))
        refreshDashboard()
    }

    override fun onResume() {
        super.onResume()
        if (::boostButton.isInitialized) refreshDashboard()
    }

    private fun toggleBoost() {
        boostActive = !boostActive
        prefs.edit().putBoolean("boost_active", boostActive).apply()
        boostButton.isActive = boostActive
        boostButton.invalidate()
        refreshDashboard()
        if (boostActive) prepareGameSession()
        else gameActionLabel.text = "BOOST o‘chirildi. Monitoring to‘xtatildi; telefon sozlamalari o‘zgartirilmadi."
    }

    private fun prepareGameSession() {
        val game = detectedGame
        if (game == null) {
            gameActionLabel.text = "PUBG topilmadi. O‘yin o‘rnatilganini tekshiring. BOOST monitoring rejimida qoldi."
            return
        }

        val powerManager = getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
        if (powerManager.isPowerSaveMode) {
            gameActionLabel.text = "ENERGIYA TEJASH YOQILGAN. Uni o‘chiring, BEXA'ga qayting va BOOST tugmasini qayta bosing."
            openBatterySettings()
            return
        }

        if (Build.VERSION.SDK_INT >= 29 && powerManager.currentThermalStatus >= 3) {
            gameActionLabel.text = "TELEFON JUDA QIZIGAN. O‘yinni hozir ochmaymiz. Qurilmani sovuting, so‘ng BOOST'ni qayta bosing."
            return
        }

        gameActionLabel.text = "TAYYOR: PUBG ishga tushirilmoqda. BEXA oynasi yopiladi va o‘zining UI resurslarini bo‘shatadi. Android boshqa ilovalar RAM'ini majburan tozalamaydi."
        launchDetectedGame()
    }

    private fun refreshDashboard() {
        val manager = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memory = ActivityManager.MemoryInfo()
        manager.getMemoryInfo(memory)

        val totalMb = memory.totalMem / 1024L / 1024L
        val freeMb = memory.availMem / 1024L / 1024L
        val usedPercent = if (totalMb > 0) ((totalMb - freeMb).coerceAtLeast(0) * 100 / totalMb) else 0
        ramUsed.text = "$usedPercent%"
        ramFree.text = formatMemory(freeMb)

        val battery = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val rawTemp = battery?.getIntExtra(android.os.BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
        temperature.text = if (rawTemp > 0) String.format(Locale.US, "%.1f°C", rawTemp / 10f) else "N/A"

        val powerManager = getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
        val saverEnabled = powerManager.isPowerSaveMode
        val hot = if (Build.VERSION.SDK_INT >= 29) powerManager.currentThermalStatus >= 3 else false
        val critical = hot || memory.lowMemory
        deviceState.text = if (critical) "QIZIYAPTI / RAM KAM" else "YAXSHI"
        deviceState.setTextColor(if (critical) Color.rgb(255, 177, 64) else green)
        powerState.text = if (saverEnabled) "YOQILGAN — PUBG UCHUN O‘CHIRING" else "O‘CHIRILGAN — YAXSHI"
        powerState.setTextColor(if (saverEnabled) Color.rgb(255, 177, 64) else green)
        if (boostActive && saverEnabled) {
            gameActionLabel.text = "ENERGIYA TEJASH YOQILGAN. Uni o‘chirish uchun ENERGIYA SOZLAMALARI tugmasini bosing."
        } else if (boostActive && critical) {
            gameActionLabel.text = "QURILMA QIZIGAN yoki RAM kam. Telefon sovishini kuting va keraksiz ilovalarni o‘zingiz yoping."
        }

        detectedGame = supportedGames.firstNotNullOfOrNull { packageId ->
            try {
                val launchIntent = packageManager.getLaunchIntentForPackage(packageId)
                if (launchIntent == null) null else {
                    val appInfo = packageManager.getApplicationInfo(packageId, 0)
                    GamePackage(packageId, packageManager.getApplicationLabel(appInfo).toString())
                }
            } catch (_: Exception) { null }
        }
        pubgState.text = detectedGame?.let { "TOPILDI: ${it.label}" } ?: "O‘RNATILMAGAN"
        pubgState.setTextColor(if (detectedGame != null) green else muted)

        val stat = StatFs(filesDir.absolutePath)
        val freeStorage = stat.availableBytes / 1024L / 1024L / 1024L
        storageState.text = "ICHKI XOTIRA: $freeStorage GB bo‘sh  •  ANDROID ${Build.VERSION.RELEASE}"
        refreshFpsProfileUi()
        stateLabel.text = if (boostActive) "BOOST ACTIVE" else "BOOST READY"
        stateLabel.setTextColor(if (boostActive) green else muted)
    }

    private fun getMaximumDisplayHz(): Float {
        val display = windowManager.defaultDisplay
        return try {
            display.supportedModes.maxOfOrNull { it.refreshRate } ?: display.refreshRate
        } catch (_: Exception) {
            display.refreshRate
        }
    }

    private fun selectFpsProfile(fps: Int) {
        val maximumHz = getMaximumDisplayHz()
        if (fps > maximumHz + 0.5f) {
            gameActionLabel.text = "$fps FPS profili tanlanmadi: ekran maksimal ${maximumHz.toInt()} Hz ni qo‘llaydi."
            return
        }
        prefs.edit().putInt("fps_profile", fps).apply()
        refreshFpsProfileUi()
        gameActionLabel.text = "$fps FPS profil tavsiyasi saqlandi. Bu PUBG ichidagi FPS limitini o‘zgartirmaydi; faqat qurilma ekraniga mos profilni belgilaydi."
    }

    private fun refreshFpsProfileUi() {
        val maximumHz = getMaximumDisplayHz()
        val selected = prefs.getInt("fps_profile", minOf(60, maximumHz.toInt().coerceAtLeast(30)))
        fpsCapabilityLabel.text = String.format(Locale.US, "Maksimal %.0f Hz • Joriy %.0f Hz", maximumHz, windowManager.defaultDisplay.refreshRate)
        fpsProfileLabel.text = "TANLANGAN PROFIL: $selected FPS  •  Yuqori Hz ekranni yangilash chastotasi; PUBG FPS kafolati emas."
    }

    private fun launchDetectedGame() {
        val game = detectedGame
        if (game == null) {
            gameActionLabel.text = "PUBG topilmadi. O‘yin o‘rnatilganini tekshiring."
            return
        }
        packageManager.getLaunchIntentForPackage(game.id)?.let { intent ->
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                startActivity(intent)
                finish()
            } catch (_: Exception) {
                gameActionLabel.text = "PUBG ishga tushmadi. O‘yinni telefon menyusidan ochib ko‘ring."
            }
        }
    }

    private fun openBatterySettings() {
        try {
            startActivity(Intent(android.provider.Settings.ACTION_BATTERY_SAVER_SETTINGS))
        } catch (_: Exception) {
            startActivity(Intent(android.provider.Settings.ACTION_SETTINGS))
        }
        gameActionLabel.text = "Energiya tejash rejimini o‘chiring. Bu sozlama telefonning o‘yin paytidagi quvvat cheklovini kamaytirishi mumkin."
    }

    private fun openDisplaySettings() {
        try {
            startActivity(Intent(android.provider.Settings.ACTION_DISPLAY_SETTINGS))
        } catch (_: Exception) {
            startActivity(Intent(android.provider.Settings.ACTION_SETTINGS))
        }
        gameActionLabel.text = "Ekran sozlamalarida mavjud bo‘lsa, eng yuqori yangilanish chastotasini tanlang. Bu FPS kafolati emas."
    }

    private fun openDetectedGameSettings() {
        val game = detectedGame
        if (game == null) {
            gameActionLabel.text = "Avval PUBG yoki PUBG FLASH o‘rnating."
            return
        }
        val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = android.net.Uri.parse("package:${game.id}")
        }
        startActivity(intent)
        gameActionLabel.text = "Battery bo‘limida Unrestricted mavjud bo‘lsa, tanlang. Bu sozlama qurilmaga qarab farq qiladi."
    }

    private fun actionButton(label: String, action: () -> Unit) = TextView(this).apply {
        text = label
        textSize = 11f
        gravity = Gravity.CENTER
        setTextColor(silver)
        typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        setPadding(dp(8), dp(13), dp(8), dp(13))
        background = android.graphics.drawable.GradientDrawable().apply {
            setColor(panelColor)
            cornerRadius = dp(13).toFloat()
            setStroke(dp(1), Color.rgb(55, 58, 64))
        }
        isClickable = true
        isFocusable = true
        setOnClickListener { action() }
    }

    private fun formatMemory(mb: Long): String =
        if (mb >= 1024) String.format(Locale.US, "%.1f GB", mb / 1024f) else "$mb MB"

    private fun infoCard(title: String, value: TextView): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(13), dp(12), dp(10), dp(12))
            this.background = android.graphics.drawable.GradientDrawable().apply {
                setColor(panelColor)
                cornerRadius = dp(17).toFloat()
                setStroke(dp(1), Color.rgb(45, 47, 52))
            }
            addView(text(title, 10, muted, true))
            addView(value, margin(0, 5, 0, 0))
        }

    private fun weightedCard() = LinearLayout.LayoutParams(0, dp(84), 1f).apply {
        setMargins(dp(3), dp(3), dp(3), dp(3))
    }

    private fun text(
        value: String,
        size: Int,
        color: Int,
        bold: Boolean = false,
        gravityValue: Int = Gravity.START
    ) = TextView(this).apply {
        text = value
        textSize = size.toFloat()
        setTextColor(color)
        gravity = gravityValue
        if (bold) typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        includeFontPadding = true
        setLineSpacing(dp(2).toFloat(), 1f)
    }

    private fun margin(left: Int, top: Int, right: Int, bottom: Int) =
        LinearLayout.LayoutParams(-1, -2).apply {
            setMargins(dp(left), dp(top), dp(right), dp(bottom))
        }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private inner class LightningToggleView(context: Context) : View(context) {
        private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val boltPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = android.graphics.Typeface.create("sans-serif-condensed", android.graphics.Typeface.BOLD)
        }
        var isActive = false

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val cx = width / 2f
            val cy = height / 2f
            val radius = minOf(width, height) * 0.43f
            ringPaint.style = Paint.Style.STROKE
            ringPaint.strokeWidth = dp(3).toFloat()
            ringPaint.color = if (isActive) green else silver
            canvas.drawCircle(cx, cy, radius, ringPaint)
            ringPaint.strokeWidth = dp(1).toFloat()
            ringPaint.color = Color.rgb(65, 68, 74)
            canvas.drawCircle(cx, cy, radius - dp(10), ringPaint)

            val bolt = Path().apply {
                moveTo(cx + radius * 0.12f, cy - radius * 0.63f)
                lineTo(cx - radius * 0.34f, cy + radius * 0.02f)
                lineTo(cx - radius * 0.02f, cy + radius * 0.02f)
                lineTo(cx - radius * 0.17f, cy + radius * 0.58f)
                lineTo(cx + radius * 0.37f, cy - radius * 0.12f)
                lineTo(cx + radius * 0.06f, cy - radius * 0.12f)
                close()
            }
            boltPaint.color = if (isActive) green else Color.WHITE
            canvas.drawPath(bolt, boltPaint)

            labelPaint.color = silver
            labelPaint.textSize = dp(20).toFloat()
            canvas.drawText(if (isActive) "BOOST ON" else "BOOST", cx, cy + radius * 0.78f, labelPaint)
        }
    }
}
