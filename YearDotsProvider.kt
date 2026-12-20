package com.example.yeardots

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.util.TypedValue
import android.widget.RemoteViews
import java.time.LocalDate
import java.time.ZoneId

class YearDotsProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context?, appWidgetManager: AppWidgetManager?, appWidgetIds: IntArray?) {
        if (context == null || appWidgetManager == null || appWidgetIds == null) return
        for (id in appWidgetIds) updateOne(context, appWidgetManager, id)
        scheduleMidnight(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context?,
        appWidgetManager: AppWidgetManager?,
        appWidgetId: Int,
        newOptions: Bundle?,
    ) {
        if (context == null || appWidgetManager == null) return
        updateOne(context, appWidgetManager, appWidgetId)
    }

    override fun onEnabled(context: Context?) {
        if (context != null) scheduleMidnight(context)
    }

    override fun onReceive(context: Context?, intent: Intent?) {
        super.onReceive(context, intent)
        if (context == null || intent == null) return
        when (intent.action) {
            ACTION_MIDNIGHT,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_BOOT_COMPLETED,
            -> {
                updateAll(context)
                scheduleMidnight(context)
            }
        }
    }

    companion object {
        const val ACTION_MIDNIGHT = "com.example.yeardots.MIDNIGHT"

        fun updateAll(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx)
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, YearDotsProvider::class.java))
            for (id in ids) updateOne(ctx, mgr, id)
        }

        fun updateOne(ctx: Context, mgr: AppWidgetManager, id: Int) {
            val opts = mgr.getAppWidgetOptions(id)
            val landscape = ctx.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
            val rawW = opts.getInt(
                if (landscape) AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH else AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,
            )
            val rawH = opts.getInt(
                if (landscape) AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT else AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,
            )
            val w = if (rawW > 0) rawW.toFloat() else 250f
            val h = if (rawH > 0) rawH.toFloat() else 110f

            val views = RemoteViews(ctx.packageName, R.layout.widget_dots)
            views.setImageViewBitmap(R.id.img, WidgetPainter.paint(ctx, w, h))
            val open = PendingIntent.getActivity(
                ctx, 0, Intent(ctx, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            views.setOnClickPendingIntent(android.R.id.background, open)
            views.setViewOutlinePreferredRadius(android.R.id.background, 24f, TypedValue.COMPLEX_UNIT_DIP)
            try {
                mgr.updateAppWidget(id, views)
            } catch (e: Exception) {
                // launcher busy; the next update will fix it
            }
        }

        /** Wakes the widget just after midnight so the next dot lights up. */
        fun scheduleMidnight(ctx: Context) {
            try {
                val am = ctx.getSystemService(AlarmManager::class.java)
                val next = LocalDate.now().plusDays(1)
                    .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() + 2000L
                val pi = PendingIntent.getBroadcast(
                    ctx, 1,
                    Intent(ctx, YearDotsProvider::class.java).setAction(ACTION_MIDNIGHT),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pi)
            } catch (e: Exception) {
                // the 30-minute refresh still keeps it right
            }
        }
    }
}
