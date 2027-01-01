package com.agon.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.agon.app.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private fun BroadcastReceiver.rescheduleAsync(context: Context) {
    val result = goAsync()
    val app = context.applicationContext
    CoroutineScope(Dispatchers.Default).launch {
        try {
            AlarmScheduler.reschedule(app, SettingsRepository(app).settings.first())
        } finally {
            result.finish()
        }
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prayer = intent.getStringExtra(AlarmScheduler.EXTRA_PRAYER)
        val at = intent.getLongExtra(AlarmScheduler.EXTRA_AT, 0)
        // Ignore badly delayed deliveries (e.g. the phone was off at prayer time).
        if (prayer != null && System.currentTimeMillis() - at < 15 * 60_000) {
            try {
                ContextCompat.startForegroundService(context, AdhanService.ringIntent(context, prayer))
            } catch (e: Exception) {
                // Background start refused (exact alarms not allowed): fall back to a notification.
                Notifications.showFallback(context, prayer)
            }
        }
        rescheduleAsync(context)
    }
}

/** Restores alarms after reboot, app update, clock changes or a permission change. */
class SystemEventReceiver : BroadcastReceiver() {
    private val handled = setOf(
        Intent.ACTION_BOOT_COMPLETED,
        Intent.ACTION_MY_PACKAGE_REPLACED,
        Intent.ACTION_TIME_CHANGED,
        Intent.ACTION_TIMEZONE_CHANGED,
        "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED",
    )

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action in handled) rescheduleAsync(context)
    }
}
