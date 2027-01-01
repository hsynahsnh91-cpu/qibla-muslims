package com.agon.app.data

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.agon.app.domain.CalcParams
import com.agon.app.domain.CalculationMethod
import com.agon.app.domain.Prayer
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

enum class ThemeMode { SYSTEM, LIGHT, DARK, AMOLED }
enum class AccentColor { BRASS, EMERALD, TURQUOISE, LAPIS, ROSE, AMETHYST }
enum class MotionLevel { FULL, CALM, NONE }
enum class ToneType { APP, SYSTEM, FILE, SILENT }
enum class HomeSection { TIMES, ADHKAR, QIBLA }

data class Settings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val accent: AccentColor = AccentColor.BRASS,
    val fontScale: Float = 1f,
    val motion: MotionLevel = MotionLevel.FULL,
    val easternDigits: Boolean = true,
    val use24h: Boolean = false,
    val cityId: String = "damascus",
    val useGps: Boolean = false,
    val gpsLat: Double = 33.5138,
    val gpsLon: Double = 36.2765,
    val method: CalculationMethod = CalculationMethod.MWL,
    val hanafiAsr: Boolean = false,
    val adjustments: Map<Prayer, Int> = emptyMap(),
    val hijriOffset: Int = 0,
    val alarms: Set<Prayer> = emptySet(),
    val toneType: ToneType = ToneType.APP,
    val toneUri: String = "",
    val toneName: String = "",
    val homeOrder: List<HomeSection> = HomeSection.entries,
    val dhikrDay: String = "",
    val dhikrCounts: Map<String, Int> = emptyMap(),
) {
    val latitude: Double get() = if (useGps) gpsLat else Cities.byId(cityId).lat
    val longitude: Double get() = if (useGps) gpsLon else Cities.byId(cityId).lon
    val city: City get() = if (useGps) Cities.nearest(gpsLat, gpsLon) else Cities.byId(cityId)
    val params: CalcParams get() = CalcParams(method, hanafiAsr, adjustments)
}

private val Context.dataStore by preferencesDataStore(name = "qibla_settings")

class SettingsRepository(private val context: Context) {
    private object K {
        val theme = stringPreferencesKey("theme")
        val accent = stringPreferencesKey("accent")
        val fontScale = floatPreferencesKey("font_scale")
        val motion = stringPreferencesKey("motion")
        val eastern = booleanPreferencesKey("eastern_digits")
        val h24 = booleanPreferencesKey("h24")
        val city = stringPreferencesKey("city")
        val useGps = booleanPreferencesKey("use_gps")
        val lat = doublePreferencesKey("lat")
        val lon = doublePreferencesKey("lon")
        val method = stringPreferencesKey("method")
        val hanafi = booleanPreferencesKey("hanafi")
        val hijri = intPreferencesKey("hijri_offset")
        val alarms = stringPreferencesKey("alarms")
        val toneType = stringPreferencesKey("tone_type")
        val toneUri = stringPreferencesKey("tone_uri")
        val toneName = stringPreferencesKey("tone_name")
        val order = stringPreferencesKey("home_order")
        val dhikrDay = stringPreferencesKey("dhikr_day")
        val dhikr = stringPreferencesKey("dhikr_counts")
        fun adj(p: Prayer) = intPreferencesKey("adj_${p.name}")
    }

    val settings: Flow<Settings> = context.dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map(::read)

    private inline fun <reified T : Enum<T>> String?.toEnum(default: T): T =
        enumValues<T>().firstOrNull { it.name == this } ?: default

    private fun read(p: Preferences): Settings {
        val d = Settings()
        val order = p[K.order]?.split(",")?.mapNotNull { n -> HomeSection.entries.firstOrNull { it.name == n } }.orEmpty()
        return Settings(
            theme = p[K.theme].toEnum(d.theme),
            accent = p[K.accent].toEnum(d.accent),
            fontScale = p[K.fontScale] ?: d.fontScale,
            motion = p[K.motion].toEnum(d.motion),
            easternDigits = p[K.eastern] ?: d.easternDigits,
            use24h = p[K.h24] ?: d.use24h,
            cityId = p[K.city] ?: d.cityId,
            useGps = p[K.useGps] ?: d.useGps,
            gpsLat = p[K.lat] ?: d.gpsLat,
            gpsLon = p[K.lon] ?: d.gpsLon,
            method = p[K.method].toEnum(d.method),
            hanafiAsr = p[K.hanafi] ?: d.hanafiAsr,
            adjustments = Prayer.entries.associateWith { p[K.adj(it)] ?: 0 },
            hijriOffset = p[K.hijri] ?: 0,
            alarms = p[K.alarms]?.split(",")?.mapNotNull { n -> Prayer.entries.firstOrNull { it.name == n } }?.toSet().orEmpty(),
            toneType = p[K.toneType].toEnum(d.toneType),
            toneUri = p[K.toneUri] ?: "",
            toneName = p[K.toneName] ?: "",
            homeOrder = (order + HomeSection.entries).distinct(),
            dhikrDay = p[K.dhikrDay] ?: "",
            dhikrCounts = p[K.dhikr]?.split(";")?.mapNotNull {
                val parts = it.split("=")
                if (parts.size == 2) parts[0] to (parts[1].toIntOrNull() ?: 0) else null
            }?.toMap().orEmpty(),
        )
    }

    private suspend fun edit(block: (MutablePreferences) -> Unit) {
        context.dataStore.edit(block)
    }

    suspend fun setTheme(v: ThemeMode) = edit { it[K.theme] = v.name }
    suspend fun setAccent(v: AccentColor) = edit { it[K.accent] = v.name }
    suspend fun setFontScale(v: Float) = edit { it[K.fontScale] = v }
    suspend fun setMotion(v: MotionLevel) = edit { it[K.motion] = v.name }
    suspend fun setEasternDigits(v: Boolean) = edit { it[K.eastern] = v }
    suspend fun set24h(v: Boolean) = edit { it[K.h24] = v }
    suspend fun setCity(id: String) = edit { it[K.city] = id; it[K.useGps] = false }
    suspend fun setGps(lat: Double, lon: Double) = edit { it[K.useGps] = true; it[K.lat] = lat; it[K.lon] = lon }
    suspend fun setMethod(v: CalculationMethod) = edit { it[K.method] = v.name }
    suspend fun setHanafi(v: Boolean) = edit { it[K.hanafi] = v }
    suspend fun setAdjustment(p: Prayer, v: Int) = edit { it[K.adj(p)] = v.coerceIn(-30, 30) }
    suspend fun setHijriOffset(v: Int) = edit { it[K.hijri] = v.coerceIn(-2, 2) }
    suspend fun setAlarm(p: Prayer, on: Boolean) = edit {
        val set = it[K.alarms]?.split(",")?.filter(String::isNotBlank)?.toMutableSet() ?: mutableSetOf()
        if (on) set.add(p.name) else set.remove(p.name)
        it[K.alarms] = set.joinToString(",")
    }
    suspend fun setTone(type: ToneType, uri: String, name: String) = edit {
        it[K.toneType] = type.name; it[K.toneUri] = uri; it[K.toneName] = name
    }
    suspend fun setHomeOrder(order: List<HomeSection>) = edit { it[K.order] = order.joinToString(",") { s -> s.name } }

    suspend fun setDhikrCount(day: String, id: String, count: Int) = edit { p ->
        val current = if (p[K.dhikrDay] == day) p[K.dhikr].orEmpty() else ""
        val map = current.split(";").filter { it.contains("=") }.associate { it.substringBefore("=") to it.substringAfter("=") }.toMutableMap()
        map[id] = count.toString()
        p[K.dhikrDay] = day
        p[K.dhikr] = map.entries.joinToString(";") { "${it.key}=${it.value}" }
    }

    suspend fun resetDhikr(ids: List<String>) = edit { p ->
        p[K.dhikr] = p[K.dhikr].orEmpty().split(";").filter { it.substringBefore("=") !in ids }.joinToString(";")
    }
}
