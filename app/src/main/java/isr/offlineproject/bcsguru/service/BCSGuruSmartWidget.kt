package isr.offlineproject.bcsguru.service

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import isr.offlineproject.bcsguru.MainActivity
import isr.offlineproject.bcsguru.R
import isr.offlineproject.bcsguru.repository.QuestionRepository
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * "BCS Guru Smart" home-screen widget — a live, personalized study dashboard.
 *
 * Unlike the plain Daily Dose widget it shows real stats computed from the
 * user's own exam history and profile: preparation accuracy, study streak, XP,
 * today's question count with a progress bar toward the daily goal, an
 * adaptive Bangla message (time-of-day greeting, goal nearly/fully met, or a
 * nudge to start), and quick actions that deep-link into Practice and the
 * statistics zone. The widget refreshes itself every 30 minutes AND is nudged
 * immediately whenever a result is saved (see QuestionRepository.saveResult),
 * so it never shows stale numbers.
 */
class BCSGuruSmartWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            try {
                updateAppWidget(context, appWidgetManager, appWidgetId)
            } catch (e: Exception) {
                // One broken instance must never prevent the others from updating.
                android.util.Log.w("WIDGET", "Smart widget update failed for id $appWidgetId", e)
            }
        }
    }

    companion object {
        private val BN_DIGITS = mapOf(
            '0' to '০', '1' to '১', '2' to '২', '3' to '৩', '4' to '৪',
            '5' to '৫', '6' to '৬', '7' to '৭', '8' to '৮', '9' to '৯'
        )

        /** Format a number with Bangla digits, e.g. 12 -> "১২". */
        fun bn(number: Long): String = number.toString().map { BN_DIGITS[it] ?: it }.joinToString("")

        /**
         * Ask the launcher to re-render every placed instance of this widget.
         * Called after an exam result is saved so stats/goal progress stay live.
         * No-op when the widget isn't on any home screen.
         */
        fun requestUpdate(context: Context) {
            try {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(ComponentName(context, BCSGuruSmartWidget::class.java))
                if (ids.isEmpty()) return
                val intent = Intent(context, BCSGuruSmartWidget::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                context.sendBroadcast(intent)
            } catch (_: Exception) {
                // Never let a widget refresh break the exam flow.
            }
        }

        fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.bcs_guru_smart_widget_layout)
            try {
                // ── Compute live stats from the user's real data ──
                var accuracy = -1
                var streak = 0
                var todayCount = 0
                var xp = 0L
                var dailyGoal = 50
                try {
                    val repository = QuestionRepository(context)
                    val history = repository.getResults()
                    if (history.isNotEmpty()) {
                        val totalCorrect = history.sumOf { it.score }
                        val totalQuestions = history.sumOf { it.total }
                        accuracy = if (totalQuestions > 0) ((totalCorrect / totalQuestions) * 100).toInt() else 0
                        streak = computeStreak(history.map { it.date.split(" ")[0] })
                        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                        todayCount = history.filter { it.date.startsWith(today) }.sumOf { it.total }
                    }
                    xp = repository.getUserProfile().xp
                    dailyGoal = repository.getSettings().dailyGoal.let { if (it > 0) it else 50 }
                } catch (_: Exception) {
                    // Any failure just leaves the placeholder "–" values below.
                }

                // ── Header ──
                views.setTextViewText(
                    R.id.smart_widget_prep_badge,
                    if (accuracy >= 0) "প্রস্তুতি ${bn(accuracy.toLong())}%" else "--%"
                )

                // ── Stats row ──
                views.setTextViewText(R.id.smart_widget_streak, bn(streak.toLong()))
                views.setTextViewText(R.id.smart_widget_xp, bn(xp))
                views.setTextViewText(R.id.smart_widget_today, bn(todayCount.toLong()))

                // ── Daily goal progress ──
                val clampedToday = todayCount.coerceIn(0, dailyGoal)
                views.setProgressBar(R.id.smart_widget_goal_progress, dailyGoal, clampedToday, false)
                views.setTextViewText(R.id.smart_widget_goal_label, "${bn(todayCount.toLong())}/${bn(dailyGoal.toLong())}")

                // ── Adaptive smart message ──
                views.setTextViewText(R.id.smart_widget_message, smartMessage(todayCount, dailyGoal))

                // ── Taps: whole widget → home; buttons → deep links ──
                views.setOnClickPendingIntent(R.id.smart_widget_container, pendingIntent(context, 0, null))
                views.setOnClickPendingIntent(R.id.smart_widget_btn_practice, pendingIntent(context, 1, MainScreen.PRACTICE_SETUP))
                views.setOnClickPendingIntent(R.id.smart_widget_btn_stats, pendingIntent(context, 2, MainScreen.STATISTICS_ZONE))
            } catch (e: Exception) {
                // Never leave the widget unrendered — the static layout still shows.
                android.util.Log.w("WIDGET", "Smart widget populate failed", e)
            }
            appWidgetManager.updateAppWidget(appWidgetId, views)
            android.util.Log.d("WIDGET", "Smart widget views pushed for id=$appWidgetId")
        }

        /**
         * Streak of consecutive days (ending today or yesterday) with at least
         * one exam result — mirrors the streak shown in the app's dashboard.
         */
        private fun computeStreak(dates: List<String>): Int {
            if (dates.isEmpty()) return 0
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val today = sdf.format(Date())
            val yesterdayCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
            val yesterday = sdf.format(yesterdayCal.time)

            val sorted = dates.distinct().sortedDescending()
            if (sorted[0] != today && sorted[0] != yesterday) return 0

            var streak = 0
            var check = Calendar.getInstance()
            if (sorted[0] == yesterday) {
                // Streak alive through yesterday (no exam today yet): count
                // yesterday, then walk backwards from the day before.
                check.add(Calendar.DAY_OF_YEAR, -1)
                streak = 1
            }
            val dateSet = sorted.toSet()
            while (dateSet.contains(sdf.format(check.time))) {
                streak++
                check.add(Calendar.DAY_OF_YEAR, -1)
            }
            return streak
        }

        private fun smartMessage(todayCount: Int, dailyGoal: Int): String {
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            val greeting = when (hour) {
                in 5..11 -> "শুভ সকাল"
                in 12..16 -> "শুভ দুপুর"
                in 17..19 -> "শুভ সন্ধ্যা"
                else -> "শুভ রাত্রি"
            }
            return when {
                todayCount <= 0 ->
                    "$greeting! আজ ${bn(dailyGoal.toLong())}টি প্রশ্নের লক্ষ্য — অনুশীলন শুরু করুন 🚀"
                todayCount >= dailyGoal ->
                    "🎉 অভিনন্দন! আজকের লক্ষ্য (${bn(dailyGoal.toLong())}) পূরণ হয়েছে!"
                else ->
                    "আজ ${bn(todayCount.toLong())}/${bn(dailyGoal.toLong())} প্রশ্ন — আর ${bn((dailyGoal - todayCount).toLong())}টি বাকি! 💪"
            }
        }

        private fun pendingIntent(context: Context, requestCode: Int, screen: MainScreen?): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("from_widget", true)
                if (screen != null) putExtra("widget_open_screen", screen.name)
            }
            return PendingIntent.getActivity(
                context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
