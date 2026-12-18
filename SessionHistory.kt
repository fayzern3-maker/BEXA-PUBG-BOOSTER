package com.bexa.pubgbooster

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Stores a small, bounded history of game launches and approximate foreground
 * session durations. All data stays locally in SharedPreferences.
 */
class SessionHistory(context: Context) {
    private val preferences =
        context.getSharedPreferences("bexa_session_history", Context.MODE_PRIVATE)

    data class Entry(
        val startedAt: Long,
        val durationMillis: Long,
        val gameName: String,
        val profileName: String,
        val ramUsagePercent: Int,
        val batteryTemperatureC: Float?
    )

    fun begin(
        gameName: String,
        profileName: String,
        ramUsagePercent: Int,
        batteryTemperatureC: Float?
    ) {
        preferences.edit().putString(
            KEY_PENDING,
            JSONObject().apply {
                put("startedAt", System.currentTimeMillis())
                put("gameName", gameName)
                put("profileName", profileName)
                put("ramUsagePercent", ramUsagePercent)
                if (batteryTemperatureC == null) put("batteryTemperatureC", JSONObject.NULL)
                else put("batteryTemperatureC", batteryTemperatureC.toDouble())
            }.toString()
        ).apply()
    }

    fun finishPending(): Entry? {
        val raw = preferences.getString(KEY_PENDING, null) ?: return null
        val pending = try {
            JSONObject(raw)
        } catch (ignored: Exception) {
            preferences.edit().remove(KEY_PENDING).apply()
            return null
        }

        val startedAt = pending.optLong("startedAt", 0L)
        val now = System.currentTimeMillis()
        val duration = now - startedAt
        if (startedAt <= 0L || duration < 0L || duration > MAX_SESSION_DURATION_MS) {
            preferences.edit().remove(KEY_PENDING).apply()
            return null
        }

        val tempValue = pending.opt("batteryTemperatureC")
        val temperature = if (tempValue == null || tempValue == JSONObject.NULL) {
            null
        } else {
            (tempValue as? Number)?.toFloat()
        }

        val entry = Entry(
            startedAt = startedAt,
            durationMillis = duration,
            gameName = pending.optString("gameName", "Noma’lum o‘yin"),
            profileName = pending.optString("profileName", "Noma’lum profil"),
            ramUsagePercent = pending.optInt("ramUsagePercent", 0).coerceIn(0, 100),
            batteryTemperatureC = temperature
        )
        preferences.edit().remove(KEY_PENDING).apply()
        save(entry)
        return entry
    }

    fun getEntries(): List<Entry> {
        val array = try {
            JSONArray(preferences.getString(KEY_ENTRIES, "[]"))
        } catch (ignored: Exception) {
            JSONArray()
        }
        return buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val tempValue = item.opt("batteryTemperatureC")
                val temperature = if (tempValue == null || tempValue == JSONObject.NULL) {
                    null
                } else {
                    (tempValue as? Number)?.toFloat()
                }
                add(
                    Entry(
                        startedAt = item.optLong("startedAt"),
                        durationMillis = item.optLong("durationMillis").coerceAtLeast(0L),
                        gameName = item.optString("gameName", "Noma’lum o‘yin"),
                        profileName = item.optString("profileName", "Noma’lum profil"),
                        ramUsagePercent = item.optInt("ramUsagePercent").coerceIn(0, 100),
                        batteryTemperatureC = temperature
                    )
                )
            }
        }
    }

    fun cancelPending() {
        preferences.edit().remove(KEY_PENDING).apply()
    }

    fun clear() {
        preferences.edit().remove(KEY_ENTRIES).remove(KEY_PENDING).apply()
    }

    private fun save(entry: Entry) {
        val array = JSONArray()
        getEntries().forEach { array.put(it.toJson()) }
        array.put(entry.toJson())

        val bounded = JSONArray()
        val first = (array.length() - MAX_ENTRIES).coerceAtLeast(0)
        for (index in first until array.length()) {
            bounded.put(array.getJSONObject(index))
        }
        preferences.edit().putString(KEY_ENTRIES, bounded.toString()).apply()
    }

    private fun Entry.toJson() = JSONObject().apply {
        put("startedAt", startedAt)
        put("durationMillis", durationMillis)
        put("gameName", gameName)
        put("profileName", profileName)
        put("ramUsagePercent", ramUsagePercent)
        if (batteryTemperatureC == null) put("batteryTemperatureC", JSONObject.NULL)
        else put("batteryTemperatureC", batteryTemperatureC.toDouble())
    }

    companion object {
        private const val KEY_PENDING = "pending_game_session"
        private const val KEY_ENTRIES = "completed_game_sessions"
        private const val MAX_ENTRIES = 20
        private const val MAX_SESSION_DURATION_MS = 12L * 60L * 60L * 1000L
    }
}
