package isr.offlineproject.bcsguru.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import isr.offlineproject.bcsguru.MainActivity
import isr.offlineproject.bcsguru.R
import isr.offlineproject.bcsguru.model.SlotTime
import isr.offlineproject.bcsguru.repository.QuestionRepository
import java.util.Calendar

class StudyReminderReceiver : BroadcastReceiver() {

    companion object {
        private const val CHANNEL_BACKUP = "backup_reminder_channel"
        private const val CHANNEL_CALENDAR = "calendar_event_channel"
        private const val ACTION_CALENDAR_EVENT = "ACTION_CALENDAR_EVENT"
        private const val ACTION_AUTO_BACKUP_REMINDER = "ACTION_AUTO_BACKUP_REMINDER"
        
        private const val PREFS_NAME = "bcs_guru_prefs"
        private const val KEY_SLOT_ENABLED_PREFIX = "slot_enabled_"
        private const val KEY_SLOT_HOUR_PREFIX = "slot_hour_"
        private const val KEY_SLOT_MINUTE_PREFIX = "slot_min_"
        private const val KEY_SMART_ENABLED = "smart_notifications_enabled"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: ""

        // Handle BOOT_COMPLETED — reschedule all smart slot + calendar event alarms
        if (action == Intent.ACTION_BOOT_COMPLETED) {
            rescheduleOnBoot(context)
            AlarmHelper.rescheduleAllCalendarEvents(context)
            return
        }

        // Handle a user-created calendar reminder/event alarm
        if (action == ACTION_CALENDAR_EVENT) {
            showCalendarEventNotification(context, intent)
            return
        }

        // Handle the periodic auto-backup reminder (dedicated notification, not
        // a random study nudge).
        if (action == ACTION_AUTO_BACKUP_REMINDER) {
            showAutoBackupNotification(context, intent)
            return
        }

        // Smart routine slot notification (the only remaining scheduled path).
        // The intelligent analysis reads results.json — run it off the main
        // thread so a large history can't stall the broadcast receiver.
        val slotId = intent.getIntExtra("notification_slot_id", -1)
        val category = intent.getStringExtra("notification_category") ?: ""
        val label = intent.getStringExtra("notification_label") ?: ""
        if (slotId < 0 || category.isEmpty()) return  // nothing else is scheduled

        val pendingResult = goAsync()
        Thread {
            try {
                showSmartSlotNotification(context, slotId, category, label)
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                pendingResult.finish()
            }
        }.start()
    }

    /**
     * On device boot, all alarms are cleared. Re-schedule the smart slots
     * using settings stored in SharedPreferences.
     */
    private fun rescheduleOnBoot(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val smartEnabled = prefs.getBoolean(KEY_SMART_ENABLED, true)
        if (!smartEnabled) return

        val enabledSlots = mutableSetOf<Int>()
        val customHours = mutableMapOf<Int, SlotTime>()

        for (slot in SmartRoutineScheduler.allSlots) {
            val enabled = prefs.getBoolean("$KEY_SLOT_ENABLED_PREFIX${slot.slotId}", slot.isEnabledByDefault)
            if (enabled) {
                enabledSlots.add(slot.slotId)
                val savedHour = prefs.getInt("$KEY_SLOT_HOUR_PREFIX${slot.slotId}", -1)
                val savedMinute = prefs.getInt("$KEY_SLOT_MINUTE_PREFIX${slot.slotId}", -1)
                if (savedHour >= 0 && savedMinute >= 0) {
                    customHours[slot.slotId] = SlotTime(savedHour, savedMinute)
                }
            }
        }

        if (enabledSlots.isNotEmpty()) {
            SmartRoutineScheduler.scheduleAllSlots(context, enabledSlots, customHours)
        }
    }

    /**
     * Show a time-appropriate smart slot notification with the correct channel
     * and a unique notification ID per slot so they can stack.
     */
    private fun showSmartSlotNotification(
        context: Context,
        slotId: Int,
        category: String,
        label: String
    ) {
        val notificationId = 2000 + slotId  // 2000..2004 unique per slot
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // ── Intelligent message selection ──
        // Analyze real study history offline and decide whether this slot should
        // fire at all, then pick a personalized message. Falls back to generic
        // category content when there's no history or nothing data-driven fits.
        val now = Calendar.getInstance()
        val hour = now.get(Calendar.HOUR_OF_DAY)
        val profile = IntelligentNotificationGenerator.analyze(context)

        if (!IntelligentNotificationGenerator.shouldShowSlot(profile, slotId, hour)) {
            return  // suppress — user is already studying or crushed today's goal
        }

        // Get time-appropriate message. The morning plan (slot 5) has its own
        // generator that predicts the best study window + weakest subject.
        val message = if (category == "MORNING_PLAN") {
            IntelligentNotificationGenerator.generateMorningPlan(context, profile)
                ?: SmartRoutineScheduler.getMessageForSlot(category)
        } else {
            IntelligentNotificationGenerator.generateSlotMessage(profile, slotId, category, label, hour)
                ?: SmartRoutineScheduler.getMessageForSlot(category)
        }

        // Channel per slot so user can customize each slot's importance
        val channelId = "smart_slot_$slotId"
        val channelName = "$label — ${getChannelImportance(slotId)}"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                channelName,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "${label} নোটিফিকেশন"
                enableVibration(true)
                setShowBadge(false)
            }
            notificationManager.createNotificationChannel(channel)
        }

        // Main tap — opens the app with the slot context
        val activityIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("from_notification", true)
            putExtra("notification_slot_id", slotId)
            putExtra("notification_type", category)
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 3000 + slotId,
            activityIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        // Quick Sprint action — starts a 10-question sprint directly
        val quickTestIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("start_quick_test", true)
        }
        val quickTestPendingIntent = PendingIntent.getActivity(
            context, 4000 + slotId,
            quickTestIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        // "পড়ুন" action — deep-links straight into TODAY'S FIRST planned topic's
        // questions. The plan is read from the disk cache (a cheap JSON read on
        // this background thread — never touches the question DB), so the tap
        // lands in the Learning screen with that topic loaded, no browsing. When
        // no plan/topic exists (no plan, revision day, empty day) the intent
        // carries no path and MainActivity falls back to the Study Plan screen.
        // The day is matched by DATE, not the cached isToday flag, so a plan
        // cached days ago still deep-links to the correct day's topics.
        val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            .format(java.util.Date())
        val todayTopicPath = QuestionRepository(context).loadStudyPlanCache()
            ?.plan?.days?.firstOrNull { it.date == today }
            ?.topicPaths?.firstOrNull()
        val readNowIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("from_notification", true)
            putExtra("notification_slot_id", slotId)
            putExtra("notification_type", category)
            putExtra("open_today_topic", true)
            if (!todayTopicPath.isNullOrEmpty()) {
                putExtra("open_topic_path", todayTopicPath.toTypedArray())
            }
        }
        val readNowPendingIntent = PendingIntent.getActivity(
            context, 9000 + slotId,
            readNowIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        // Label badge
        val slotBadge = when (slotId) {
            0 -> "🌅"  // Morning
            1 -> "☀️"  // Midday
            2 -> "🌤️" // Afternoon
            3 -> "🌆"  // Evening
            4 -> "🌙"  // Night
            5 -> "📅"  // Today's Plan
            else -> "🔔"
        }

        // Slot-specific title: add time context
        val timeGreeting = when {
            hour < 12 -> "শুভ সকাল!"
            hour < 17 -> "শুভ অপরাহ্ণ!"
            hour < 21 -> "শুভ সন্ধ্যা!"
            else -> "শুভ রাত!"
        }

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("$slotBadge $timeGreeting — $label")
            .setContentText(message.title)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("${message.title}\n${message.content}")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .addAction(R.drawable.ic_notification, "📖 পড়ুন", readNowPendingIntent)
            .addAction(R.drawable.ic_notification, "▶ কুইক স্প্রিন্ট", quickTestPendingIntent)
            .setColor(android.graphics.Color.parseColor("#6366F1"))
            .build()

        notificationManager.notify(notificationId, notification)
    }

    /**
     * Notification for the periodic auto-backup reminder — posts the exact
     * title/message carried by the alarm intent (never a random study nudge).
     */
    private fun showAutoBackupNotification(context: Context, intent: Intent) {
        val title = intent.getStringExtra("title") ?: "📦 ব্যাকআপ রিমাইন্ডার"
        val message = intent.getStringExtra("message")
            ?: "আপনার ডাটা ব্যাকআপ করার সময় হয়েছে! ব্যাকআপ না করলে ডাটা হারিয়ে যেতে পারে।"
        val notificationId = intent.getIntExtra("notification_id", 4003)

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_BACKUP,
                "ব্যাকআপ রিমাইন্ডার",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "ডাটা ব্যাকআপের অনুস্মারক"
                enableVibration(true)
                setShowBadge(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val activityIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("from_notification", true)
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 4100,
            activityIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_BACKUP)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setColor(android.graphics.Color.parseColor("#6366F1"))
            .build()

        notificationManager.notify(notificationId, notification)
    }

    /**
     * Notification for a user-created calendar reminder/event. Tapping opens the
     * app and deep-links to the smart calendar on the event's date.
     */
    private fun showCalendarEventNotification(context: Context, intent: Intent) {
        val eventId = intent.getStringExtra("calendar_event_id") ?: return
        val title = intent.getStringExtra("calendar_event_title") ?: "রিমাইন্ডার"
        val dateKey = intent.getStringExtra("calendar_event_date") ?: ""
        val time = intent.getStringExtra("calendar_event_time") ?: ""

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_CALENDAR,
                "ক্যালেন্ডার রিমাইন্ডার",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "আপনার তৈরি ক্যালেন্ডার রিমাইন্ডার ও ইভেন্ট"
                enableVibration(true)
                setShowBadge(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val activityIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("from_notification", true)
            putExtra("open_calendar_date", dateKey)
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 5000 + eventId.hashCode().mod(1000),
            activityIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_CALENDAR)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("🔔 $title")
            .setContentText(if (time.isNotEmpty()) "$dateKey • $time" else dateKey)
            .setStyle(NotificationCompat.BigTextStyle().bigText("$title\n$dateKey • $time"))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setColor(android.graphics.Color.parseColor("#6366F1"))
            .build()

        notificationManager.notify(5100 + eventId.hashCode().mod(1000), notification)
    }

    private fun getChannelImportance(slotId: Int): String = when (slotId) {
        3 -> "উচ্চ অগ্রাধিকার"  // Evening focus — highest
        5 -> "উচ্চ"  // Morning plan — important kickoff
        0 -> "উচ্চ"
        1 -> "মাঝারি"
        2 -> "মাঝারি"
        4 -> "নিম্ন (নীরব)"
        else -> "সাধারণ"
    }
}
