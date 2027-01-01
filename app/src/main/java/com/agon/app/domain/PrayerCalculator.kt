package com.agon.app.domain

import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

internal fun Double.rad() = Math.toRadians(this)
internal fun Double.deg() = Math.toDegrees(this)
internal fun fix(a: Double, mod: Double) = a - mod * floor(a / mod)

/** Syria has used UTC+3 all year since October 2022. A fixed offset avoids stale tz data on old phones. */
const val SYRIA_UTC_OFFSET_HOURS = 3

data class SunPosition(val declination: Double, val equationOfTimeHours: Double)

/** Pure astronomical calculations (no Android dependencies), covered by unit tests. */
object PrayerCalculator {

    fun julianDay(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) { y -= 1; m += 12 }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    fun sunPosition(jd: Double): SunPosition {
        val d = jd - 2451545.0
        val g = fix(357.529 + 0.98560028 * d, 360.0)
        val q = fix(280.459 + 0.98564736 * d, 360.0)
        val l = fix(q + 1.915 * sin(g.rad()) + 0.020 * sin((2 * g).rad()), 360.0)
        val e = 23.439 - 0.00000036 * d
        val ra = atan2(cos(e.rad()) * sin(l.rad()), cos(l.rad())).deg() / 15.0
        var eqt = q / 15.0 - fix(ra, 24.0)
        if (eqt > 12) eqt -= 24
        if (eqt < -12) eqt += 24
        val decl = asin(sin(e.rad()) * sin(l.rad())).deg()
        return SunPosition(decl, eqt)
    }

    fun compute(
        year: Int, month: Int, day: Int,
        latitude: Double, longitude: Double,
        params: CalcParams = CalcParams(),
        utcOffset: Int = SYRIA_UTC_OFFSET_HOURS,
    ): DayTimes {
        val jd = julianDay(year, month, day) - longitude / (15.0 * 24.0)

        fun midDay(t: Double) = fix(12 - sunPosition(jd + t).equationOfTimeHours, 24.0)

        fun angleTime(angle: Double, t: Double, before: Boolean): Double {
            val decl = sunPosition(jd + t).declination
            val noon = midDay(t)
            val cosH = (-sin(angle.rad()) - sin(decl.rad()) * sin(latitude.rad())) /
                (cos(decl.rad()) * cos(latitude.rad()))
            val h = acos(cosH.coerceIn(-1.0, 1.0)).deg() / 15.0
            return noon + if (before) -h else h
        }

        fun asrTime(factor: Int, t: Double): Double {
            val decl = sunPosition(jd + t).declination
            val angle = -atan(1.0 / (factor + tan(abs(latitude - decl).rad()))).deg()
            return angleTime(angle, t, before = false)
        }

        // Initial guesses (hours), refined twice.
        var f = 5.0; var sr = 6.0; var dh = 12.0; var a = 13.0; var ss = 18.0; var i = 18.0
        val method = params.method
        repeat(2) {
            f = angleTime(method.fajrAngle, f / 24, before = true)
            sr = angleTime(0.833, sr / 24, before = true)
            dh = midDay(dh / 24)
            a = asrTime(if (params.hanafiAsr) 2 else 1, a / 24)
            ss = angleTime(0.833, ss / 24, before = false)
            if (method.ishaMinutesAfterMaghrib == null) i = angleTime(method.ishaAngle, i / 24, before = false)
        }

        val shift = utcOffset - longitude / 15.0
        fun minutes(hours: Double) = (fix(hours + shift, 24.0) * 60).roundToInt()

        val maghrib = minutes(ss) + method.maghribOffsetMinutes
        val isha = method.ishaMinutesAfterMaghrib?.let { maghrib + it } ?: minutes(i)
        val raw = mapOf(
            Prayer.FAJR to minutes(f),
            Prayer.SUNRISE to minutes(sr),
            Prayer.DHUHR to minutes(dh),
            Prayer.ASR to minutes(a),
            Prayer.MAGHRIB to maghrib,
            Prayer.ISHA to isha,
        )
        return DayTimes(raw.mapValues { (p, v) -> v + (params.adjustments[p] ?: 0) })
    }

    /** Sun altitude and azimuth (degrees from true north) at a UTC instant. */
    fun sunHorizontal(epochMillis: Long, latitude: Double, longitude: Double): Pair<Double, Double> {
        val jd = epochMillis / 86_400_000.0 + 2440587.5
        val sun = sunPosition(jd)
        val utcHours = fix((epochMillis % 86_400_000L) / 3_600_000.0, 24.0)
        val hourAngle = ((utcHours + longitude / 15.0 + sun.equationOfTimeHours - 12) * 15.0).rad()
        val lat = latitude.rad()
        val dec = sun.declination.rad()
        val altitude = asin(sin(lat) * sin(dec) + cos(lat) * cos(dec) * cos(hourAngle)).deg()
        val azimuth = fix(atan2(sin(hourAngle), cos(hourAngle) * sin(lat) - tan(dec) * cos(lat)).deg() + 180, 360.0)
        return altitude to azimuth
    }
}
