package com.alami.flagbar

import android.graphics.Color

data class Flag(val code: String, val nameAr: String)

/** Fan design: club-style colours only, no official logos. */
data class Fan(val id: String, val nameAr: String, val colors: List<Int>)

object Flags {
    val all = listOf(
        Flag("AE", "الإمارات"),
        Flag("SA", "السعودية"),
        Flag("QA", "قطر"),
        Flag("KW", "الكويت"),
        Flag("BH", "البحرين"),
        Flag("OM", "عُمان"),
        Flag("EG", "مصر"),
        Flag("JO", "الأردن"),
        Flag("IQ", "العراق"),
        Flag("SY", "سوريا"),
        Flag("LB", "لبنان"),
        Flag("PS", "فلسطين"),
        Flag("YE", "اليمن"),
        Flag("SD", "السودان"),
        Flag("LY", "ليبيا"),
        Flag("TN", "تونس"),
        Flag("DZ", "الجزائر"),
        Flag("MA", "المغرب"),
        Flag("PK", "باكستان"),
        Flag("IN", "الهند"),
        Flag("PH", "الفلبين"),
        Flag("BD", "بنغلاديش"),
        Flag("NP", "نيبال"),
        Flag("LK", "سريلانكا"),
        Flag("TR", "تركيا"),
        Flag("GB", "بريطانيا"),
        Flag("US", "أمريكا"),
        Flag("FR", "فرنسا"),
        Flag("DE", "ألمانيا"),
        Flag("ES", "إسبانيا"),
        Flag("IT", "إيطاليا"),
        Flag("PT", "البرتغال"),
        Flag("BR", "البرازيل"),
        Flag("AR", "الأرجنتين"),
        Flag("JP", "اليابان"),
        Flag("KR", "كوريا")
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
