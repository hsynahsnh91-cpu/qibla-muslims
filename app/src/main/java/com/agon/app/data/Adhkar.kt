package com.agon.app.data

enum class DhikrCategory { MORNING, EVENING, AFTER_PRAYER, SLEEP, WAKING }

data class Dhikr(val id: String, val text: String, val meaning: String, val repeat: Int, val sourceAr: String, val sourceEn: String)

object Adhkar {
    private val kursi = "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَنْ ذَا الَّذِي يَشْفَعُ عِنْدَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ"
    private val ikhlas = "قُلْ هُوَ اللَّهُ أَحَدٌ ۝ اللَّهُ الصَّمَدُ ۝ لَمْ يَلِدْ وَلَمْ يُولَدْ ۝ وَلَمْ يَكُنْ لَهُ كُفُوًا أَحَدٌ"
    private val falaq = "قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ ۝ مِنْ شَرِّ مَا خَلَقَ ۝ وَمِنْ شَرِّ غَاسِقٍ إِذَا وَقَبَ ۝ وَمِنْ شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ ۝ وَمِنْ شَرِّ حَاسِدٍ إِذَا حَسَدَ"
    private val nas = "قُلْ أَعُوذُ بِرَبِّ النَّاسِ ۝ مَلِكِ النَّاسِ ۝ إِلَٰهِ النَّاسِ ۝ مِنْ شَرِّ الْوَسْوَاسِ الْخَنَّاسِ ۝ الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ ۝ مِنَ الْجِنَّةِ وَالنَّاسِ"

    private fun ayatKursi(p: String) = Dhikr("${p}_kursi", kursi, "Ayat al-Kursi (Qur'an 2:255).", 1, "البقرة ٢٥٥", "Al-Baqarah 255")
    private fun quls(p: String, times: Int) = listOf(
        Dhikr("${p}_ikhlas", ikhlas, "Surah Al-Ikhlas (112).", times, "سورة الإخلاص", "Surah 112"),
        Dhikr("${p}_falaq", falaq, "Surah Al-Falaq (113).", times, "سورة الفلق", "Surah 113"),
        Dhikr("${p}_nas", nas, "Surah An-Nas (114).", times, "سورة الناس", "Surah 114"),
    )

    private fun sayyid(p: String) = Dhikr("${p}_sayyid",
        "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَٰهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَىٰ عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي، فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ",
        "The master supplication for forgiveness: O Allah, You are my Lord; none has the right to be worshipped but You. You created me and I am Your servant…",
        1, "رواه البخاري", "Al-Bukhari")

    private fun bismillah(p: String) = Dhikr("${p}_bism",
        "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ",
        "In the name of Allah, with whose name nothing on earth or in heaven can cause harm; He is the All-Hearing, All-Knowing.",
        3, "رواه أبو داود والترمذي", "Abu Dawud, At-Tirmidhi")

    private fun radeet(p: String) = Dhikr("${p}_radeet",
        "رَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ نَبِيًّا",
        "I am pleased with Allah as Lord, Islam as religion, and Muhammad (peace be upon him) as Prophet.",
        3, "رواه أبو داود", "Abu Dawud")

    private fun tasbihDay(p: String) = Dhikr("${p}_bihamd", "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ", "Glory and praise be to Allah.", 100, "رواه مسلم", "Muslim")

    private val morning = listOf(
        Dhikr("m_asbahna",
            "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَىٰ كُلِّ شَيْءٍ قَدِيرٌ",
            "We have entered the morning and all dominion belongs to Allah; praise be to Allah. None has the right to be worshipped but Allah alone…",
            1, "رواه مسلم", "Muslim"),
        ayatKursi("m"),
    ) + quls("m", 3) + listOf(
        sayyid("m"),
        Dhikr("m_bika", "اللَّهُمَّ بِكَ أَصْبَحْنَا، وَبِكَ أَمْسَيْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ النُّشُورُ",
            "O Allah, by You we enter the morning and the evening, by You we live and die, and to You is the resurrection.", 1, "رواه الترمذي", "At-Tirmidhi"),
        bismillah("m"),
        radeet("m"),
        tasbihDay("m"),
    )

    private val evening = listOf(
        Dhikr("e_amsayna",
            "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَىٰ كُلِّ شَيْءٍ قَدِيرٌ",
            "We have entered the evening and all dominion belongs to Allah; praise be to Allah. None has the right to be worshipped but Allah alone…",
            1, "رواه مسلم", "Muslim"),
        ayatKursi("e"),
    ) + quls("e", 3) + listOf(
        sayyid("e"),
        Dhikr("e_bika", "اللَّهُمَّ بِكَ أَمْسَيْنَا، وَبِكَ أَصْبَحْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ الْمَصِيرُ",
            "O Allah, by You we enter the evening and the morning, by You we live and die, and to You is the final return.", 1, "رواه الترمذي", "At-Tirmidhi"),
        bismillah("e"),
        Dhikr("e_kalimat", "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ",
            "I seek refuge in the perfect words of Allah from the evil of what He created.", 3, "رواه مسلم", "Muslim"),
        radeet("e"),
        tasbihDay("e"),
    )

    private val afterPrayer = listOf(
        Dhikr("p_istighfar", "أَسْتَغْفِرُ اللَّهَ", "I seek Allah's forgiveness.", 3, "رواه مسلم", "Muslim"),
        Dhikr("p_salam", "اللَّهُمَّ أَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ، تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْإِكْرَامِ",
            "O Allah, You are Peace and from You is peace. Blessed are You, Possessor of majesty and honour.", 1, "رواه مسلم", "Muslim"),
        Dhikr("p_subhan", "سُبْحَانَ اللَّهِ", "Glory be to Allah.", 33, "رواه مسلم", "Muslim"),
        Dhikr("p_hamd", "الْحَمْدُ لِلَّهِ", "All praise is for Allah.", 33, "رواه مسلم", "Muslim"),
        Dhikr("p_akbar", "اللَّهُ أَكْبَرُ", "Allah is the Greatest.", 33, "رواه مسلم", "Muslim"),
        Dhikr("p_tahlil", "لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَىٰ كُلِّ شَيْءٍ قَدِيرٌ",
            "None has the right to be worshipped but Allah alone, without partner. His is the dominion and praise, and He is able to do all things.", 1, "رواه مسلم", "Muslim"),
        ayatKursi("p"),
        Dhikr("p_aini", "اللَّهُمَّ أَعِنِّي عَلَىٰ ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ",
            "O Allah, help me to remember You, thank You and worship You well.", 1, "رواه أبو داود", "Abu Dawud"),
    )

    private val sleep = listOf(
        Dhikr("s_bism", "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا", "In Your name, O Allah, I die and I live.", 1, "رواه البخاري", "Al-Bukhari"),
        ayatKursi("s"),
    ) + quls("s", 3) + listOf(
        Dhikr("s_qini", "اللَّهُمَّ قِنِي عَذَابَكَ يَوْمَ تَبْعَثُ عِبَادَكَ", "O Allah, protect me from Your punishment on the day You resurrect Your servants.", 3, "رواه أبو داود", "Abu Dawud"),
        Dhikr("s_subhan", "سُبْحَانَ اللَّهِ", "Glory be to Allah.", 33, "متفق عليه", "Bukhari & Muslim"),
        Dhikr("s_hamd", "الْحَمْدُ لِلَّهِ", "All praise is for Allah.", 33, "متفق عليه", "Bukhari & Muslim"),
        Dhikr("s_akbar", "اللَّهُ أَكْبَرُ", "Allah is the Greatest.", 34, "متفق عليه", "Bukhari & Muslim"),
    )

    private val waking = listOf(
        Dhikr("w_ahyana", "الْحَمْدُ لِلَّهِ الَّذِي أَحْيَانَا بَعْدَ مَا أَمَاتَنَا وَإِلَيْهِ النُّشُورُ",
            "Praise be to Allah who gave us life after causing us to die, and to Him is the resurrection.", 1, "رواه البخاري", "Al-Bukhari"),
        Dhikr("w_afani", "الْحَمْدُ لِلَّهِ الَّذِي عَافَانِي فِي جَسَدِي، وَرَدَّ عَلَيَّ رُوحِي، وَأَذِنَ لِي بِذِكْرِهِ",
            "Praise be to Allah who kept my body well, returned my soul to me and allowed me to remember Him.", 1, "رواه الترمذي", "At-Tirmidhi"),
    )

    fun of(category: DhikrCategory): List<Dhikr> = when (category) {
        DhikrCategory.MORNING -> morning
        DhikrCategory.EVENING -> evening
        DhikrCategory.AFTER_PRAYER -> afterPrayer
        DhikrCategory.SLEEP -> sleep
        DhikrCategory.WAKING -> waking
    }
}
