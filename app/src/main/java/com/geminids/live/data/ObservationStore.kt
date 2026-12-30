package com.geminids.live.data

import android.content.Context
import com.geminids.live.astronomy.SkyMath
import org.json.JSONArray
import org.json.JSONObject

data class SightingEntry(
    val timestampMs: Long,
    val azimuthDeg: Int,
    val altitudeDeg: Int,
    val label: String
)

class ObservationStore(context: Context) {
    private val prefs = context.getSharedPreferences("geminids_observations", Context.MODE_PRIVATE)

    fun load(): List<SightingEntry> {
        val raw = prefs.getString(KEY_LOG, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        SightingEntry(
                            timestampMs = obj.optLong("t", 0L),
                            azimuthDeg = obj.optInt("az", 0),
                            altitudeDeg = obj.optInt("alt", 0),
                            label = obj.optString("label", "Meteor")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun add(entry: SightingEntry): List<SightingEntry> {
        val next = (listOf(entry) + load()).take(40)
        save(next)
        return next
    }

    fun clear() {
        prefs.edit().remove(KEY_LOG).apply()
    }

    private fun save(entries: List<SightingEntry>) {
        val arr = JSONArray()
        for (e in entries) {
            val obj = JSONObject()
                .put("t", e.timestampMs)
                .put("az", e.azimuthDeg)
                .put("alt", e.altitudeDeg)
                .put("label", e.label)
            arr.put(obj)
        }
        prefs.edit().putString(KEY_LOG, arr.toString()).apply()
    }

    companion object {
        private const val KEY_LOG = "sightings_json"
    }
}
