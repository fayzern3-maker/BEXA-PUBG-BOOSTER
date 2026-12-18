package com.bexa.pubgbooster

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.content.res.ColorStateList
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import java.util.Locale
import java.text.SimpleDateFormat
import java.util.Date

class MainActivity : Activity() {
    private lateinit var statusText: TextView
    private lateinit var ramValueText: TextView
    private lateinit var ramProgress: ProgressBar
    private lateinit var temperatureValueText: TextView
    private lateinit var thermalValueText: TextView
    private lateinit var powerValueText: TextView
    private lateinit var recommendationsText: TextView
    private lateinit var selectedGameText: TextView
    private lateinit var selectedProfileText: TextView
    private lateinit var launchButton: Button
    private lateinit var readinessText: TextView
    private lateinit var readinessProgress: ProgressBar

    private var selectedPackage: String? = null
    private var selectedLabel: String? = null
    private var selectedProfile = GameProfile.STABLE

    private val preferences by lazy {
        getSharedPreferences("bexa_settings", MODE_PRIVATE)
    }
    private val performanceEngine by lazy { PerformanceEngine(this) }
    private val sessionHistory by lazy { SessionHistory(this) }

    private val bg = Color.rgb(12, 13, 16)
    private val panel = Color.rgb(27, 29, 34)
    private val silver = Color.rgb(205, 210, 220)
    private val muted = Color.rgb(145, 151, 162)
    private val accent = Color.rgb(185, 193, 207)
    private val warning = Color.rgb(235, 169, 82)
    private val danger = Color.rgb(224, 105, 105)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        selectedPackage = preferences.getString(KEY_GAME_PACKAGE, null)
        selectedLabel = preferences.getString(KEY_GAME_LABEL, null)
        selectedProfile = GameProfile.fromId(
            preferences.getString(KEY_PROFILE, GameProfile.STABLE.id)
        )
        buildUi()
        refreshStatus()
        updateGameSelection()
        updateProfileSelection()
    }

    override fun onResume() {
        super.onResume()
        if (::statusText.isInitialized) {
            val completed = sessionHistory.finishPending()
            updateGameSelection()
            refreshStatus()
            if (completed != null) {
                statusText.text = "Oxirgi o‘yin sessiyasi qayd etildi: " +
                    "${formatDuration(completed.durationMillis)}\n\n${statusText.text}"
            }
        }
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(dp(20), dp(28), dp(20), dp(20))
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(content)

        content.addView(text("BEXA", 15f, silver, true))
        content.addView(text("PUBG BOOSTER", 27f, Color.WHITE, true))
        content.addView(text(
            "${Build.MANUFACTURER.uppercase(Locale.ROOT)} ${Build.MODEL}  •  ANDROID ${Build.VERSION.RELEASE}",
            11f, muted, false
        ).apply { setPadding(0, dp(5), 0, dp(20)) })

        content.addView(sectionTitle("DEVICE HEALTH DASHBOARD"))
        content.addView(buildDashboard())
        statusText = text("Qurilma ma’lumotlari olinmoqda…", 12f, muted, false)
        content.addView(card(statusText))

        content.addView(sectionTitle("TAVSIYALAR"))
        recommendationsText = text("Tavsiyalar yuklanmoqda…", 13f, silver, false)
        content.addView(card(recommendationsText))

        content.addView(sectionTitle("O‘YIN OLDIDAN TEKSHIRUV"))
        content.addView(buildReadinessChecklist())

        content.addView(sectionTitle("GAME PROFILE"))
        selectedProfileText = text("", 14f, silver, false)
        content.addView(card(selectedProfileText))
        content.addView(button("PROFILNI TANLASH") { chooseProfile() })

        content.addView(sectionTitle("GAME MODE"))
        selectedGameText = text("O‘yin tanlanmagan", 14f, silver, false)
        content.addView(card(selectedGameText))
        content.addView(button("O‘RNATILGAN O‘YINNI TANLASH") { chooseGame() })
        launchButton = button("TANLANGAN O‘YINNI ISHGA TUSHIRISH") { launchSelectedGame() }
        launchButton.isEnabled = false
        content.addView(launchButton)

        content.addView(sectionTitle("SESSIYALAR TARIXI"))
        content.addView(card(text(
            "O‘yin ishga tushirilgandan keyin ilovaga qaytganingizda taxminiy sessiya davomiyligi saqlanadi.",
            12f, muted, false
        )))
        content.addView(button("SESSIYALAR TARIXINI KO‘RISH") { showSessionHistory() })

        content.addView(sectionTitle("PUBG SOZLAMALARI (KAM RAMLI QURILMALAR)"))
        content.addView(card(text(
            "Kam RAMli qurilmalar (masalan, 3 GB RAMli Redmi 9C) uchun yengil sozlamalar. O‘yin versiyasi va mavjud grafik "
                + "opsiyalariga qarab nomlar farq qilishi mumkin.",
            12f, muted, false
        )))
        content.addView(button("TAVSIYA ETILGAN SOZLAMALARNI KO‘RISH") {
            showDeviceGuide()
        })

        content.addView(sectionTitle("ANDROID SOZLAMALARI"))
        content.addView(button("BATTERY SAVER SOZLAMALARI") {
            openSettings(Settings.ACTION_BATTERY_SAVER_SETTINGS)
        })
        content.addView(button("ILOVA MA’LUMOTLARI") {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = android.net.Uri.parse("package:$packageName")
            }
            try {
                startActivity(intent)
            } catch (error: Exception) {
                statusText.text = "Sozlamalar ekranini ochib bo‘lmadi."
            }
        })

        content.addView(card(text(
            "Profil faqat o‘yin ichida qo‘llash uchun tavsiyalar beradi. BEXA grafik sozlamalarni " +
                "o‘zi o‘zgartirmaydi, fon ilovalarini majburan yopmaydi, CPU/GPU chastotasiga " +
                "aralashmaydi va PUBG fayllarini tahrirlamaydi.",
            12f, muted, false
        )).apply {
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(18) }
        })

        content.addView(button("HOLATNI YANGILASH") { refreshStatus() }.apply {
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(14) }
        })

        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun buildReadinessChecklist(): LinearLayout {
        val panelView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundedBackground(panel, 16)
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }

        readinessText = text("Tayyorlik: 0/4", 13f, silver, true)
        panelView.addView(readinessText)

        readinessProgress = ProgressBar(
            this, null, android.R.attr.progressBarStyleHorizontal
        ).apply {
            max = 4
            progress = 0
            progressTintList = ColorStateList.valueOf(accent)
            progressBackgroundTintList = ColorStateList.valueOf(Color.rgb(55, 58, 66))
        }
        panelView.addView(readinessProgress, LinearLayout.LayoutParams(-1, dp(7)).apply {
            topMargin = dp(8)
            bottomMargin = dp(8)
        })

        val items = listOf(
            "Keraksiz og‘ir ilovalarni o‘zim yopdim" to KEY_CHECK_APPS,
            "Telefon zaryad olayotgani yo‘q" to KEY_CHECK_CHARGING,
            "Telefon qizib ketmagan" to KEY_CHECK_COOL,
            "Internet aloqasi barqaror" to KEY_CHECK_NETWORK
        )
        items.forEach { (label, key) ->
            val check = CheckBox(this).apply {
                text = label
                textSize = 12f
                setTextColor(silver)
                buttonTintList = ColorStateList.valueOf(accent)
                isChecked = preferences.getBoolean(key, false)
                setOnCheckedChangeListener { _, checked ->
                    preferences.edit().putBoolean(key, checked).apply()
                    updateReadiness()
                }
            }
            panelView.addView(check)
        }

        panelView.addView(button("TEKSHIRUVNI QAYTA BOSHLASH") {
            items.forEach { (_, key) -> preferences.edit().putBoolean(key, false).apply() }
            for (index in 0 until panelView.childCount) {
                (panelView.getChildAt(index) as? CheckBox)?.isChecked = false
            }
            updateReadiness()
        }.apply {
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply {
                topMargin = dp(6)
            }
        })

        updateReadiness()
        return panelView
    }

    private fun updateReadiness() {
        if (!::readinessText.isInitialized || !::readinessProgress.isInitialized) return
        val keys = listOf(
            KEY_CHECK_APPS, KEY_CHECK_CHARGING, KEY_CHECK_COOL, KEY_CHECK_NETWORK
        )
        val completed = keys.count { preferences.getBoolean(it, false) }
        readinessProgress.progress = completed
        readinessText.text = "Tayyorlik: $completed/4"
        readinessText.setTextColor(if (completed == 4) accent else silver)
    }

    private fun buildDashboard(): LinearLayout {
        val dashboard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundedBackground(panel, 18)
            setPadding(dp(16), dp(15), dp(16), dp(15))
        }

        val ramHeader = row()
        ramHeader.addView(text("RAM ISHLATILISHI", 11f, muted, true),
            LinearLayout.LayoutParams(0, -2, 1f))
        ramValueText = text("--%", 18f, silver, true)
        ramHeader.addView(ramValueText)
        dashboard.addView(ramHeader)

        ramProgress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = 0
            progressTintList = ColorStateList.valueOf(accent)
            progressBackgroundTintList = ColorStateList.valueOf(Color.rgb(55, 58, 66))
            minimumHeight = dp(8)
        }
        dashboard.addView(ramProgress, LinearLayout.LayoutParams(-1, dp(8)).apply {
            topMargin = dp(9)
            bottomMargin = dp(16)
        })

        val metrics = row()
        temperatureValueText = metric("--°C")
        thermalValueText = metric("--")
        powerValueText = metric("--")
        metrics.addView(metricContainer(temperatureValueText), LinearLayout.LayoutParams(0, -2, 1f))
        metrics.addView(metricContainer(thermalValueText), LinearLayout.LayoutParams(0, -2, 1f).apply {
            leftMargin = dp(8)
        })
        metrics.addView(metricContainer(powerValueText), LinearLayout.LayoutParams(0, -2, 1f).apply {
            leftMargin = dp(8)
        })
        dashboard.addView(metrics)
        return dashboard
    }

    private fun refreshStatus() {
        val snapshot = performanceEngine.capture()
        val batteryTemp = snapshot.batteryTemperatureC?.let {
            String.format(Locale.US, "%.1f°C", it)
        } ?: "Mavjud emas"

        ramValueText.text = "${snapshot.ramUsagePercent}%"
        ramProgress.progress = snapshot.ramUsagePercent
        ramProgress.progressTintList = ColorStateList.valueOf(when {
            snapshot.ramUsagePercent >= 90 -> danger
            snapshot.ramUsagePercent >= 75 -> warning
            else -> accent
        })
        temperatureValueText.text = batteryTemp
        temperatureValueText.setTextColor(when {
            snapshot.batteryTemperatureC == null -> silver
            snapshot.batteryTemperatureC >= 45f -> danger
            snapshot.batteryTemperatureC >= 40f -> warning
            else -> silver
        })
        thermalValueText.text = when {
            snapshot.thermalStatus == null -> "N/A"
            else -> snapshot.thermalState
        }
        thermalValueText.setTextColor(if (snapshot.thermalStatus != null &&
            snapshot.thermalStatus >= android.os.PowerManager.THERMAL_STATUS_MODERATE) warning else silver)
        powerValueText.text = if (snapshot.powerSaveMode) "ON" else "OFF"
        powerValueText.setTextColor(if (snapshot.powerSaveMode) warning else silver)

        statusText.text =
            "RAM jami: ${snapshot.totalRamMb} MB\n" +
            "RAM band: ${snapshot.usedRamMb} MB\n" +
            "RAM mavjud: ${snapshot.availableRamMb} MB (${snapshot.ramState})\n" +
            "Android termal holati: ${snapshot.thermalState}\n" +
            "Batareya harorati: $batteryTemp\n" +
            "Battery Saver: ${if (snapshot.powerSaveMode) "Yoqilgan" else "O‘chiq"}\n" +
            "Zaryad: ${snapshot.batteryPercent?.let { "$it%" } ?: "Mavjud emas"}" +
            "${if (snapshot.charging) " (zaryadlanmoqda)" else ""}\n" +
            "Ichki xotira bo‘sh: ${snapshot.freeStorageMb?.let { "$it MB" } ?: "Mavjud emas"}"

        recommendationsText.text = snapshot.recommendations.joinToString(
            separator = "\n\n",
            prefix = "• "
        )
    }

    private fun metric(value: String): TextView =
        text(value, 13f, silver, true)

    private fun metricContainer(value: TextView): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = roundedBackground(Color.rgb(36, 39, 46), 12)
        setPadding(dp(9), dp(9), dp(7), dp(9))
        val label = when (value) {
            temperatureValueText -> "BATTERY TEMP"
            thermalValueText -> "THERMAL"
            else -> "BATTERY SAVER"
        }
        addView(text(label, 9f, muted, true))
        addView(value)
    }

    private fun row() = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = android.view.Gravity.CENTER_VERTICAL
    }

    private fun roundedBackground(color: Int, radiusDp: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radiusDp).toFloat()
    }

    private fun chooseProfile() {
        val profiles = GameProfile.values()
        val names = profiles.map { it.title }.toTypedArray()
        android.app.AlertDialog.Builder(this)
            .setTitle("O‘yin profilini tanlang")
            .setSingleChoiceItems(names, profiles.indexOf(selectedProfile)) { dialog, which ->
                selectedProfile = profiles[which]
                preferences.edit().putString(KEY_PROFILE, selectedProfile.id).apply()
                updateProfileSelection()
                dialog.dismiss()
            }
            .setNegativeButton("Bekor qilish", null)
            .show()
    }

    private fun updateProfileSelection() {
        selectedProfileText.text =
            "${selectedProfile.title}\n${selectedProfile.description}\n\n" +
            "Grafika tavsiyasi: ${selectedProfile.graphicsAdvice}\n" +
            "FPS tavsiyasi: ${selectedProfile.fpsAdvice}"
    }

    private fun chooseGame() {
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val pm = packageManager
        val activities = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(
                launcherIntent,
                PackageManager.ResolveInfoFlags.of(0L)
            )
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(launcherIntent, 0)
        }

        val candidates = activities
            .filter { it.activityInfo.packageName != packageName }
            .distinctBy { it.activityInfo.packageName }
            .sortedBy { it.loadLabel(pm).toString().lowercase(Locale.getDefault()) }

        if (candidates.isEmpty()) {
            statusText.text = "Ishga tushiriladigan ilovalar topilmadi."
            return
        }

        val labels = candidates.map { it.loadLabel(pm).toString() }.toTypedArray()
        android.app.AlertDialog.Builder(this)
            .setTitle("O‘yinni tanlang")
            .setItems(labels) { _, index ->
                val info = candidates[index]
                selectedPackage = info.activityInfo.packageName
                selectedLabel = labels[index]
                preferences.edit()
                    .putString(KEY_GAME_PACKAGE, selectedPackage)
                    .putString(KEY_GAME_LABEL, selectedLabel)
                    .apply()
                updateGameSelection()
            }
            .setNegativeButton("Bekor qilish", null)
            .show()
    }

    private fun updateGameSelection() {
        val label = selectedLabel
        selectedGameText.text = if (label.isNullOrBlank()) {
            "O‘yin tanlanmagan"
        } else {
            "Tanlangan o‘yin: $label"
        }
        val pkg = selectedPackage
        val launchable = !pkg.isNullOrBlank() &&
            packageManager.getLaunchIntentForPackage(pkg) != null
        if (!label.isNullOrBlank() && !launchable) {
            selectedGameText.text =
                "Tanlangan o‘yin ($label) topilmadi yoki o‘chirilgan. Qayta tanlang."
        }
        launchButton.isEnabled = launchable
        launchButton.alpha = if (launchable) 1f else 0.4f
    }

    private fun launchSelectedGame() {
        val pkg = selectedPackage ?: return
        val launchIntent = packageManager.getLaunchIntentForPackage(pkg)
        if (launchIntent == null) {
            selectedPackage = null
            selectedLabel = null
            preferences.edit().remove(KEY_GAME_PACKAGE).remove(KEY_GAME_LABEL).apply()
            updateGameSelection()
            statusText.text = "Ilova o‘chirilgan yoki ishga tushirish mavjud emas. O‘yinni qayta tanlang."
            return
        }

        val snapshot = performanceEngine.capture()
        val hot = (snapshot.thermalStatus != null &&
            snapshot.thermalStatus >= android.os.PowerManager.THERMAL_STATUS_MODERATE) ||
            (snapshot.thermalHeadroom != null && snapshot.thermalHeadroom >= 0.95f)
        if (hot) {
            android.app.AlertDialog.Builder(this)
                .setTitle("Telefon qizigan")
                .setMessage("Termal holat: ${snapshot.thermalState}. Telefon tezligini pasaytirishi mumkin. O‘yinni boshlashdan oldin telefonni sovutish tavsiya etiladi.")
                .setPositiveButton("Baribir davom etish") { _, _ -> launchGameTracked(launchIntent, snapshot) }
                .setNegativeButton("Bekor qilish", null)
                .show()
        } else {
            launchGameTracked(launchIntent, snapshot)
        }
    }

    private fun launchGameTracked(launchIntent: Intent, snapshot: PerformanceEngine.Snapshot) {
        sessionHistory.begin(
            gameName = selectedLabel ?: "Tanlangan o‘yin",
            profileName = selectedProfile.title,
            ramUsagePercent = snapshot.ramUsagePercent,
            batteryTemperatureC = snapshot.batteryTemperatureC
        )
        try {
            startActivity(launchIntent)
        } catch (ignored: Exception) {
            sessionHistory.cancelPending()
            statusText.text = "O‘yinni ishga tushirib bo‘lmadi. Ilova qayta tanlang yoki uning holatini tekshiring."
        }
    }

    private fun showSessionHistory() {
        val entries = sessionHistory.getEntries()
        if (entries.isEmpty()) {
            android.app.AlertDialog.Builder(this)
                .setTitle("Sessiyalar tarixi")
                .setMessage("Hozircha saqlangan sessiya yo‘q. O‘yinni BEXA orqali ishga tushiring, so‘ng BEXA ilovasiga qayting.")
                .setPositiveButton("YOPISH", null)
                .show()
            return
        }

        val formatter = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
        val summary = entries.asReversed().mapIndexed { index, entry ->
            val temperature = entry.batteryTemperatureC?.let {
                String.format(Locale.getDefault(), "%.1f°C", it)
            } ?: "N/A"
            "${index + 1}. ${entry.gameName}\n" +
                "${formatter.format(Date(entry.startedAt))} • ${formatDuration(entry.durationMillis)}\n" +
                "Profil: ${entry.profileName} • RAM: ${entry.ramUsagePercent}% • Batareya: $temperature"
        }.joinToString("\n\n")

        android.app.AlertDialog.Builder(this)
            .setTitle("OXIRGI ${entries.size} TA SESSIYA")
            .setMessage(summary)
            .setPositiveButton("YOPISH", null)
            .setNeutralButton("TARIXNI TOZALASH") { _, _ ->
                android.app.AlertDialog.Builder(this)
                    .setTitle("Tarixni tozalash")
                    .setMessage("Barcha saqlangan sessiyalar o‘chirilsinmi?")
                    .setNegativeButton("BEKOR", null)
                    .setPositiveButton("O‘CHIRISH") { _, _ ->
                        sessionHistory.clear()
                    }
                    .show()
            }
            .show()
    }

    private fun formatDuration(durationMillis: Long): String {
        val totalSeconds = durationMillis / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) "${hours} soat ${minutes} daqiqa"
        else if (minutes > 0L) "${minutes} daqiqa ${seconds} soniya"
        else "${seconds} soniya"
    }

    private fun showDeviceGuide() {
        val guideText = """
            GRAFIKA
            • Graphics: Smooth / Engil.
            • Frame Rate: o‘yinda ruxsat etilgan eng yuqori barqaror qiymatni tanlang.
            • Anti-Aliasing: OFF.
            • Shadows: OFF, agar mavjud bo‘lsa.
            • Auto-adjust graphics: ON, agar FPS keskin tushsa.

            ANDROID
            • O‘yin oldidan og‘ir ilovalarni o‘zingiz yoping.
            • Battery Saver: o‘yin paytida OFF; bu rejim ishlashni cheklashi mumkin.
            • Ekran yorqinligi: qulay darajada, odatda 40–60%.
            • Telefonni zaryad olayotganda o‘ynamang va qizib ketsa tanaffus qiling.
            • Ichki xotirada kamida 4–5 GB bo‘sh joy qoldirishga harakat qiling.

            INTERNET
            • Barqaror Wi-Fi yoki kuchli mobil tarmoqdan foydalaning.
            • Signal zaif bo‘lsa, tarmoqni almashtirib ko‘ring.
            • Keraksiz VPN/proxy ishlatmang.

            MUHIM
            Redmi 9C (Helio G35 / PowerVR GE8320) kabi kam quvvatli qurilmalarda 60 FPS kafolatlanmaydi.
            O‘yinda 60 FPS tanlovi ko‘rinmasa, BEXA uni majburan yoqa olmaydi.
            Maqsad — barqaror ishlash va qizishni kamaytirish, FPS qulfini chetlab
            o‘tish emas. Grafik menyudagi variantlar PUBG versiyasiga qarab farq qiladi.
        """.trimIndent()

        val guideView = TextView(this).apply {
            text = guideText
            textSize = 13f
            setTextColor(silver)
            setPadding(dp(18), dp(12), dp(18), dp(12))
        }
        val scrollView = ScrollView(this).apply {
            addView(guideView)
            isFillViewport = true
        }
        android.app.AlertDialog.Builder(this)
            .setTitle("PUBG — TAVSIYALAR")
            .setView(scrollView)
            .setPositiveButton("TUSHUNDIM", null)
            .show()
    }

    private fun openSettings(action: String) {
        try {
            startActivity(Intent(action))
        } catch (ignored: Exception) {
            try {
                startActivity(Intent(Settings.ACTION_SETTINGS))
            } catch (error: Exception) {
                statusText.text = "Sozlamalar ekranini ochib bo‘lmadi."
            }
        }
    }

    private fun sectionTitle(value: String) = text(value, 12f, muted, true).apply {
        setPadding(0, dp(20), 0, dp(8))
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean): TextView =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(0, dp(4), 0, dp(4))
        }

    private fun card(child: View): LinearLayout = LinearLayout(this).apply {
        background = roundedBackground(panel, 14)
        setPadding(dp(16), dp(14), dp(16), dp(14))
        addView(child)
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) }
    }

    private fun button(label: String, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(65, 69, 78))
            isAllCaps = false
            setOnClickListener { action() }
        }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val KEY_GAME_PACKAGE = "selected_game_package"
        private const val KEY_GAME_LABEL = "selected_game_label"
        private const val KEY_PROFILE = "selected_game_profile"
        private const val KEY_CHECK_APPS = "readiness_close_apps"
        private const val KEY_CHECK_CHARGING = "readiness_not_charging"
        private const val KEY_CHECK_COOL = "readiness_device_cool"
        private const val KEY_CHECK_NETWORK = "readiness_network_stable"
    }
}
