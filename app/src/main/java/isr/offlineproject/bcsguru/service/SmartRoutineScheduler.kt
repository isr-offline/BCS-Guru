package isr.offlineproject.bcsguru.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import isr.offlineproject.bcsguru.model.SlotTime
import java.util.Calendar
import kotlin.random.Random

/**
 * SmartRoutineScheduler — manages multiple intelligent notification slots per day
 * with adaptive timing based on user activity patterns.
 *
 * Each slot has:
 *  - A time window (earliest to latest)
 *  - A default time within the window
 *  - A message category (MOTIVATIONAL, PROGRESS, URGENT, FUNNY, QUIET_HOURS)
 *  - An adaptive flag: if the user studied recently, the slot may be skipped
 *
 * Slots are spread across the day to provide a natural study rhythm:
 *    Morning Boost (8-9 AM)    — Motivational kick-start
 *    Midday Reminder (12-1 PM)  — Progress nudge
 *    Afternoon Sprint (4-5 PM)  — Quick study challenge
 *    Evening Focus (8-9 PM)     — Deep session / streak saver
 *    Night Revision (10-11 PM)  — Light review before bed
 */
object SmartRoutineScheduler {

    data class NotificationSlot(
        val slotId: Int,              // 0..4 unique ID per slot
        val label: String,            // Bengali display label
        val defaultHour: Int,         // Default hour (0-23)
        val defaultMinute: Int,       // Default minute
        val windowStartHour: Int,     // Earliest hour for this slot
        val windowEndHour: Int,       // Latest hour for this slot
        val messageCategory: String,  // "MOTIVATIONAL", "PROGRESS", "URGENT", "FUNNY", "QUIET"
        val isEnabledByDefault: Boolean
    )

    /** The five intelligent notification slots. */
    val allSlots: List<NotificationSlot> = listOf(
        NotificationSlot(
            slotId = 0,
            label = "সকালের প্রেরণা",
            defaultHour = 8,
            defaultMinute = 0,
            windowStartHour = 7,
            windowEndHour = 9,
            messageCategory = "MOTIVATIONAL",
            isEnabledByDefault = true
        ),
        NotificationSlot(
            slotId = 1,
            label = "দুপুরের অনুস্মারক",
            defaultHour = 13,
            defaultMinute = 0,
            windowStartHour = 12,
            windowEndHour = 14,
            messageCategory = "PROGRESS",
            isEnabledByDefault = true
        ),
        NotificationSlot(
            slotId = 2,
            label = "বিকেলের চ্যালেঞ্জ",
            defaultHour = 16,
            defaultMinute = 30,
            windowStartHour = 16,
            windowEndHour = 18,
            messageCategory = "FUNNY",
            isEnabledByDefault = true
        ),
        NotificationSlot(
            slotId = 3,
            label = "সন্ধ্যার ফোকাস",
            defaultHour = 20,
            defaultMinute = 0,
            windowStartHour = 19,
            windowEndHour = 21,
            messageCategory = "URGENT",
            isEnabledByDefault = true
        ),
        NotificationSlot(
            slotId = 4,
            label = "রাতের রিভিশন",
            defaultHour = 22,
            defaultMinute = 0,
            windowStartHour = 21,
            windowEndHour = 23,
            messageCategory = "QUIET",
            isEnabledByDefault = false  // Off by default — quiet hours
        ),
        NotificationSlot(
            slotId = 5,
            label = "আজকের প্ল্যান",
            defaultHour = 7,
            defaultMinute = 30,
            windowStartHour = 6,
            windowEndHour = 9,
            messageCategory = "MORNING_PLAN",
            isEnabledByDefault = true   // On by default — daily plan kickoff
        )
    )

    /**
     * Schedule all enabled notification slots.
     * Each slot gets its own unique PendingIntent with a distinct requestCode.
     */
    fun scheduleAllSlots(
        context: Context,
        enabledSlots: Set<Int>,
        customHours: Map<Int, SlotTime> = emptyMap()
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        // Cancel all existing slot alarms first
        cancelAllSlots(context)

        for (slot in allSlots) {
            if (!enabledSlots.contains(slot.slotId)) continue

            val custom = customHours[slot.slotId]
            var hour = custom?.hour ?: slot.defaultHour
            var minute = custom?.minute ?: slot.defaultMinute

            // Morning "today's plan" slot: respect the user's active study hours.
            // When no manual time is set, fire it at the user's most active hour
            // (clamped to the morning/midday band) instead of a fixed 7:30 — so the
            // daily plan lands when they're actually awake and studying.
            if (slot.slotId == 5 && custom == null) {
                val best = try {
                    IntelligentNotificationGenerator.getBestActiveHour(context)
                } catch (e: Exception) {
                    null
                }
                if (best != null && best in 5..12) {
                    hour = best
                    minute = 0
                }
            }

            scheduleSingleSlot(context, alarmManager, slot, hour, minute)
        }
    }

    /**
     * Schedule a single notification slot with the given time.
     */
    private fun scheduleSingleSlot(
        context: Context,
        alarmManager: AlarmManager,
        slot: NotificationSlot,
        hour: Int,
        minute: Int
    ) {
        val intent = Intent(context, StudyReminderReceiver::class.java).apply {
            putExtra("notification_slot_id", slot.slotId)
            putExtra("notification_category", slot.messageCategory)
            putExtra("notification_label", slot.label)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            1000 + slot.slotId,  // Unique requestCode per slot (1000..1004)
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val calendar = Calendar.getInstance().apply {
            timeInMillis = System.currentTimeMillis()
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(slot.windowStartHour, slot.windowEndHour))
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)

            // If time is in the past today, schedule for tomorrow
            if (before(Calendar.getInstance())) {
                add(Calendar.DAY_OF_MONTH, 1)
            }
        }

        // Use inexact repeating alarm for battery efficiency
        // Each slot fires daily at its scheduled time
        alarmManager.setRepeating(
            AlarmManager.RTC_WAKEUP,
            calendar.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pendingIntent
        )
    }

    /**
     * Cancel all scheduled notification slots.
     */
    fun cancelAllSlots(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        for (slot in allSlots) {
            val intent = Intent(context, StudyReminderReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                1000 + slot.slotId,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        }
    }

    /**
     * Get adaptive message for a given slot category.
     * Returns time-appropriate content based on the slot's message category.
     */
    fun getMessageForSlot(category: String): NotificationContentProvider.NotificationMessage {
        return when (category) {
            "MOTIVATIONAL" -> NotificationContentProvider.getMotivationalMessage()
            "PROGRESS" -> NotificationContentProvider.getProgressMessage()
            "URGENT" -> NotificationContentProvider.getUrgentMessage()
            "FUNNY" -> NotificationContentProvider.getFunnyMessage()
            "QUIET" -> NotificationContentProvider.getQuietMessage()
            "MORNING_PLAN" -> NotificationContentProvider.NotificationMessage(
                title = "🌅 আজকের প্ল্যান",
                content = "আজকের লক্ষ্য ঠিক করুন: ১০টি প্রশ্ন দিয়ে শুরু করুন, তারপর দুর্বল বিষয়ে আরেকটি ১০টি! 🎯",
                type = NotificationContentProvider.MessageType.MOTIVATIONAL
            )
            else -> NotificationContentProvider.NotificationMessage(
                title = "📚 পড়ার সময়!",
                content = "একটু পড়া শুরু করুন — ১০টি প্রশ্ন যথেষ্ট।",
                type = NotificationContentProvider.MessageType.MOTIVATIONAL
            )
        }
    }

    /**
     * Intelligently adapt slot times based on user's study history.
     * Currently analyzes when the user tends to study and shifts slots
     * toward those times for optimal engagement.
     *
     * @param activeHours Map of hour (0-23) to number of study sessions started in that hour
     * @param currentlyEnabled Currently enabled slot IDs
     * @return Map of slotId -> (adjustedHour, adjustedMinute)
     */
    fun adaptTiming(
        activeHours: Map<Int, Int>,
        currentlyEnabled: Set<Int>
    ): Map<Int, SlotTime> {
        if (activeHours.isEmpty()) return emptyMap()

        val adjustments = mutableMapOf<Int, SlotTime>()

        for (slotId in currentlyEnabled) {
            val slot = allSlots.find { it.slotId == slotId } ?: continue

            // Find the most active hour within this slot's time window
            val windowHours = (slot.windowStartHour..slot.windowEndHour)
            val bestHour = windowHours.maxByOrNull { activeHours[it] ?: 0 }

            if (bestHour != null && (activeHours[bestHour] ?: 0) > 1) {
                // Shift the slot to the user's most active hour in this window
                adjustments[slotId] = SlotTime(bestHour, 0)
            }
        }

        return adjustments
    }
}
