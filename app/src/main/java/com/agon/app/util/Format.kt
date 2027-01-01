package com.agon.app.util

import android.icu.text.SimpleDateFormat
import android.icu.util.IslamicCalendar
import android.icu.util.TimeZone
import android.icu.util.ULocale
import com.agon.app.R
import com.agon.app.domain.Prayer
import com.agon.app.domain.SYRIA_UTC_OFFSET_HOURS
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.Date
import java.util.Locale

object SyriaTime {
    private val offset: ZoneOffset = ZoneOffset.ofHours(SYRIA_UTC_OFFSET_HOURS)
    fun now(millis: Long = System.currentTimeMillis()): LocalDateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), offset)
    fun today(): LocalDate = now().toLocalDate()
    fun epoch(date: LocalDate, minutes: Int): Long =
        date.atStartOfDay().plusMinutes(minutes.toLong()).toInstant(offset).toEpochMilli()
}

fun prayerNameRes(p: Prayer): Int = when (p) {
    Prayer.FAJR -> R.string.fajr
    Prayer.SUNRISE -> R.string.sunrise
    Prayer.DHUHR -> R.string.dhuhr
    Prayer.ASR -> R.string.asr
    Prayer.MAGHRIB -> R.string.maghrib
    Prayer.ISHA -> R.string.isha
}

data class HijriDate(val day: Int, val month: Int, val year: Int)

/** Umm al-Qura based Hijri date with a user correction for local moon sighting. */
fun hijriOf(date: LocalDate, offsetDays: Int): HijriDate {
    val cal = IslamicCalendar(TimeZone.getTimeZone("UTC"), ULocale.ENGLISH)
    cal.calculationType = IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
    cal.timeInMillis = date.plusDays(offsetDays.toLong()).atTime(12, 0).toInstant(ZoneOffset.UTC).toEpochMilli()
    return HijriDate(
        cal.get(IslamicCalendar.DAY_OF_MONTH),
        cal.get(IslamicCalendar.MONTH),
        cal.get(IslamicCalendar.YEAR),
    )
}

class Fmt(val arabic: Boolean, private val eastern: Boolean, private val h24: Boolean) {
    fun digits(s: String): String =
        if (arabic && eastern) buildString { s.forEach { append(if (it in '0'..'9') '٠' + (it - '0') else it) } } else s

    fun number(n: Int) = digits(n.toString())

    private fun two(n: Int) = n.toString().padStart(2, '0')

    /** Clock digits without the am/pm marker. */
    fun clock(minutes: Int): String {
        val m = ((minutes % 1440) + 1440) % 1440
        val h = m / 60
        val hour = if (h24) two(h) else ((h + 11) % 12 + 1).toString()
        return digits("$hour:${two(m % 60)}")
    }

    fun marker(minutes: Int): String {
        if (h24) return ""
        val am = ((minutes % 1440) + 1440) % 1440 < 720
        return if (arabic) (if (am) "ص" else "م") else (if (am) "AM" else "PM")
    }

    fun time(minutes: Int) = listOf(clock(minutes), marker(minutes)).filter { it.isNotEmpty() }.joinToString(" ")

    fun countdown(millis: Long): String {
        val s = (millis.coerceAtLeast(0) + 999) / 1000
        return digits("${two((s / 3600).toInt())}:${two((s / 60 % 60).toInt())}:${two((s % 60).toInt())}")
    }

    private val locale: Locale = if (arabic) Locale("ar", "SY") else Locale.ENGLISH

    /** ICU formatting gives correct Arabic (Levantine) month names on every supported Android version. */
    fun date(d: LocalDate, pattern: String = "EEEE d MMMM yyyy"): String {
        val format = SimpleDateFormat(pattern, locale)
        format.timeZone = TimeZone.getTimeZone("UTC")
        val text = format.format(Date(d.atTime(12, 0).toInstant(ZoneOffset.UTC).toEpochMilli()))
        return digits(western(text))
    }

    private fun western(s: String) = buildString { s.forEach { append(if (it in '\u0660'..'\u0669') '0' + (it - '\u0660') else it) } }
}
