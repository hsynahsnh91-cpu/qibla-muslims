package com.agon.app.alarm

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.agon.app.MainActivity
import com.agon.app.R
import com.agon.app.util.LocaleHelper
import com.agon.app.util.prayerNameRes
import com.agon.app.domain.Prayer

object Notifications {
    private const val CHANNEL = "adhan"
    private const val FALLBACK_CHANNEL = "adhan_fallback"
    const val RING_ID = 41
    private const val DONE_ID = 42

    fun allowed(context: Context): Boolean =
        (Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
            NotificationManagerCompat.from(context).areNotificationsEnabled()

    private fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val c = LocaleHelper.wrap(context)
        val nm = context.getSystemService(NotificationManager::class.java)
        // The ringing channel is silent: the service plays the user's chosen tone itself.
        nm.createNotificationChannel(NotificationChannel(CHANNEL, c.getString(R.string.channel_adhan), NotificationManager.IMPORTANCE_HIGH).apply {
            setSound(null, null)
            enableVibration(true)
        })
        nm.createNotificationChannel(NotificationChannel(FALLBACK_CHANNEL, c.getString(R.string.channel_fallback), NotificationManager.IMPORTANCE_HIGH))
    }

    private fun open(context: Context) = PendingIntent.getActivity(
        context, 1, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
    )

    private fun title(context: Context, prayer: String?): String {
        val c = LocaleHelper.wrap(context)
        val p = Prayer.entries.firstOrNull { it.name == prayer } ?: return c.getString(R.string.tone_test_title)
        return c.getString(R.string.time_for, c.getString(prayerNameRes(p)))
    }

    fun ringing(context: Context, prayer: String?): Notification {
        ensureChannels(context)
        val c = LocaleHelper.wrap(context)
        val stop = PendingIntent.getService(context, 2, AdhanService.stopIntent(context), PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title(context, prayer))
            .setContentText(c.getString(R.string.tap_to_open))
            .setContentIntent(open(context))
            .setDeleteIntent(stop)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(0, c.getString(R.string.stop), stop)
            .build()
    }

    private fun post(context: Context, builder: NotificationCompat.Builder) {
        if (!allowed(context)) return
        try {
            NotificationManagerCompat.from(context).notify(DONE_ID, builder.build())
        } catch (_: SecurityException) {
        }
    }

    /** Quiet reminder that stays after the tone has finished. */
    fun showReminder(context: Context, prayer: String) {
        ensureChannels(context)
        post(context, NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title(context, prayer))
            .setContentIntent(open(context))
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setAutoCancel(true))
    }

    fun showFallback(context: Context, prayer: String) {
        ensureChannels(context)
        post(context, NotificationCompat.Builder(context, FALLBACK_CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title(context, prayer))
            .setContentIntent(open(context))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
            .setAutoCancel(true))
    }
}
