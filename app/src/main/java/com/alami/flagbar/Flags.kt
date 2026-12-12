package com.alami.flagbar

data class Flag(val code: String, val nameAr: String)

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
        Flag("JP", "اليابان")
    )

    /** Builds the flag emoji from a 2-letter country code (e.g. "AE" -> 🇦🇪). */
    fun emoji(code: String): String {
        val sb = StringBuilder()
        for (ch in code.uppercase()) {
            sb.appendCodePoint(0x1F1E6 + (ch - 'A'))
        }
        return sb.toString()
    }
}
