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
import java.util.Calendar

/**
 * "BCS Guru Clock" home-screen widget — a self-ticking analog clock.
 *
 * The AnalogClock view is on the RemoteViews whitelist and updates itself
 * every minute (a TextView can't tick, and updatePeriodMillis is capped at
 * 30 minutes). The provider only fills in the Bangla date line, which changes
 * once a day — perfect for the slow periodic refresh.
 */
class BCSGuruClockWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            try {
                updateAppWidget(context, appWidgetManager, appWidgetId)
            } catch (e: Exception) {
                android.util.Log.w("WIDGET", "Clock widget update failed for id $appWidgetId", e)
            }
        }
    }

    companion object {
        private val BN_DIGITS = mapOf(
            '0' to '০', '1' to '১', '2' to '২', '3' to '৩', '4' to '৪',
            '5' to '৫', '6' to '৬', '7' to '৭', '8' to '৮', '9' to '৯'
        )
        private val WEEKDAYS = listOf("রবিবার", "সোমবার", "মঙ্গলবার", "বুধবার", "বৃহস্পতিবার", "শুক্রবার", "শনিবার")
        private val MONTHS = listOf(
            "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
            "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
        )

        fun bn(number: Int): String = number.toString().map { BN_DIGITS[it] ?: it }.joinToString("")

        fun requestUpdate(context: Context) {
            try {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(ComponentName(context, BCSGuruClockWidget::class.java))
                if (ids.isEmpty()) return
                val intent = Intent(context, BCSGuruClockWidget::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                context.sendBroadcast(intent)
            } catch (_: Exception) {
            }
        }

        fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.bcs_guru_clock_widget_layout)
            try {
                val cal = Calendar.getInstance()
                val dow = WEEKDAYS[cal.get(Calendar.DAY_OF_WEEK) - 1]
                val day = bn(cal.get(Calendar.DAY_OF_MONTH))
                val month = MONTHS[cal.get(Calendar.MONTH)]
                views.setTextViewText(R.id.clock_widget_date, "$dow, $day $month")

                val openApp = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra("from_widget", true)
                }
                views.setOnClickPendingIntent(
                    R.id.clock_widget_container,
                    PendingIntent.getActivity(
                        context, 0, openApp,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                )
            } catch (e: Exception) {
                android.util.Log.w("WIDGET", "Clock widget populate failed", e)
            }
            appWidgetManager.updateAppWidget(appWidgetId, views)
            android.util.Log.d("WIDGET", "Clock widget views pushed for id=$appWidgetId")
        }
    }
}
