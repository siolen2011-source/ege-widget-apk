package com.sava.egetracker

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.SystemClock
import android.widget.RemoteViews
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

class StudyWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_TOGGLE) {
            val subject = intent.getStringExtra("subject") ?: return
            toggleSubject(context, subject)
            updateAllWidgets(context)
        }
    }

    companion object {
        const val PREFS = "ege_widget_prefs"
        const val ACTION_TOGGLE = "com.sava.egetracker.ACTION_TOGGLE"

        fun getElapsedMs(context: Context, subject: String): Long {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            var total = prefs.getLong("${subject}_ms", 0L)
            val active = prefs.getString("active_subject", null)
            val startedAt = prefs.getLong("started_at", 0L)
            if (active == subject && startedAt > 0L) {
                val now = SystemClock.elapsedRealtime()
                if (now >= startedAt) {
                    total += (now - startedAt)
                }
            }
            return total
        }

        fun stopCurrent(context: Context) {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val active = prefs.getString("active_subject", null)
            val startedAt = prefs.getLong("started_at", 0L)
            val editor = prefs.edit()
            if (active != null && startedAt > 0L) {
                val now = SystemClock.elapsedRealtime()
                val delta = if (now >= startedAt) (now - startedAt) else 0L
                val prev = prefs.getLong("${active}_ms", 0L)
                editor.putLong("${active}_ms", prev + delta)
            }
            editor.remove("active_subject")
            editor.remove("started_at")
            editor.apply()
        }

        fun toggleSubject(context: Context, subject: String) {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val active = prefs.getString("active_subject", null)
            if (active == subject) {
                stopCurrent(context)
            } else {
                stopCurrent(context)
                prefs.edit()
                    .putString("active_subject", subject)
                    .putLong("started_at", SystemClock.elapsedRealtime())
                    .apply()
            }
        }

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, StudyWidgetProvider::class.java))
            for (id in ids) {
                updateWidget(context, manager, id)
            }
        }

        fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_layout)
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val active = prefs.getString("active_subject", null)

            val daysLeft = ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.of(2027, 5, 24)).coerceAtLeast(0)
            views.setTextViewText(R.id.tv_ege_days, "ДО ЕГЭ: $daysLeft ДН.")

            val openAppIntent = Intent(context, MainActivity::class.java)
            val openAppPending = PendingIntent.getActivity(
                context, 0, openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openAppPending)

            bindRow(context, views, "physics", "⚛ Физика", R.id.tv_physics, R.id.btn_physics, active == "physics", 1)
            bindRow(context, views, "math", "📐 Профмат", R.id.tv_math, R.id.btn_math, active == "math", 2)
            bindRow(context, views, "russian", "✒ Русский", R.id.tv_russian, R.id.btn_russian, active == "russian", 3)

            manager.updateAppWidget(widgetId, views)
        }

        private fun bindRow(
            context: Context,
            views: RemoteViews,
            key: String,
            label: String,
            tvId: Int,
            btnId: Int,
            isActive: Boolean,
            reqCode: Int
        ) {
            val hours = getElapsedMs(context, key) / 3600000.0
            val formatted = String.format(Locale.US, "%.1f ч", hours)
            val dot = if (isActive) "  ●" else ""
            views.setTextViewText(tvId, "$label   $formatted$dot")
            views.setTextColor(tvId, if (isActive) Color.parseColor("#E88CA8") else Color.parseColor("#ECEEF2"))

            views.setTextViewText(btnId, if (isActive) "СТОП" else "СТАРТ")
            views.setTextColor(btnId, if (isActive) Color.parseColor("#F2A2A2") else Color.parseColor("#ECEEF2"))
            views.setInt(btnId, "setBackgroundResource", if (isActive) R.drawable.btn_stop_bg else R.drawable.btn_start_bg)

            val toggleIntent = Intent(context, StudyWidgetProvider::class.java).apply {
                action = ACTION_TOGGLE
                putExtra("subject", key)
            }
            val pending = PendingIntent.getBroadcast(
                context, reqCode, toggleIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(btnId, pending)
        }
    }
}
