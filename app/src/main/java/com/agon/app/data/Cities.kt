package com.agon.app.data

import com.agon.app.domain.Qibla

data class City(val id: String, val ar: String, val en: String, val govAr: String, val govEn: String, val lat: Double, val lon: Double) {
    fun name(arabic: Boolean) = if (arabic) ar else en
    fun governorate(arabic: Boolean) = if (arabic) govAr else govEn
}

object Cities {
    private fun gov(ar: String, en: String, vararg list: City) = list.map { it.copy(govAr = ar, govEn = en) }
    private fun c(id: String, ar: String, en: String, lat: Double, lon: Double) = City(id, ar, en, "", "", lat, lon)

    val all: List<City> = listOf(
        gov("دمشق", "Damascus", c("damascus", "دمشق", "Damascus", 33.5138, 36.2765)),
        gov("ريف دمشق", "Rural Damascus",
            c("douma", "دوما", "Douma", 33.5725, 36.4019),
            c("darayya", "داريا", "Darayya", 33.4589, 36.2372),
            c("zabadani", "الزبداني", "Al-Zabadani", 33.7250, 36.0972),
            c("qatana", "قطنا", "Qatana", 33.4386, 36.0789),
            c("nabk", "النبك", "An-Nabk", 34.0167, 36.7333)),
        gov("حلب", "Aleppo",
            c("aleppo", "حلب", "Aleppo", 36.2021, 37.1343),
            c("azaz", "إعزاز", "Azaz", 36.5867, 37.0463),
            c("albab", "الباب", "Al-Bab", 36.3706, 37.5158),
            c("manbij", "منبج", "Manbij", 36.5281, 37.9549),
            c("afrin", "عفرين", "Afrin", 36.5119, 36.8695),
            c("kobani", "عين العرب", "Kobani", 36.8910, 38.3535)),
        gov("حمص", "Homs",
            c("homs", "حمص", "Homs", 34.7324, 36.7137),
            c("tadmur", "تدمر", "Palmyra", 34.5624, 38.2844),
            c("qusayr", "القصير", "Al-Qusayr", 34.5110, 36.5796),
            c("rastan", "الرستن", "Al-Rastan", 34.9265, 36.7323)),
        gov("حماة", "Hama",
            c("hama", "حماة", "Hama", 35.1318, 36.7578),
            c("salamiyah", "سلمية", "Salamiyah", 35.0111, 37.0532),
            c("masyaf", "مصياف", "Masyaf", 35.0655, 36.3408)),
        gov("اللاذقية", "Latakia",
            c("latakia", "اللاذقية", "Latakia", 35.5317, 35.7901),
            c("jableh", "جبلة", "Jableh", 35.3621, 35.9274)),
        gov("طرطوس", "Tartus",
            c("tartus", "طرطوس", "Tartus", 34.8890, 35.8866),
            c("baniyas", "بانياس", "Baniyas", 35.1822, 35.9403),
            c("safita", "صافيتا", "Safita", 34.8204, 36.1174)),
        gov("إدلب", "Idlib",
            c("idlib", "إدلب", "Idlib", 35.9306, 36.6339),
            c("maarrat", "معرة النعمان", "Maarat al-Numan", 35.6439, 36.6686),
            c("jisr", "جسر الشغور", "Jisr al-Shughur", 35.8126, 36.3197)),
        gov("دير الزور", "Deir ez-Zor",
            c("deirezzor", "دير الزور", "Deir ez-Zor", 35.3359, 40.1408),
            c("mayadin", "الميادين", "Al-Mayadin", 35.0191, 40.4539),
            c("bukamal", "البوكمال", "Al-Bukamal", 34.4536, 40.9367)),
        gov("الرقة", "Raqqa",
            c("raqqa", "الرقة", "Raqqa", 35.9594, 38.9981),
            c("tabqa", "الطبقة", "Al-Thawrah (Tabqa)", 35.8369, 38.5481),
            c("tellabyad", "تل أبيض", "Tell Abyad", 36.6975, 38.9569)),
        gov("الحسكة", "Al-Hasakah",
            c("hasakah", "الحسكة", "Al-Hasakah", 36.5024, 40.7477),
            c("qamishli", "القامشلي", "Qamishli", 37.0522, 41.2318),
            c("rasalain", "رأس العين", "Ras al-Ayn", 36.8499, 40.0706),
            c("malikiyah", "المالكية", "Al-Malikiyah", 37.1770, 42.1400)),
        gov("درعا", "Daraa",
            c("daraa", "درعا", "Daraa", 32.6189, 36.1021),
            c("busra", "بصرى الشام", "Bosra", 32.5186, 36.4816),
            c("nawa", "نوى", "Nawa", 32.8890, 36.0426)),
        gov("السويداء", "As-Suwayda",
            c("suwayda", "السويداء", "As-Suwayda", 32.7090, 36.5695),
            c("shahba", "شهبا", "Shahba", 32.8540, 36.6290)),
        gov("القنيطرة", "Quneitra", c("quneitra", "القنيطرة", "Quneitra", 33.1260, 35.8240)),
    ).flatten()

    fun byId(id: String): City = all.firstOrNull { it.id == id } ?: all.first()

    fun nearest(lat: Double, lon: Double): City = all.minBy { Qibla.haversineKm(lat, lon, it.lat, it.lon) }

    fun isInSyria(lat: Double, lon: Double) = lat in 32.30..37.35 && lon in 35.60..42.40
}
