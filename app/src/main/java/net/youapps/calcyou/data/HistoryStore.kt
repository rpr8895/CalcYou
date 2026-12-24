package net.youapps.calcyou.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class HistoryEntry(
    val id: Long,
    val expression: String,
    val result: String,
    val timestamp: Long
) {
    fun formattedTime(): String {
        val now = Calendar.getInstance()
        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
        val isToday = now.get(Calendar.YEAR) == cal.get(Calendar.YEAR) &&
            now.get(Calendar.DAY_OF_YEAR) == cal.get(Calendar.DAY_OF_YEAR)
        val locale = Locale.getDefault()
        return if (isToday) {
            SimpleDateFormat("HH:mm", locale).format(Date(timestamp))
        } else {
            SimpleDateFormat("d MMM HH:mm", locale).format(Date(timestamp))
        }
    }
}

class HistoryStore(context: Context) {
    private val prefs = context.getSharedPreferences("calcyou_history", Context.MODE_PRIVATE)

    fun load(): List<HistoryEntry> {
        val raw = prefs.getString(KEY_ENTRIES, "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        HistoryEntry(
                            id = obj.optLong("id", i.toLong()),
                            expression = obj.getString("expression"),
                            result = obj.getString("result"),
                            timestamp = obj.optLong("timestamp", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun save(entries: List<HistoryEntry>) {
        val trimmed = entries.takeLast(MAX_ENTRIES)
        val arr = JSONArray()
        for (entry in trimmed) {
            arr.put(
                JSONObject().apply {
                    put("id", entry.id)
                    put("expression", entry.expression)
                    put("result", entry.result)
                    put("timestamp", entry.timestamp)
                }
            )
        }
        prefs.edit().putString(KEY_ENTRIES, arr.toString()).apply()
    }

    companion object {
        private const val KEY_ENTRIES = "history_entries_v1"
        private const val MAX_ENTRIES = 100
    }
}
