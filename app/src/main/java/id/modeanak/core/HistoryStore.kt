package id.modeanak.core

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class HistoryEntry(
    val startedAt: Long,
    val endedAt: Long,
    val plannedMinutes: Int,
    val extendedMinutes: Int,
    val blockedCount: Int,
    val apps: List<String>,
)

/** Riwayat sesi (100 terakhir), hanya di perangkat ini. */
class HistoryStore(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("history", Context.MODE_PRIVATE)

    fun all(): List<HistoryEntry> {
        val raw = sp.getString("items", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val apps = o.optJSONArray("apps")
                HistoryEntry(
                    startedAt = o.optLong("start"),
                    endedAt = o.optLong("end"),
                    plannedMinutes = o.optInt("planned"),
                    extendedMinutes = o.optInt("extended"),
                    blockedCount = o.optInt("blocked"),
                    apps = if (apps == null) emptyList() else (0 until apps.length()).map { apps.getString(it) },
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun add(entry: HistoryEntry) {
        val items = listOf(entry) + all()
        val arr = JSONArray()
        items.take(MAX).forEach { e ->
            arr.put(
                JSONObject()
                    .put("start", e.startedAt)
                    .put("end", e.endedAt)
                    .put("planned", e.plannedMinutes)
                    .put("extended", e.extendedMinutes)
                    .put("blocked", e.blockedCount)
                    .put("apps", JSONArray(e.apps)),
            )
        }
        sp.edit().putString("items", arr.toString()).apply()
    }

    fun clear() { sp.edit().clear().apply() }

    companion object { const val MAX = 100 }
}
