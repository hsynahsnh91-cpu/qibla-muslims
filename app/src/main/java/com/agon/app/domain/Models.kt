package com.agon.app.domain

enum class Prayer { FAJR, SUNRISE, DHUHR, ASR, MAGHRIB, ISHA }

/** Fajr/Isha conventions. The Syrian Ministry of Awqaf announced adoption of MWL (March 2025). */
enum class CalculationMethod(
    val fajrAngle: Double,
    val ishaAngle: Double,
    val ishaMinutesAfterMaghrib: Int? = null,
    val maghribOffsetMinutes: Int = 0,
) {
    MWL(18.0, 17.0),
    EGYPT(19.5, 17.5),
    MAKKAH(18.5, 0.0, ishaMinutesAfterMaghrib = 90),
    KARACHI(18.0, 18.0),
    JORDAN(18.0, 18.0, maghribOffsetMinutes = 5),
}

/** Minutes after local midnight (Syria civil time, UTC+3) for every entry. */
data class DayTimes(val minutes: Map<Prayer, Int>) {
    operator fun get(p: Prayer): Int = minutes.getValue(p)
}

data class CalcParams(
    val method: CalculationMethod = CalculationMethod.MWL,
    val hanafiAsr: Boolean = false,
    val adjustments: Map<Prayer, Int> = emptyMap(),
)
