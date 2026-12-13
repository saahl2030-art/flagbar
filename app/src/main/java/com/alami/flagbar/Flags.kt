package com.alami.flagbar

import android.graphics.Color

data class Flag(val code: String, val nameAr: String, val region: String = "world")

/** Fan design: club-style colours only, no official logos. */
data class Fan(val id: String, val nameAr: String, val colors: List<Int>)

object Flags {
    val all = listOf(
        Flag("AE", "الإمارات", "gulf"),
        Flag("SA", "السعودية", "gulf"),
        Flag("QA", "قطر", "gulf"),
        Flag("KW", "الكويت", "gulf"),
        Flag("BH", "البحرين", "gulf"),
        Flag("OM", "عُمان", "gulf"),
        Flag("EG", "مصر", "arab"),
        Flag("JO", "الأردن", "arab"),
        Flag("IQ", "العراق", "arab"),
        Flag("SY", "سوريا", "arab"),
        Flag("LB", "لبنان", "arab"),
        Flag("PS", "فلسطين", "arab"),
        Flag("YE", "اليمن", "arab"),
        Flag("SD", "السودان", "arab"),
        Flag("LY", "ليبيا", "arab"),
        Flag("TN", "تونس", "arab"),
        Flag("DZ", "الجزائر", "arab"),
        Flag("MA", "المغرب", "arab"),
        Flag("PK", "باكستان", "world"),
        Flag("IN", "الهند", "world"),
        Flag("PH", "الفلبين", "world"),
        Flag("BD", "بنغلاديش", "world"),
        Flag("NP", "نيبال", "world"),
        Flag("LK", "سريلانكا", "world"),
        Flag("TR", "تركيا", "world"),
        Flag("GB", "بريطانيا", "world"),
        Flag("US", "أمريكا", "world"),
        Flag("FR", "فرنسا", "world"),
        Flag("DE", "ألمانيا", "world"),
        Flag("ES", "إسبانيا", "world"),
        Flag("IT", "إيطاليا", "world"),
        Flag("PT", "البرتغال", "world"),
        Flag("BR", "البرازيل", "world"),
        Flag("AR", "الأرجنتين", "world"),
        Flag("JP", "اليابان", "world"),
        Flag("KR", "كوريا", "world")
    )

    val fans = listOf(
        Fan("wb", "أبيض وأسود", listOf(Color.WHITE, Color.BLACK, Color.WHITE)),
        Fan("rw", "أحمر وأبيض", listOf(Color.parseColor("#D71920"), Color.WHITE, Color.parseColor("#D71920"))),
        Fan("bw", "أزرق وأبيض", listOf(Color.parseColor("#1E4FA3"), Color.WHITE, Color.parseColor("#1E4FA3"))),
        Fan("yb", "أصفر وأزرق", listOf(Color.parseColor("#F7C600"), Color.parseColor("#1E4FA3"), Color.parseColor("#F7C600"))),
        Fan("rb", "أحمر وأسود", listOf(Color.parseColor("#C8102E"), Color.BLACK, Color.parseColor("#C8102E"))),
        Fan("gw", "أخضر وأبيض", listOf(Color.parseColor("#00843D"), Color.WHITE, Color.parseColor("#00843D")))
    )

    fun fanById(id: String): Fan? = fans.firstOrNull { it.id == id }

    /** Builds the flag emoji from a 2-letter country code (e.g. "AE" -> 🇦🇪). */
    fun emoji(code: String): String {
        val sb = StringBuilder()
        for (ch in code.uppercase()) {
            sb.appendCodePoint(0x1F1E6 + (ch - 'A'))
        }
        return sb.toString()
    }
}
