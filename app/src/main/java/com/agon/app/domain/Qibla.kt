package com.agon.app.domain

import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

object Qibla {
    const val KAABA_LAT = 21.4225241
    const val KAABA_LON = 39.8261818

    /** Great-circle initial bearing to the Kaaba, degrees clockwise from true north. */
    fun bearing(latitude: Double, longitude: Double): Double {
        val phi = latitude.rad()
        val dLon = (KAABA_LON - longitude).rad()
        val y = sin(dLon)
        val x = cos(phi) * tan(KAABA_LAT.rad()) - sin(phi) * cos(dLon)
        return fix(atan2(y, x).deg(), 360.0)
    }

    fun distanceKm(latitude: Double, longitude: Double): Double = haversineKm(latitude, longitude, KAABA_LAT, KAABA_LON)

    fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = (lat2 - lat1).rad()
        val dLon = (lon2 - lon1).rad()
        val a = sin(dLat / 2) * sin(dLat / 2) + cos(lat1.rad()) * cos(lat2.rad()) * sin(dLon / 2) * sin(dLon / 2)
        return 2 * 6371.0 * asin(sqrt(a))
    }

    /** Signed smallest rotation from [from] to [to], in (-180, 180]. */
    fun delta(from: Double, to: Double): Double {
        val d = fix(to - from, 360.0)
        return if (d > 180) d - 360 else d
    }
}
