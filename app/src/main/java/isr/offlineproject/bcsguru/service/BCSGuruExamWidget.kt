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
import java.util.Date
import java.util.Locale

/**
 * "BCS Guru Exam" home-screen widget — a live exam-performance dashboard.
 *
 * Shows overall accuracy, total exams taken, best and last score, plus the
 * daily-goal progress bar and an adaptive message. Quick actions deep-link
 * into Practice Setup and the Statistics Zone. Pure static RemoteViews (no
 * collection views), refreshed every 30 minutes and immediately whenever a
 * result is saved (see QuestionRepository.saveResult).
 */
class BCSGuruExamWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            try {
                updateAppWidget(context, appWidgetManager, appWidgetId)
            } catch (e: Exception) {
                // One broken instance must never prevent the others from updating.
                android.util.Log.w("WIDGET", "Exam widget update failed for id $appWidgetId", e)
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
        fun bn(number: Int): String = bn(number.toLong())

        /**
         * Ask the launcher to re-render every placed instance of this widget
         * (called after an exam result is saved so stats stay live).
         */
        fun requestUpdate(context: Context) {
            try {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(ComponentName(context, BCSGuruExamWidget::class.java))
                if (ids.isEmpty()) return
                val intent = Intent(context, BCSGuruExamWidget::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                context.sendBroadcast(intent)
            } catch (_: Exception) {
                // Never let a widget refresh break the exam flow.
            }
        }

        fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.bcs_guru_exam_widget_layout)
            try {
                // ── Compute live exam stats from the user's real data ──
                var accuracy = -1
                var totalExams = 0
                var bestPct = 0
                var lastPct = -1
                var todayCount = 0
                var dailyGoal = 50
                try {
                    val repository = QuestionRepository(context)
                    val history = repository.getResults()
                    totalExams = history.size
                    if (history.isNotEmpty()) {
                        val totalCorrect = history.sumOf { it.score }
                        val totalQuestions = history.sumOf { it.total }
                        accuracy = if (totalQuestions > 0) ((totalCorrect / totalQuestions) * 100).toInt() else 0
                        bestPct = history.maxOf { r ->
                            if (r.total > 0) ((r.score / r.total) * 100).toInt() else 0
                        }
                        val last = history.last()
                        lastPct = if (last.total > 0) ((last.score / last.total) * 100).toInt() else 0
                        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                        todayCount = history.filter { it.date.startsWith(today) }.sumOf { it.total }
                    }
                    dailyGoal = repository.getSettings().dailyGoal.let { if (it > 0) it else 50 }
                } catch (_: Exception) {
                    // Any failure just leaves the placeholder values below.
                }

                views.setTextViewText(
                    R.id.exam_widget_prep_badge,
                    if (accuracy >= 0) "প্রস্তুতি ${bn(accuracy)}%" else "--%"
                )
                views.setTextViewText(R.id.exam_widget_total, bn(totalExams))
                views.setTextViewText(R.id.exam_widget_best, if (bestPct > 0) "${bn(bestPct)}%" else "--")
                views.setTextViewText(R.id.exam_widget_last, if (lastPct >= 0) "${bn(lastPct)}%" else "--")

                val clampedToday = todayCount.coerceIn(0, dailyGoal)
                views.setProgressBar(R.id.exam_widget_goal_progress, dailyGoal, clampedToday, false)
                views.setTextViewText(R.id.exam_widget_goal_label, "${bn(todayCount)}/${bn(dailyGoal)}")

                views.setTextViewText(R.id.exam_widget_message, smartMessage(totalExams, todayCount, dailyGoal, lastPct))

                // ── Taps: whole widget → home; buttons → deep links ──
                views.setOnClickPendingIntent(R.id.exam_widget_container, pendingIntent(context, 0, null))
                views.setOnClickPendingIntent(R.id.exam_widget_btn_test, pendingIntent(context, 1, MainScreen.PRACTICE_SETUP))
                views.setOnClickPendingIntent(R.id.exam_widget_btn_stats, pendingIntent(context, 2, MainScreen.STATISTICS_ZONE))
            } catch (e: Exception) {
                // Never leave the widget unrendered — the static layout still shows.
                android.util.Log.w("WIDGET", "Exam widget populate failed", e)
            }
            appWidgetManager.updateAppWidget(appWidgetId, views)
            android.util.Log.d("WIDGET", "Exam widget views pushed for id=$appWidgetId")
        }

        private fun smartMessage(totalExams: Int, todayCount: Int, dailyGoal: Int, lastPct: Int): String {
            return when {
                totalExams == 0 ->
                    "প্রথম টেস্ট দিন! ২০০টি প্রশ্নের ফুল পরীক্ষা 🚀"
                todayCount >= dailyGoal ->
                    "🎉 আজকের লক্ষ্য (${bn(dailyGoal.toLong())}) পূরণ হয়েছে!"
                lastPct >= 0 -> {
                    val remaining = (dailyGoal - todayCount).coerceAtLeast(0)
                    val praise = if (lastPct >= 80) "দারুণ!" else "আরও ভালো করতে পারবেন!"
                    "সর্বশেষ ${bn(lastPct.toLong())}% — $praise আজ আর ${bn(remaining.toLong())}টি বাকি 💪"
                }
                else ->
                    "আজ ${bn(todayCount.toLong())}/${bn(dailyGoal.toLong())} প্রশ্ন — টেস্ট দিন! 💪"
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
