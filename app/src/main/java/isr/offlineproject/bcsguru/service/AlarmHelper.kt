package isr.offlineproject.bcsguru.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import isr.offlineproject.bcsguru.model.SlotTime
import java.text.SimpleDateFormat
import java.util.*

object AlarmHelper {
    /**
     * Cancel any periodic worker scheduled by older builds of the app (the
     * legacy random-message notification worker is gone — notifications now
     * come only from the smart slots and calendar insights).
     */
    fun cancelLegacyNotifications(context: Context) {
        androidx.work.WorkManager.getInstance(context)
            .cancelUniqueWork("periodic_notifications")

        // The old fixed-time single reminder scheduled a daily alarm with
        // request code 0 and no extras — cancel it so it stops firing into the
        // receiver's now-empty branch on upgraded installs.
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, StudyReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
        }
    }

    /**
     * Setup the intelligent multi-slot smart routine.
     * Replaces the old single-reminder schedule.
     */
    fun setupSmartRoutine(
        context: Context,
        enabledSlots: Set<Int>,
        customHours: Map<Int, SlotTime> = emptyMap()
    ) {
        SmartRoutineScheduler.scheduleAllSlots(context, enabledSlots, customHours)
    }

    fun cancelSmartRoutine(context: Context) {
        SmartRoutineScheduler.cancelAllSlots(context)
    }

    /**
     * Setup the calendar-based insight notification worker.
     * Analyzes exam history daily and shows personalized notifications.
     */
    // ── Auto-Backup Reminder ──
    /**
     * Schedule a periodic notification to remind the user to backup their data.
     * Uses the existing StudyReminderReceiver to show backup reminder notifications.
     */
    fun scheduleAutoBackupReminder(context: Context, intervalDays: Int = 7) {
        try {
            cancelAutoBackupReminder(context)
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(context, StudyReminderReceiver::class.java)
            intent.action = "ACTION_AUTO_BACKUP_REMINDER"
            intent.putExtra("title", "📦 ব্যাকআপ রিমাইন্ডার")
            intent.putExtra("message", "আপনার ডাটা ব্যাকআপ করার সময় হয়েছে! ব্যাকআপ না করলে ডাটা হারিয়ে যেতে পারে।")
            intent.putExtra("notification_id", 4003)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                4003,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val intervalMs = intervalDays * 24L * 60L * 60L * 1000L
            val triggerAt = System.currentTimeMillis() + intervalMs

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setInexactRepeating(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    intervalMs,
                    pendingIntent
                )
            } else {
                alarmManager.setRepeating(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    intervalMs,
                    pendingIntent
                )
            }

            android.util.Log.i("AlarmHelper", "Auto-backup reminder scheduled every $intervalDays days")
        } catch (e: Exception) {
            android.util.Log.e("AlarmHelper", "Failed to schedule auto-backup reminder: ${e.message}")
        }
    }

    fun cancelAutoBackupReminder(context: Context) {
        try {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(context, StudyReminderReceiver::class.java)
            intent.action = "ACTION_AUTO_BACKUP_REMINDER"
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                4003,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        } catch (e: Exception) {
            android.util.Log.e("AlarmHelper", "Failed to cancel auto-backup reminder: ${e.message}")
        }
    }

    fun setupCalendarInsight(context: Context) {
        CalendarInsightWorker.schedule(context, CalendarInsightWorker.isEnabled(context))
    }

    fun cancelCalendarInsight(context: Context) {
        CalendarInsightWorker.cancel(context)
    }

    // ── User-created Calendar Events & Reminders ──

    /**
     * Schedule a one-shot alarm for a user-created calendar event/reminder.
     * Fires StudyReminderReceiver with ACTION_CALENDAR_EVENT at the event's
     * date+time. Past events are never scheduled (one-shot, no repeat).
     */
    fun scheduleCalendarEvent(context: Context, event: isr.offlineproject.bcsguru.model.CalendarEvent) {
        try {
            if (!event.reminderEnabled) return
            val date = parseEventDateTime(event) ?: return
            if (date.timeInMillis <= System.currentTimeMillis()) return // already past

            cancelCalendarEvent(context, event.id)

            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, StudyReminderReceiver::class.java).apply {
                action = "ACTION_CALENDAR_EVENT"
                putExtra("calendar_event_id", event.id)
                putExtra("calendar_event_title", event.title)
                putExtra("calendar_event_date", event.dateKey)
                putExtra("calendar_event_time", event.time)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                6000 + event.id.hashCode().mod(1000), // unique per event
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, date.timeInMillis, pendingIntent)
                } else {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, date.timeInMillis, pendingIntent)
                }
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, date.timeInMillis, pendingIntent)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /** Cancel a previously scheduled calendar event alarm. */
    fun cancelCalendarEvent(context: Context, eventId: String) {
        try {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, StudyReminderReceiver::class.java).apply {
                action = "ACTION_CALENDAR_EVENT"
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                6000 + eventId.hashCode().mod(1000),
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Re-schedule all future reminder alarms (used on boot, since alarms are
     * cleared on reboot).
     */
    fun rescheduleAllCalendarEvents(context: Context) {
        try {
            val store = isr.offlineproject.bcsguru.repository.CalendarEventStore(context)
            store.getEvents().forEach { scheduleCalendarEvent(context, it) }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /** Parse a CalendarEvent's dateKey (yyyy-MM-dd) + time (HH:mm) into a Calendar. */
    private fun parseEventDateTime(event: isr.offlineproject.bcsguru.model.CalendarEvent): Calendar? {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
            val parsed = sdf.parse("${event.dateKey} ${event.time}") ?: return null
            Calendar.getInstance().apply { time = parsed }
        } catch (e: Exception) {
            null
        }
    }
}
