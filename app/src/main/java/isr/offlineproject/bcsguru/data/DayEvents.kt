package isr.offlineproject.bcsguru.data

import android.content.Context
import isr.offlineproject.bcsguru.model.DayEvent
import isr.offlineproject.bcsguru.model.DayEventHistoryItem
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Loads the date-keyed "আজকের ইতিহাস / আজ বিশ্ব ___ দিবস" entries from
 * `day_events.json` in assets and looks up the entry for a given month-day.
 *
 * The file is tiny (13 dated entries) so it is parsed on demand; callers that
 * only need today can use [getForToday].
 */
object DayEvents {

    private const val ASSET_NAME = "day_events.json"

    @Volatile
    private var cachedAll: List<DayEvent>? = null

    /** Entry for today (device date), or null when the database has no entry. */
    fun getForToday(context: Context): DayEvent? {
        val monthDay = SimpleDateFormat("MM-dd", Locale.US).format(Date())
        return getForMonthDay(context, monthDay)
    }

    /** Entry whose [DayEvent.monthDay] matches "MM-dd" (e.g. "08-08"), or null. */
    fun getForMonthDay(context: Context, monthDay: String): DayEvent? {
        val all = getAll(context)
        return all.firstOrNull { it.monthDay == monthDay }
    }

    /** Every entry in the database, in file order. Never throws — returns empty on any failure. Cached in RAM. */
    fun getAll(context: Context): List<DayEvent> {
        cachedAll?.let { return it }
        return try {
            val raw = context.assets.open(ASSET_NAME).bufferedReader(Charsets.UTF_8).use { it.readText() }
            val parsed = parse(raw)
            cachedAll = parsed
            parsed
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parse(raw: String): List<DayEvent> {
        val array = JSONArray(raw)
        val result = mutableListOf<DayEvent>()
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val history = mutableListOf<DayEventHistoryItem>()
            val historyArray = obj.optJSONArray("history")
            if (historyArray != null) {
                for (h in 0 until historyArray.length()) {
                    val hObj = historyArray.getJSONObject(h)
                    history.add(
                        DayEventHistoryItem(
                            year = hObj.optString("year", ""),
                            text = hObj.optString("text", "")
                        )
                    )
                }
            }
            val dibosh = mutableListOf<String>()
            val diboshArray = obj.optJSONArray("dibosh")
            if (diboshArray != null) {
                for (d in 0 until diboshArray.length()) {
                    val name = diboshArray.optString(d, "").trim()
                    if (name.isNotEmpty()) dibosh.add(name)
                }
            }
            result.add(
                DayEvent(
                    monthDay = obj.optString("monthDay", ""),
                    banglaDate = obj.optString("banglaDate", ""),
                    history = history,
                    dibosh = dibosh
                )
            )
        }
        return result
    }
}
