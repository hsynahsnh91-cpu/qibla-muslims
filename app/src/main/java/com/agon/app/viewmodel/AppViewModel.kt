package com.agon.app.viewmodel

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.agon.app.R
import com.agon.app.alarm.AlarmScheduler
import com.agon.app.data.AccentColor
import com.agon.app.data.Cities
import com.agon.app.data.HomeSection
import com.agon.app.data.LocationProvider
import com.agon.app.data.MotionLevel
import com.agon.app.data.Settings
import com.agon.app.data.SettingsRepository
import com.agon.app.data.ThemeMode
import com.agon.app.data.ToneType
import com.agon.app.domain.CalculationMethod
import com.agon.app.domain.Prayer
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = SettingsRepository(app)

    /** null while preferences are loading. */
    val settings: StateFlow<Settings?> = repo.settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val locating = MutableStateFlow(false)

    /** One-off message (string resource) shown in a snackbar. */
    val message = MutableStateFlow<Int?>(null)

    init {
        viewModelScope.launch {
            repo.settings
                .map { s -> listOf(s.latitude, s.longitude, s.method, s.hanafiAsr, s.adjustments, s.alarms) to s }
                .distinctUntilChanged { a, b -> a.first == b.first }
                .collect { (_, s) -> withContext(Dispatchers.Default) { AlarmScheduler.reschedule(getApplication(), s) } }
        }
    }

    fun show(@StringRes id: Int) { message.value = id }
    fun messageShown() { message.value = null }

    fun refreshAlarms() = viewModelScope.launch(Dispatchers.Default) {
        AlarmScheduler.reschedule(getApplication(), repo.settings.first())
    }

    private fun update(block: suspend SettingsRepository.() -> Unit) {
        viewModelScope.launch { repo.block() }
    }

    fun setTheme(v: ThemeMode) = update { setTheme(v) }
    fun setAccent(v: AccentColor) = update { setAccent(v) }
    fun setFontScale(v: Float) = update { setFontScale(v) }
    fun setMotion(v: MotionLevel) = update { setMotion(v) }
    fun setEasternDigits(v: Boolean) = update { setEasternDigits(v) }
    fun set24h(v: Boolean) = update { set24h(v) }
    fun setCity(id: String) = update { setCity(id) }
    fun setMethod(v: CalculationMethod) = update { setMethod(v) }
    fun setHanafi(v: Boolean) = update { setHanafi(v) }
    fun setAdjustment(p: Prayer, v: Int) = update { setAdjustment(p, v) }
    fun setHijriOffset(v: Int) = update { setHijriOffset(v) }
    fun setAlarm(p: Prayer, on: Boolean) = update { setAlarm(p, on) }
    fun setTone(type: ToneType, uri: String = "", name: String = "") = update { setTone(type, uri, name) }
    fun setHomeOrder(order: List<HomeSection>) = update { setHomeOrder(order) }
    fun setDhikrCount(day: String, id: String, count: Int) = update { setDhikrCount(day, id, count) }
    fun resetDhikr(ids: List<String>) = update { resetDhikr(ids) }

    /** Copies the chosen audio into app storage so it stays playable offline and after reboot. */
    fun importTone(uri: Uri) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val name = app.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                        ?.use { if (it.moveToFirst()) it.getString(0) else null } ?: "audio"
                    val temp = File(app.filesDir, "tone.tmp")
                    app.contentResolver.openInputStream(uri)!!.use { input -> temp.outputStream().use { input.copyTo(it) } }
                    val player = android.media.MediaPlayer()
                    try {
                        player.setDataSource(temp.absolutePath)
                        player.prepare()
                    } finally {
                        player.release()
                    }
                    val target = File(app.filesDir, "custom_tone")
                    check(temp.renameTo(target))
                    Uri.fromFile(target).toString() to name
                }.also { File(app.filesDir, "tone.tmp").delete() }
            }
            result.onSuccess { (path, name) -> repo.setTone(ToneType.FILE, path, name) }
                .onFailure { show(R.string.tone_failed) }
        }
    }

    fun locate() {
        if (locating.value) return
        val app = getApplication<Application>()
        if (!LocationProvider.isEnabled(app)) {
            show(R.string.location_off)
            return
        }
        locating.value = true
        viewModelScope.launch {
            val location = LocationProvider.current(app)
            locating.value = false
            when {
                location == null -> show(R.string.location_failed)
                !Cities.isInSyria(location.latitude, location.longitude) -> show(R.string.location_outside)
                else -> {
                    repo.setGps(location.latitude, location.longitude)
                    show(R.string.location_updated)
                }
            }
        }
    }
}
