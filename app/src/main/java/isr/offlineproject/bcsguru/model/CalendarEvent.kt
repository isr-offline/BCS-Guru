package isr.offlineproject.bcsguru.model

import java.util.UUID

/**
 * A user-created calendar entry: either a study reminder (fires a notification
 * at [time] on [dateKey]) or a plain event (no notification, just marked on the
 * calendar). Persisted offline via CalendarEventStore.
 */
data class CalendarEvent(
    val id: String = UUID.randomUUID().toString(),
    val dateKey: String,        // yyyy-MM-dd
    val time: String = "20:00", // HH:mm
    val title: String,
    val type: String = "REMINDER", // "REMINDER" | "EVENT"
    val reminderEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)
