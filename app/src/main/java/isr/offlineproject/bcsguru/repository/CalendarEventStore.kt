package isr.offlineproject.bcsguru.repository

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import isr.offlineproject.bcsguru.model.CalendarEvent
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

/**
 * CalendarEventStore — offline persistence for user-created calendar reminders
 * and events (calendar_events.json in filesDir). Mirrors the Gson-file pattern
 * used by the other stores (results.json, user_daily_doses.json, ...).
 */
class CalendarEventStore(private val context: Context) {

    private val gson = Gson()
    private val eventsFile = File(context.filesDir, "calendar_events.json")

    /** All events, newest-created first. */
    fun getEvents(): List<CalendarEvent> {
        if (!eventsFile.exists()) return emptyList()
        return try {
            val type = object : TypeToken<List<CalendarEvent>>() {}.type
            gson.fromJson<List<CalendarEvent>>(eventsFile.readText(), type) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    /** Events for one day (yyyy-MM-dd), sorted by time then title. */
    fun getEventsForDate(dateKey: String): List<CalendarEvent> {
        return getEvents()
            .filter { it.dateKey == dateKey }
            .sortedWith(compareBy({ it.time }, { it.title }))
    }

    /**
     * Upcoming events/reminders from [fromDateKey] (inclusive), sorted by
     * date+time — used for the "upcoming" strip on the smart calendar.
     */
    fun getUpcoming(fromDateKey: String, limit: Int = 5): List<CalendarEvent> {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return getEvents()
            .filter { it.dateKey >= fromDateKey }
            .sortedWith(compareBy({ it.dateKey }, { it.time }, { it.title }))
            .take(limit)
    }

    /** Upsert an event (replace existing with same id, else append). */
    fun saveEvent(event: CalendarEvent) {
        val current = getEvents().filterNot { it.id == event.id }.toMutableList()
        current.add(event)
        write(current)
    }

    /** Delete an event by id. */
    fun deleteEvent(id: String) {
        val current = getEvents().filterNot { it.id == id }
        write(current)
    }

    private fun write(events: List<CalendarEvent>) {
        try {
            eventsFile.writeText(gson.toJson(events))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
