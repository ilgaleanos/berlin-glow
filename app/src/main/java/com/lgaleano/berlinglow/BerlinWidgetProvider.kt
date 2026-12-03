package com.lgaleano.berlinglow

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.provider.AlarmClock
import android.os.Bundle
import android.widget.RemoteViews
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

class BerlinWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_TICK = "com.lgaleano.berlinglow.ACTION_TICK"
        private val dateFormat = SimpleDateFormat("d 'de' MMMM 'de' yyyy", Locale("es", "ES"))
        private val dateFormatShort = SimpleDateFormat("d MMM yyyy", Locale("es", "ES"))

        private fun alarmIntent(context: Context): PendingIntent {
            val intent = Intent(context, BerlinWidgetProvider::class.java).apply { action = ACTION_TICK }
            return PendingIntent.getBroadcast(
                context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        /** Next wall-clock minute boundary (second 0), so the widget redraws exactly on the
         *  minute instead of at whatever offset it happened to be enabled at. */
        private fun nextMinuteBoundary(): Long {
            val now = System.currentTimeMillis()
            return (now / 60_000L + 1) * 60_000L
        }

        /** Exact alarm at the next :00. Since Android 12 the system stretches any setWindow
         *  window shorter than 10 minutes up to 10 minutes, so the old 5 s window let the widget
         *  lag by several minutes. USE_EXACT_ALARM (API 33+, auto-granted) and
         *  SCHEDULE_EXACT_ALARM (API 31-32) make setExact available without a settings screen.
         *  RTC (non-wakeup): with the screen off the alarm waits and fires as soon as the
         *  device wakes, so it costs no battery while nobody is looking. */
        fun scheduleNextTick(context: Context) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
            if (canExact) {
                am.setExact(AlarmManager.RTC, nextMinuteBoundary(), alarmIntent(context))
            } else {
                am.setWindow(AlarmManager.RTC, nextMinuteBoundary(), 5_000L, alarmIntent(context))
            }
        }

        /** Broadcasts after which the tick chain must be re-armed: a reboot or app update drops
         *  pending alarms, and a clock/timezone change makes the scheduled boundary wrong. */
        private val RESCHEDULE_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
        )

        fun cancelTicks(context: Context) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.cancel(alarmIntent(context))
        }

        fun updateAll(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(android.content.ComponentName(context, BerlinWidgetProvider::class.java))
            for (id in ids) updateWidget(context, mgr, id)
        }

        /** Pixel size to render at: the widget's actual placed size (from its options bundle),
         *  converted from dp to px at this device's density, so the bitmap is drawn crisp instead
         *  of being drawn small and stretched by the ImageView. */
        private fun targetSizePx(context: Context, options: Bundle): Pair<Int, Int> {
            val density = context.resources.displayMetrics.density
            val minWDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 160)
            val minHDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 190)
            val maxWDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, minWDp)
            val maxHDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, minHDp)
            // Portrait home screen: width is the narrow (min) dimension, height the tall (max) one.
            val wDp = maxOf(minWDp, 1)
            val hDp = maxOf(maxHDp, minHDp, 1)
            val wPx = (wDp * density).roundToInt().coerceIn(120, 1080)
            val hPx = (hDp * density).roundToInt().coerceIn(140, 1440)
            return wPx to hPx
        }

        /** Tapping the widget opens the clock app's alarm list (whichever app handles
         *  AlarmClock.ACTION_SHOW_ALARMS), so alarms can be set straight from the home screen. */
        private fun showAlarmsIntent(context: Context): PendingIntent {
            val intent = Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return PendingIntent.getActivity(
                context, 1, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        fun updateWidget(context: Context, mgr: AppWidgetManager, appWidgetId: Int) {
            val options = mgr.getAppWidgetOptions(appWidgetId)
            val (w, h) = targetSizePx(context, options)
            val bmp = renderClock(context, w, h)
            val views = RemoteViews(context.packageName, R.layout.widget_layout)
            views.setImageViewBitmap(R.id.widget_image, bmp)
            views.setOnClickPendingIntent(R.id.widget_image, showAlarmsIntent(context))
            mgr.updateAppWidget(appWidgetId, views)
        }

        private fun renderClock(context: Context, canvasW: Int, canvasH: Int): Bitmap {
            val cal = Calendar.getInstance()
            val hour = cal.get(Calendar.HOUR_OF_DAY)
            val minute = cal.get(Calendar.MINUTE)
            val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // 1=Sunday..7=Saturday

            val layout = BerlinLayout(canvasW, canvasH)
            val bmp = Bitmap.createBitmap(canvasW, canvasH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)

            // Transparent background: the widget blends with the home-screen wallpaper
            // instead of a solid black box.

            layout.rows.getValue("week").forEachIndexed { i, rect ->
                val state = when (BerlinClockLogic.weekState(i, dayOfWeek)) {
                    BerlinClockLogic.WeekState.PAST -> "yellow_on"
                    BerlinClockLogic.WeekState.TODAY -> "red_on"
                    BerlinClockLogic.WeekState.OFF -> "yellow_off"
                }
                LampRenderer.draw(canvas, rect, state)
            }

            for (row in listOf("hours_5", "hours_1", "minutes_5", "minutes_1")) {
                val value = when (row) {
                    "hours_5", "hours_1" -> hour
                    else -> minute
                }
                layout.rows.getValue(row).forEachIndexed { i, rect ->
                    val color = BerlinClockLogic.lampColor(row, i)
                    val on = BerlinClockLogic.lampOn(row, i, value)
                    LampRenderer.draw(canvas, rect, color + if (on) "_on" else "_off")
                }
            }

            val density = context.resources.displayMetrics.density
            val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(38, 255, 255, 255)
                strokeWidth = maxOf(1f, density)
            }
            canvas.drawLine(layout.dividerX0, layout.dividerY1, layout.dividerX1, layout.dividerY1, dividerPaint)
            canvas.drawLine(layout.dividerX0, layout.dividerY2, layout.dividerX1, layout.dividerY2, dividerPaint)

            val typeface = runCatching { Typeface.createFromAsset(context.assets, "fonts/Inter.ttf") }.getOrNull()
            val shadowColor = Color.argb(200, 0, 0, 0)

            // Single-line date, bright with a strong shadow so it reads over any wallpaper.
            val datePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
                color = Color.parseColor("#F2F2F5")
                textSize = (15f * density).coerceIn(13f * density, 18f * density)
                textAlign = Paint.Align.CENTER
                letterSpacing = 0.01f
                typeface?.let { this.typeface = it }
                setShadowLayer(5f * density, 0f, 1f * density, shadowColor)
            }

            var dateText = dateFormat.format(cal.time)
            val maxTextWidth = layout.dividerX1 - layout.dividerX0
            if (datePaint.measureText(dateText) > maxTextWidth) {
                dateText = dateFormatShort.format(cal.time)
            }
            val fm = datePaint.fontMetrics
            val textY = layout.dateCenterY - (fm.ascent + fm.descent) / 2f
            canvas.drawText(dateText, canvasW / 2f, textY, datePaint)

            return bmp
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) updateWidget(context, appWidgetManager, id)
        scheduleNextTick(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle
    ) {
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    override fun onEnabled(context: Context) {
        scheduleNextTick(context)
    }

    override fun onDisabled(context: Context) {
        cancelTicks(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_TICK || intent.action in RESCHEDULE_ACTIONS) {
            updateAll(context)
            scheduleNextTick(context)
        }
    }
}
