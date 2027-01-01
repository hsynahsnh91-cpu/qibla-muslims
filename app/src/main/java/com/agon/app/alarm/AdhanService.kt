package com.agon.app.alarm

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import androidx.core.app.ServiceCompat
import com.agon.app.R
import com.agon.app.data.Settings
import com.agon.app.data.SettingsRepository
import com.agon.app.data.ToneType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Plays the chosen tone on the alarm stream when a prayer time arrives (or for a test). */
class AdhanService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val handler = Handler(Looper.getMainLooper())
    private var loadJob: Job? = null
    private var player: MediaPlayer? = null
    private var prayer: String? = null
    private var focus: AudioFocusRequest? = null
    private val focusListener = AudioManager.OnAudioFocusChangeListener { if (it < 0) finish() }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null || intent.action == ACTION_STOP) {
            finish()
            return START_NOT_STICKY
        }
        prayer = intent.getStringExtra(AlarmScheduler.EXTRA_PRAYER)
        val type = if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0
        try {
            ServiceCompat.startForeground(this, Notifications.RING_ID, Notifications.ringing(this, prayer), type)
        } catch (e: Exception) {
            prayer?.let { Notifications.showFallback(this, it) }
            stopSelf()
            return START_NOT_STICKY
        }
        release()
        ringing.value = true
        loadJob?.cancel()
        loadJob = scope.launch { play(SettingsRepository(applicationContext).settings.first()) }
        return START_NOT_STICKY
    }

    private fun toneUri(s: Settings): Uri? = when (s.toneType) {
        ToneType.SILENT -> null
        ToneType.APP -> appTone()
        ToneType.SYSTEM, ToneType.FILE -> Uri.parse(s.toneUri)
    }

    private fun appTone(): Uri = Uri.parse("android.resource://$packageName/${R.raw.chime}")

    private fun play(settings: Settings) {
        val uri = toneUri(settings)
        if (uri == null) {
            handler.postDelayed({ finish() }, 1_000)
            return
        }
        requestFocus()
        val started = start(uri) || start(appTone()) || start(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM))
        if (!started) finish()
    }

    private fun attributes() = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()

    private fun start(uri: Uri?): Boolean {
        if (uri == null) return false
        val mp = MediaPlayer()
        return try {
            mp.setAudioAttributes(attributes())
            mp.setWakeMode(applicationContext, PowerManager.PARTIAL_WAKE_LOCK)
            mp.setDataSource(applicationContext, uri)
            mp.prepare()
            // Short tones repeat for half a minute; long recordings play once (max 5 minutes).
            if (mp.duration in 0..19_999) {
                mp.isLooping = true
                handler.postDelayed({ finish() }, 30_000)
            } else {
                mp.setOnCompletionListener { finish() }
                handler.postDelayed({ finish() }, 300_000)
            }
            mp.start()
            player = mp
            true
        } catch (e: Exception) {
            mp.release()
            false
        }
    }

    private fun requestFocus() {
        val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (Build.VERSION.SDK_INT >= 26) {
            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(attributes())
                .setOnAudioFocusChangeListener(focusListener)
                .build()
            focus = request
            am.requestAudioFocus(request)
        } else {
            @Suppress("DEPRECATION")
            am.requestAudioFocus(focusListener, AudioManager.STREAM_ALARM, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
        }
    }

    private fun release() {
        handler.removeCallbacksAndMessages(null)
        player?.release()
        player = null
        val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (Build.VERSION.SDK_INT >= 26) focus?.let { am.abandonAudioFocusRequest(it) }
        else @Suppress("DEPRECATION") am.abandonAudioFocus(focusListener)
    }

    private fun finish() {
        loadJob?.cancel()
        release()
        ringing.value = false
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        prayer?.let { Notifications.showReminder(this, it) }
        prayer = null
        stopSelf()
    }

    override fun onDestroy() {
        release()
        ringing.value = false
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val ACTION_STOP = "com.agon.app.STOP_ADHAN"
        private val ringing = MutableStateFlow(false)
        val isRinging: StateFlow<Boolean> = ringing

        fun ringIntent(context: Context, prayer: String?): Intent =
            Intent(context, AdhanService::class.java).putExtra(AlarmScheduler.EXTRA_PRAYER, prayer)

        fun stopIntent(context: Context): Intent = Intent(context, AdhanService::class.java).setAction(ACTION_STOP)
    }
}
