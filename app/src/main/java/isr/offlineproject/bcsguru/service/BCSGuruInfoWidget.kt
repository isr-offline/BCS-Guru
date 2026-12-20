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

/**
 * "BCS Guru Info" home-screen widget — a dynamic, rotating info card.
 *
 * Cycles through the app's daily-dose library (vocabulary, quotes, GK facts,
 * tips…). Tapping "পরবর্তী তথ্য" sends a broadcast back to this provider,
 * which advances the card instantly — no launcher re-inflation needed.
 * Pure static RemoteViews (no collection views), refreshed every 30 minutes
 * and immediately when new doses are uploaded.
 */
class BCSGuruInfoWidget : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        // Let AppWidgetProvider handle the standard actions (ENABLED, UPDATE…).
        super.onReceive(context, intent)
        if (ACTION_ADVANCE == intent.action) {
            try {
                val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                prefs.edit().putInt(KEY_INDEX, prefs.getInt(KEY_INDEX, 0) + 1).apply()
                val manager = AppWidgetManager.getInstance(context)
                onUpdate(
                    context, manager,
                    manager.getAppWidgetIds(ComponentName(context, BCSGuruInfoWidget::class.java))
                )
            } catch (_: Exception) {
                // Never let a widget tap break anything.
            }
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            try {
                updateAppWidget(context, appWidgetManager, appWidgetId)
            } catch (e: Exception) {
                android.util.Log.w("WIDGET", "Info widget update failed for id $appWidgetId", e)
            }
        }
    }

    companion object {
        const val ACTION_ADVANCE = "isr.offlineproject.bcsguru.action.INFO_WIDGET_ADVANCE"
        private const val PREFS = "bcs_guru_info_widget"
        private const val KEY_INDEX = "index"

        fun requestUpdate(context: Context) {
            try {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(ComponentName(context, BCSGuruInfoWidget::class.java))
                if (ids.isEmpty()) return
                val intent = Intent(context, BCSGuruInfoWidget::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                context.sendBroadcast(intent)
            } catch (_: Exception) {
            }
        }

        fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.bcs_guru_info_widget_layout)
            try {
                val dose = currentDose(context)
                views.setTextViewText(R.id.info_widget_category, dose.type.getDisplayName())
                views.setTextViewText(R.id.info_widget_title, dose.title)
                views.setTextViewText(R.id.info_widget_content, dose.content)

                // Whole widget → app; "পরবর্তী তথ্য" → broadcast that advances.
                val openApp = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra("from_widget", true)
                }
                views.setOnClickPendingIntent(
                    R.id.info_widget_container,
                    PendingIntent.getActivity(
                        context, 0, openApp,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                )
                val advance = Intent(context, BCSGuruInfoWidget::class.java).setAction(ACTION_ADVANCE)
                views.setOnClickPendingIntent(
                    R.id.info_widget_next,
                    PendingIntent.getBroadcast(
                        context, 1, advance,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                )
            } catch (e: Exception) {
                android.util.Log.w("WIDGET", "Info widget populate failed", e)
            }
            appWidgetManager.updateAppWidget(appWidgetId, views)
            android.util.Log.d("WIDGET", "Info widget views pushed for id=$appWidgetId")
        }

        /** The card at the current rotation index (index advances on tap). */
        private fun currentDose(context: Context): DailyDose {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val index = prefs.getInt(KEY_INDEX, 0)
            val doses = try {
                DailyDoseRepository(context).getDailyDoses()
            } catch (_: Exception) {
                emptyList()
            }
            if (doses.isEmpty()) return fallback(index)
            return doses[index % doses.size]
        }

        private fun fallback(index: Int): DailyDose {
            val list = listOf(
                DailyDose("v1", DoseType.VOCABULARY, "Persistence", "Firm or obstinate continuance in a course of action."),
                DailyDose("q1", DoseType.QUOTATION, "আজকের উক্তি", "শিক্ষা জাতির মেরুদণ্ড — প্রতিদিন একটু পড়ুন।"),
                DailyDose("g1", DoseType.FACT_GK, "সাধারণ জ্ঞান", "বাংলাদেশের জাতীয় সংসদ ভবনের স্থপতি লুই কান।"),
                DailyDose("m1", DoseType.MATH_TIP, "গণিত শর্টকাট", "বর্গের যোগফল: a²+b² = (a+b)² − 2ab।"),
                DailyDose("t1", DoseType.TIP, "প্রস্তুতি টিপস", "প্রতিদিন ৫০টি প্রশ্ন — ধারাবাহিকতাই সাফল্যের চাবিকাঠি।")
            )
            return list[index % list.size]
        }
    }
}
