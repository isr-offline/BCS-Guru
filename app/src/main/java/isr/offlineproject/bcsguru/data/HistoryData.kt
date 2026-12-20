package isr.offlineproject.bcsguru.data

import android.content.Context
import isr.offlineproject.bcsguru.model.HistoryEvent
import isr.offlineproject.bcsguru.model.HistoryCategory
import isr.offlineproject.bcsguru.model.TimelineIncident
import org.json.JSONArray

object HistoryStore {

    @Volatile
    private var cachedEvents: List<HistoryEvent>? = null

    /**
     * Load events from event.json + event_list.json in assets (cached in RAM).
     */
    fun getEvents(context: Context): List<HistoryEvent> {
        cachedEvents?.let { return it }
        val eventsJson = JSONArray(readAssetJson(context, "event.json"))
        val eventListJson = JSONArray(readAssetJson(context, "event_list.json"))

        // Group timeline incidents by eventId
        val incidentMap = mutableMapOf<String, MutableList<TimelineIncident>>()
        for (i in 0 until eventListJson.length()) {
            val obj = eventListJson.getJSONObject(i)
            val eventId = obj.getString("eventId")
            val incident = TimelineIncident(
                time = obj.getString("time"),
                title = obj.getString("title"),
                detail = obj.getString("detail")
            )
            incidentMap.getOrPut(eventId) { mutableListOf() }.add(incident)
        }

        // Parse events
        val events = mutableListOf<HistoryEvent>()
        for (i in 0 until eventsJson.length()) {
            val obj = eventsJson.getJSONObject(i)
            val id = obj.getString("id")
            val categoryStr = obj.optString("category", "NATIONAL").uppercase()
            val category = try {
                HistoryCategory.valueOf(categoryStr)
            } catch (e: Exception) {
                HistoryCategory.NATIONAL
            }

            events.add(
                HistoryEvent(
                    id = id,
                    title = obj.getString("title"),
                    period = obj.getString("period"),
                    description = obj.getString("description"),
                    background = obj.optString("background", ""),
                    icon = iconFromName(obj.getString("icon")),
                    color = colorFromString(obj.getString("color")),
                    category = category,
                    incidents = incidentMap[id] ?: emptyList()
                )
            )
        }

        // Sort events chronologically by parsing the start year from the period string
        val sortedEvents = events.sortedBy { parseYearFromPeriod(it.period) }
        cachedEvents = sortedEvents
        return sortedEvents
    }

    /**
     * For backward compatibility — returns all loaded events.
     */
    fun getFullList(context: Context): List<HistoryEvent> = getEvents(context)
}
