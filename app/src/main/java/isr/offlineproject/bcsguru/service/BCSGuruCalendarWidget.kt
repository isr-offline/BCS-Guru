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
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * "BCS Guru Calendar" home-screen widget — today at a glance.
 *
 * Big Bangla weekday + date, a week strip with today highlighted, and the
 * daily-goal progress bar. Pure static RemoteViews, refreshed every 30
 * minutes and immediately when an exam result is saved (the goal bar moves
 * with today's question count).
 */
class BCSGuruCalendarWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            try {
                updateAppWidget(context, appWidgetManager, appWidgetId)
            } catch (e: Exception) {
                android.util.Log.w("WIDGET", "Calendar widget update failed for id $appWidgetId", e)
            }
        }
    }

    companion object {
        private val BN_DIGITS = mapOf(
            '0' to '০', '1' to '১', '2' to '২', '3' to '৩', '4' to '৪',
            '5' to '৫', '6' to '৬', '7' to '৭', '8' to '৮', '9' to '৯'
        )
        private val WEEKDAYS = listOf("রবিবার", "সোমবার", "মঙ্গলবার", "বুধবার", "বৃহস্পতিবার", "শুক্রবার", "শনিবার")
        private val WEEK_SHORT = listOf("র", "সো", "ম", "বু", "বৃ", "শু", "শ")
        private val MONTHS = listOf(
            "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
            "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
        )

        fun bn(number: Int): String = number.toString().map { BN_DIGITS[it] ?: it }.joinToString("")

        fun requestUpdate(context: Context) {
            try {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(ComponentName(context, BCSGuruCalendarWidget::class.java))
                if (ids.isEmpty()) return
                val intent = Intent(context, BCSGuruCalendarWidget::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                context.sendBroadcast(intent)
            } catch (_: Exception) {
            }
        }

        fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.bcs_guru_calendar_widget_layout)
            try {
                val cal = Calendar.getInstance()
                val dowIndex = cal.get(Calendar.DAY_OF_WEEK) - 1   // 0 = রবিবার
                val day = cal.get(Calendar.DAY_OF_MONTH)
                val month = cal.get(Calendar.MONTH)
                val year = cal.get(Calendar.YEAR)

                views.setTextViewText(
                    R.id.cal_widget_date,
                    "${bn(day)} ${MONTHS[month]} ${bn(year)}"
                )
                views.setTextViewText(R.id.cal_widget_weekday, WEEKDAYS[dowIndex])

                // Week strip: today highlighted (white pill), others dim.
                for (i in 0..6) {
                    val dayId = when (i) {
                        0 -> R.id.cal_day_0; 1 -> R.id.cal_day_1; 2 -> R.id.cal_day_2
                        3 -> R.id.cal_day_3; 4 -> R.id.cal_day_4; 5 -> R.id.cal_day_5
                        else -> R.id.cal_day_6
                    }
                    views.setTextViewText(dayId, WEEK_SHORT[i])
                    if (i == dowIndex) {
                        views.setInt(dayId, "setBackgroundResource", R.drawable.widget_day_active)
                        views.setTextColor(dayId, 0xFF4F46E5.toInt())
                    } else {
                        views.setInt(dayId, "setBackgroundResource", 0)
                        views.setTextColor(dayId, 0xCCFFFFFF.toInt())
                    }
                }

                // Daily-goal progress (today's questions vs configured goal).
                var todayCount = 0
                var dailyGoal = 50
                try {
                    val repository = QuestionRepository(context)
                    val history = repository.getResults()
                    val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                    todayCount = history.filter { it.date.startsWith(today) }.sumOf { it.total }
                    dailyGoal = repository.getSettings().dailyGoal.let { if (it > 0) it else 50 }
                } catch (_: Exception) {
                }
                views.setProgressBar(
                    R.id.cal_widget_goal_progress, dailyGoal, todayCount.coerceIn(0, dailyGoal), false
                )
                views.setTextViewText(
                    R.id.cal_widget_goal_label, "${bn(todayCount)}/${bn(dailyGoal)}"
                )

                val openApp = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra("from_widget", true)
                }
                views.setOnClickPendingIntent(
                    R.id.cal_widget_container,
                    PendingIntent.getActivity(
                        context, 0, openApp,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                )
            } catch (e: Exception) {
                android.util.Log.w("WIDGET", "Calendar widget populate failed", e)
            }
            appWidgetManager.updateAppWidget(appWidgetId, views)
            android.util.Log.d("WIDGET", "Calendar widget views pushed for id=$appWidgetId")
        }
    }
}
