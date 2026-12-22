package com.ace.system

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import org.json.JSONObject
import java.util.Calendar

object Reminders {
    const val CHANNEL = "quests"
    const val REQ_EVENING = 1801
    const val REQ_LATE = 2301

    fun ensureChannel(ctx: Context) {
        try {
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(NotificationChannel(CHANNEL, "Daily Quest reminders", NotificationManager.IMPORTANCE_DEFAULT))
        } catch (_: Throwable) {
        }
    }

    private fun pending(ctx: Context, code: Int, hour: Int): PendingIntent {
        val i = Intent(ctx.applicationContext, ReminderReceiver::class.java)
        i.putExtra("hour", hour)
        i.putExtra("late", code == REQ_LATE)
        var flags = PendingIntent.FLAG_UPDATE_CURRENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) flags = flags or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(ctx.applicationContext, code, i, flags)
    }

    fun nextAt(hour: Int): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, hour)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        if (cal.timeInMillis <= System.currentTimeMillis() + 60000L) cal.add(Calendar.DAY_OF_YEAR, 1)
        return cal.timeInMillis
    }

    fun storedHours(ctx: Context): Pair<Int, Int> {
        var eve = 18
        var late = 23
        try {
            val raw = ctx.getSharedPreferences("system_state", Context.MODE_PRIVATE).getString("state", null)
            if (raw != null) {
                val j = JSONObject(raw)
                eve = j.optInt("reminderEvening", 18).coerceIn(0, 23)
                late = j.optInt("reminderLate", 23).coerceIn(0, 23)
            }
        } catch (_: Throwable) {
        }
        return eve to late
    }

    fun schedule(ctx: Context) {
        try {
            ensureChannel(ctx)
            val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val hours = storedHours(ctx)
            val pairs = listOf(REQ_EVENING to hours.first, REQ_LATE to hours.second)
            for (pair in pairs) {
                val pi = pending(ctx, pair.first, pair.second)
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextAt(pair.second), pi)
            }
        } catch (_: Throwable) {
        }
    }

    fun cancel(ctx: Context) {
        try {
            val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val hours = storedHours(ctx)
            am.cancel(pending(ctx, REQ_EVENING, hours.first))
            am.cancel(pending(ctx, REQ_LATE, hours.second))
        } catch (_: Throwable) {
        }
    }

    fun notifyDaily(ctx: Context, hour: Int, isLate: Boolean = false) {
        try {
            ensureChannel(ctx)
            val raw = ctx.getSharedPreferences("system_state", Context.MODE_PRIVATE).getString("state", null) ?: return
            val j = JSONObject(raw)
            if (!j.optBoolean("onboarded", false)) return
            if (!j.optBoolean("reminders", false)) return
            if (j.optBoolean("dailyCompleted", false)) return
            if (j.optString("dailyDoneDate", "") != todayStr()) return
            val daily = j.optJSONArray("daily")
            var done = 0
            val total = daily?.length() ?: 0
            if (daily != null) {
                for (i in 0 until daily.length()) {
                    if (daily.optJSONObject(i)?.optBoolean("done", false) == true) done += 1
                }
            }
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val i = Intent(ctx.applicationContext, MainActivity::class.java)
            var flags = PendingIntent.FLAG_UPDATE_CURRENT
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) flags = flags or PendingIntent.FLAG_IMMUTABLE
            val pi = PendingIntent.getActivity(ctx.applicationContext, 7, i, flags)
            val late = isLate
            val title = if (late) "Penalty in 1 hour" else "Daily Quest"
            val body = if (late) "$done/$total done. Clear the rest before midnight or the System takes 20 HP."
            else "$done/$total done. Clear every quest before midnight."
            val n = Notification.Builder(ctx.applicationContext, CHANNEL)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText(body)
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build()
            nm.notify(if (late) REQ_LATE else REQ_EVENING, n)
        } catch (_: Throwable) {
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val hour = intent.getIntExtra("hour", 18)
        val late = intent.getBooleanExtra("late", false)
        Reminders.notifyDaily(context, hour, late)
        Reminders.schedule(context)
    }
}
