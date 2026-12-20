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
import isr.offlineproject.bcsguru.model.DailyDose
import isr.offlineproject.bcsguru.model.DoseType
import isr.offlineproject.bcsguru.repository.DailyDoseRepository
import isr.offlineproject.bcsguru.repository.QuestionRepository
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * "BCS Guru" home-screen widget — the daily dose, made smart.
 *
 * Shows today's daily dose (title + content) plus a live prep snapshot:
 * accuracy badge, study streak, XP and today's question count. Everything is
 * plain static RemoteViews — no RemoteViewsService / collection views — so the
 * widget inflates reliably on every launcher (the old AdapterViewFlipper
 * binding was a "Cannot load widget" source on modern Android).
 *
 * Refreshes every 30 minutes and is nudged immediately when an exam result is
 * saved or new daily doses are uploaded.
 */
class BCSGuruWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            try {
                updateAppWidget(context, appWidgetManager, appWidgetId)
            } catch (e: Exception) {
                // One broken instance must never prevent the others from updating.
                android.util.Log.w("WIDGET", "Daily widget update failed for id $appWidgetId", e)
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
         * (used when results are saved or new doses arrive). No-op when the
         * widget isn't on any home screen.
         */
        fun requestUpdate(context: Context) {
            try {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(ComponentName(context, BCSGuruWidget::class.java))
                if (ids.isEmpty()) return
                val intent = Intent(context, BCSGuruWidget::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                context.sendBroadcast(intent)
            } catch (_: Exception) {
                // Never let a widget refresh break the study flow.
            }
        }

        fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.bcs_guru_widget_layout)
            try {
                // ── Live stats from real data ──
                var accuracy = -1
                var streak = 0
                var todayCount = 0
                var xp = 0L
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
                } catch (_: Exception) {
                    // Any failure just leaves the placeholder values below.
                }

                views.setTextViewText(
                    R.id.widget_prep_level,
                    if (accuracy >= 0) "প্রস্তুতি ${bn(accuracy)}%" else "--%"
                )
                views.setTextViewText(R.id.widget_streak, bn(streak))
                views.setTextViewText(R.id.widget_xp, bn(xp))
                views.setTextViewText(R.id.widget_today, bn(todayCount))

                // ── Today's daily dose (static — one card, rotates daily) ──
                val dose = pickDose(context)
                views.setTextViewText(R.id.widget_dose_title, dose.title)
                views.setTextViewText(R.id.widget_dose_content, dose.content)

                // ── Taps: whole widget or the button → app (daily doses live
                //    on the home screen). ──
                val openApp = pendingIntent(context, 0)
                views.setOnClickPendingIntent(R.id.widget_container, openApp)
                views.setOnClickPendingIntent(R.id.btn_open, openApp)
            } catch (e: Exception) {
                // Never leave the widget unrendered — the static layout still shows.
                android.util.Log.w("WIDGET", "Daily widget populate failed", e)
            }
            appWidgetManager.updateAppWidget(appWidgetId, views)
            android.util.Log.d("WIDGET", "Daily widget views pushed for id=$appWidgetId")
        }

        /** One dose for today — stable within a day, rotates daily. */
        private fun pickDose(context: Context): DailyDose {
            val fallback = listOf(
                DailyDose("f1", DoseType.VOCABULARY, "Word of the Day", "Persistence", "Firm or obstinate continuance in a course of action."),
                DailyDose("f2", DoseType.QUOTATION, "আজকের উক্তি", "শিক্ষা জাতির মেরুদণ্ড", "প্রতিদিন একটু পড়ুন, সাফল্য নিশ্চিত।")
            )
            return try {
                val doses = DailyDoseRepository(context).getDailyDoses()
                if (doses.isEmpty()) {
                    fallback[0]
                } else {
                    val day = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
                    doses[day % doses.size]
                }
            } catch (_: Exception) {
                fallback[0]
            }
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

        private fun pendingIntent(context: Context, requestCode: Int): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("from_widget", true)
            }
            return PendingIntent.getActivity(
                context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
