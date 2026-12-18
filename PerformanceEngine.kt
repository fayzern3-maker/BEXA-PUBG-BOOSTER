package com.bexa.pubgbooster

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs

/**
 * Reads public Android device signals and converts them into conservative,
 * actionable recommendations. It does not claim to tune CPU/GPU clocks.
 */
class PerformanceEngine(private val context: Context) {

    data class Snapshot(
        val totalRamMb: Long,
        val usedRamMb: Long,
        val availableRamMb: Long,
        val ramUsagePercent: Int,
        val lowMemory: Boolean,
        val batteryTemperatureC: Float?,
        val thermalStatus: Int?,
        val powerSaveMode: Boolean,
        val freeStorageMb: Long?,
        val batteryPercent: Int?,
        val charging: Boolean,
        val thermalHeadroom: Float?,
        val ramState: String,
        val thermalState: String,
        val recommendations: List<String>
    )

    fun capture(): Snapshot {
        val activityManager =
            context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memory = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memory)

        val total = memory.totalMem.coerceAtLeast(0L)
        val available = memory.availMem.coerceIn(0L, total)
        val used = (total - available).coerceAtLeast(0L)
        val percent = if (total > 0L) {
            ((used * 100L) / total).toInt().coerceIn(0, 100)
        } else 0

        val batteryIntent = context.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )
        val rawTemperature = batteryIntent?.getIntExtra(
            BatteryManager.EXTRA_TEMPERATURE,
            -1
        ) ?: -1
        val batteryTemperature = if (rawTemperature >= 0) rawTemperature / 10f else null

        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val batteryPercent = if (level >= 0 && scale > 0) {
            ((level * 100) / scale).coerceIn(0, 100)
        } else null
        val charging =
            (batteryIntent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0) != 0

        val freeStorageMb = try {
            StatFs(Environment.getDataDirectory().path).availableBytes / MB
        } catch (ignored: Exception) {
            null
        }

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val thermal = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            powerManager.currentThermalStatus
        } else {
            null
        }

        // Predictive thermal signal (Android 11+): 1.0 means throttling is expected.
        val headroom = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                powerManager.getThermalHeadroom(10).takeIf { !it.isNaN() }
            } catch (ignored: Exception) {
                null
            }
        } else null

        val powerSave = powerManager.isPowerSaveMode
        val ramState = when {
            memory.lowMemory || available < 250L * MB -> "Juda kam"
            available < 450L * MB -> "Kam"
            available < 800L * MB -> "O‘rtacha"
            else -> "Yetarli"
        }
        val thermalState = when (thermal) {
            PowerManager.THERMAL_STATUS_NONE -> "Normal"
            PowerManager.THERMAL_STATUS_LIGHT -> "Yengil"
            PowerManager.THERMAL_STATUS_MODERATE -> "O‘rtacha"
            PowerManager.THERMAL_STATUS_SEVERE -> "Yuqori"
            PowerManager.THERMAL_STATUS_CRITICAL,
            PowerManager.THERMAL_STATUS_EMERGENCY,
            PowerManager.THERMAL_STATUS_SHUTDOWN -> "Juda yuqori"
            else -> "Android termal ma’lumoti mavjud emas"
        }

        val tips = buildList {
            if (memory.lowMemory || available < 450L * MB) {
                add("RAM bosimi yuqori: o‘yindan oldin og‘ir ilovalarni o‘zingiz yoping.")
            }
            if (powerSave) {
                add("Battery Saver yoqilgan: u unumdorlikni cheklashi mumkin. Zaryad yetarli bo‘lsa, o‘yin oldidan o‘chirib ko‘ring.")
            }
            if (thermal != null && thermal >= PowerManager.THERMAL_STATUS_MODERATE) {
                add("Telefon qizigan: sovishini kuting, zaryad olayotganda o‘ynamang va g‘ilofni yechib ko‘ring.")
            }
            if (batteryTemperature != null && batteryTemperature >= 42f) {
                add("Batareya harorati baland: o‘yinni to‘xtatib, telefonni sovuting.")
            }
            if (headroom != null && headroom >= 0.85f) {
                add("Telefon tez orada tezligini pasaytirishi (throttling) mumkin: o‘yinni boshlashdan oldin sovishini kuting.")
            }
            if (freeStorageMb != null && freeStorageMb < 4096L) {
                add("Ichki xotira kam (${freeStorageMb} MB bo‘sh): kamida 4–5 GB bo‘sh joy qoldiring, aks holda qotishlar ko‘payishi mumkin.")
            }
            if (batteryPercent != null && batteryPercent < 20 && !charging) {
                add("Zaryad kam ($batteryPercent%): quvvat tejash tizimi unumdorlikni pasaytirishi mumkin.")
            }
            if (charging) {
                add("Telefon zaryadlanmoqda: zaryad paytida qizish oshadi. Imkon bo‘lsa, o‘ynashdan oldin zaryadlovchini uzing.")
            }
            if (isEmpty()) {
                add("Hozircha Android signallarida jiddiy RAM yoki termal ogohlantirish yo‘q.")
                add("PUBG ichida mavjud eng past grafik va eng yuqori ruxsat etilgan FPS rejimini tanlang.")
            }
            if (batteryTemperature == null) {
                add("Harorat sensori qiymati olinmadi; telefon issiqligini qo‘l bilan ham tekshiring.")
            }
            add("BEXA boshqa ilovalar RAM’ini majburan bo‘shatmaydi va CPU/GPU chastotasini o‘zgartirmaydi.")
        }

        return Snapshot(
            totalRamMb = total / MB,
            usedRamMb = used / MB,
            availableRamMb = available / MB,
            ramUsagePercent = percent,
            lowMemory = memory.lowMemory,
            batteryTemperatureC = batteryTemperature,
            thermalStatus = thermal,
            powerSaveMode = powerSave,
            freeStorageMb = freeStorageMb,
            batteryPercent = batteryPercent,
            charging = charging,
            thermalHeadroom = headroom,
            ramState = ramState,
            thermalState = thermalState,
            recommendations = tips
        )
    }

    companion object {
        private const val MB = 1024L * 1024L
    }
}
