package com.agon.app.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.agon.app.MainActivity
import com.agon.app.data.Settings
import com.agon.app.domain.Prayer
import com.agon.app.domain.PrayerCalculator
import com.agon.app.util.SyriaTime
import java.time.LocalDate

object AlarmScheduler {
    const val EXTRA_PRAYER = "prayer"
    const val EXTRA_AT = "at"
    private const val DAYS = 4

    fun canExact(context: Context): Boolean {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
    }

    private fun pending(context: Context, code: Int, prayer: Prayer?, at: Long): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java)
            .setAction("com.agon.app.PRAYER_$code")
            .putExtra(EXTRA_PRAYER, prayer?.name)
            .putExtra(EXTRA_AT, at)
        return PendingIntent.getBroadcast(context, code, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    /** Cancels and re-creates alarms for the enabled prayers over the next few days. */
    fun reschedule(context: Context, settings: Settings) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        for (code in 0 until DAYS * Prayer.entries.size) am.cancel(pending(context, code, null, 0))
        if (settings.alarms.isEmpty()) return

        val now = System.currentTimeMillis()
        val today: LocalDate = SyriaTime.today()
        val show = PendingIntent.getActivity(
            context, 500, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val exact = canExact(context)
        for (d in 0 until DAYS) {
            val date = today.plusDays(d.toLong())
            val times = PrayerCalculator.compute(
                date.year, date.monthValue, date.dayOfMonth, settings.latitude, settings.longitude, settings.params,
            )
            for (prayer in settings.alarms) {
                val at = SyriaTime.epoch(date, times[prayer])
                if (at <= now) continue
                val pi = pending(context, d * Prayer.entries.size + prayer.ordinal, prayer, at)
                try {
                    if (exact) am.setAlarmClock(AlarmManager.AlarmClockInfo(at, show), pi)
                    else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
                } catch (e: SecurityException) {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
                }
            }
        }
    }
}
