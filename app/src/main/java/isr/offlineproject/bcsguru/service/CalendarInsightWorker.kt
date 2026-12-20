package isr.offlineproject.bcsguru.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.Worker
import androidx.work.WorkerParameters
import isr.offlineproject.bcsguru.MainActivity
import isr.offlineproject.bcsguru.R
import isr.offlineproject.bcsguru.repository.QuestionRepository
import java.text.SimpleDateFormat
import java.util.*
import kotlin.random.Random

/**
 * CalendarInsightWorker — runs daily to analyze the user's exam history and
 * show a personalized, data-driven notification about their study habits.
 *
 * The notification adapts to the user's actual calendar:
 *   • Inactive 2+ weeks → "আপনি ২ সপ্তাহ পড়তে বসেননি! 😰"
 *   • Studied recently within 1-7 days → "গত শুক্রবার ৪০০টি প্রশ্ন! 🔥"
 *   • Haven't studied a subject in a while → "আপনার বাংলা পড়ার সময়! 📖"
 *   • Studied today → "আজ ৫০টি প্রশ্ন! দারুণ গতি 🚀"
 *
 * Scheduled via AlarmHelper.setupCalendarInsight() — calls setupWeeklyCalendarInsight().
 * Runs every ~24h using PeriodicWorkRequest with initial delay of 1 hour.
 */
class CalendarInsightWorker(context: Context, params: WorkerParameters) : Worker(context, params) {

    companion object {
        private const val CHANNEL_ID = "calendar_insight_channel"
        private const val NOTIFICATION_ID = 2005 // Unique ID — doesn't conflict with slot notifications (2000-2004)
        private const val PREFS_NAME = "bcs_guru_prefs"
        private const val KEY_LAST_INSIGHT_DATE = "last_calendar_insight_date"
        private const val KEY_INSIGHT_ENABLED = "calendar_insight_enabled"

        /**
         * Schedule the calendar insight worker to run daily.
         * @param context Application context
         * @param enabled Whether insight notifications are enabled
         */
        fun schedule(context: Context, enabled: Boolean = true) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putBoolean(KEY_INSIGHT_ENABLED, enabled).apply()

            if (!enabled) {
                cancel(context)
                return
            }

            // Land the daily insight at the user's most active study hour so it
            // arrives when they actually study — falls back to 1 hour if unknown.
            val initialDelayH = bestActiveHourDelay(context)

            val workRequest = androidx.work.PeriodicWorkRequestBuilder<CalendarInsightWorker>(
                24, java.util.concurrent.TimeUnit.HOURS
            ).setInitialDelay(initialDelayH, java.util.concurrent.TimeUnit.HOURS)
                .addTag("calendar_insight")
                .build()

            androidx.work.WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "calendar_insight",
                androidx.work.ExistingPeriodicWorkPolicy.UPDATE,
                workRequest
            )
        }

        /**
         * Hours until the user's most active study hour (0-23). If there is no
         * history or the hour is unknown, returns 1 (the old default).
         */
        private fun bestActiveHourDelay(context: Context): Long {
            val bestHour = IntelligentNotificationGenerator.getBestActiveHour(context) ?: return 1L
            val now = Calendar.getInstance()
            val target = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, bestHour)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (before(now)) add(Calendar.DAY_OF_YEAR, 1)
            }
            val hours = (target.timeInMillis - now.timeInMillis) / (60 * 60 * 1000)
            return hours.coerceIn(1L, 23L)
        }

        /**
         * Cancel the calendar insight worker.
         */
        fun cancel(context: Context) {
            androidx.work.WorkManager.getInstance(context).cancelUniqueWork("calendar_insight")
        }

        /**
         * Check if calendar insights are enabled.
         */
        fun isEnabled(context: Context): Boolean {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return prefs.getBoolean(KEY_INSIGHT_ENABLED, true)
        }
    }

    override fun doWork(): Result {
        try {
            // Avoid showing the same insight twice on the same day
            val prefs = applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            val lastDate = prefs.getString(KEY_LAST_INSIGHT_DATE, "")

            if (lastDate == today) {
                return Result.success() // Already shown today
            }

            if (!prefs.getBoolean(KEY_INSIGHT_ENABLED, true)) {
                return Result.success() // Disabled by user
            }

            // Read exam history
            val repository = QuestionRepository(applicationContext)
            val results = repository.getResults()

            if (results.isEmpty()) {
                // No history yet — show a generic welcome message instead
                showWelcomeNotification()
                return Result.success()
            }

            // Generate calendar insight
            val insight = CalendarInsightProvider.generateInsight(results)

            if (insight != null) {
                showInsightNotification(insight)
                prefs.edit().putString(KEY_LAST_INSIGHT_DATE, today).apply()
            }

            return Result.success()
        } catch (e: Exception) {
            e.printStackTrace()
            return Result.failure()
        }
    }

    private fun showInsightNotification(insight: CalendarInsightProvider.CalendarInsight) {
        val context = applicationContext
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Create notification channel
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "পড়ার ক্যালেন্ডার",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "আপনার পড়ার অভ্যাস অনুযায়ী বুদ্ধিমান নোটিফিকেশন"
                enableVibration(true)
                setShowBadge(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        // Tap action — opens the preparation tracker
        val activityIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("from_notification", true)
            putExtra("notification_type", "CALENDAR_INSIGHT")
            putExtra("insight_type", insight.insightType.name)
        }
        val pendingIntent = PendingIntent.getActivity(
            context, Random.nextInt(),
            activityIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        // Quick practice action — starts a 5-question sprint
        val quickTestIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("start_quick_test", true)
        }
        val quickTestPendingIntent = PendingIntent.getActivity(
            context, Random.nextInt(),
            quickTestIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(insight.title)
            .setContentText(insight.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(insight.body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .addAction(R.drawable.ic_notification, "▶ কুইক স্প্রিন্ট", quickTestPendingIntent)
            .setColor(android.graphics.Color.parseColor("#8B5CF6")) // Violet — distinct from other notifications
            .build()

        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    /**
     * Show a welcome/generic notification when there's no exam history yet.
     * Encourages the user to start studying.
     */
    private fun showWelcomeNotification() {
        val context = applicationContext
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "পড়ার ক্যালেন্ডার",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "আপনার পড়ার অভ্যাস অনুযায়ী বুদ্ধিমান নোটিফিকেশন"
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
            context, Random.nextInt(),
            activityIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val quickTestIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("start_quick_test", true)
        }
        val quickTestPendingIntent = PendingIntent.getActivity(
            context, Random.nextInt(),
            quickTestIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val title = "আজকের পড়া শুরু করুন 🎯"
        val body = "আপনার পড়ার রেকর্ড অনুযায়ী পার্সোনালাইজড নোটিফিকেশন পেতে এখনই একটি পরীক্ষা দিন!\n\n" +
                "মাত্র ৫টি প্রশ্ন — শুরু করতে ক্লিক করুন 👇"

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .addAction(R.drawable.ic_notification, "▶ কুইক স্প্রিন্ট", quickTestPendingIntent)
            .setColor(android.graphics.Color.parseColor("#8B5CF6"))
            .build()

        notificationManager.notify(NOTIFICATION_ID, notification)
    }
}
