package com.animide.audiototext.asr

enum class LanguageCategory(val label: String) {
    ALL("All"),
    INDIAN("Indian"),
    EUROPEAN("European"),
    ASIAN("Asian"),
    GLOBAL("Global"),
}

/**
 * A downloadable Hugging Face TinyASR model pack (.tzf.gz -> uncompressed .tzf on disk).
 */
data class TinyAsrModelPack(
    val packId: String,
    val remoteFileName: String,
    val localFileName: String,
    val downloadSizeBytes: Long,
    val includedCodes: List<String>,
) {
    val downloadUrl: String
        get() = "https://huggingface.co/TelegramMessenger/TinyASR/resolve/main/models/$remoteFileName?download=true"

    val downloadSizeMbLabel: String
        get() = "${(downloadSizeBytes / (1024.0 * 1024.0)).let { "%.1f".format(it) }} MB"
}

/**
 * Individual selectable language entry shown in Download Language & language pickers.
 */
data class LanguageItem(
    val code: String,
    val name: String,
    val nativeName: String,
    val flagEmoji: String,
    val category: LanguageCategory,
    val packId: String,
)

object TinyAsrCatalog {
    const val SILERO_VAD_URL =
        "https://huggingface.co/TelegramMessenger/TinyASR/resolve/main/models/silero_vad.onnx.gz?download=true"
    const val SILERO_VAD_FILE = "silero_vad.onnx"
    const val SILERO_VAD_BYTES = 1_936_861L

    const val TINYLID_URL =
        "https://huggingface.co/TelegramMessenger/TinyASR/resolve/main/models/tinylid.bin.gz?download=true"
    const val TINYLID_FILE = "tinylid.bin"
    const val TINYLID_BYTES = 3_877_996L

    const val TINYPAR_URL =
        "https://huggingface.co/TelegramMessenger/TinyASR/resolve/main/models/tinypar.tpar.gz?download=true"
    const val TINYPAR_FILE = "tinypar.tpar"
    const val TINYPAR_BYTES = 714_826L

    val packs: List<TinyAsrModelPack> = listOf(
        TinyAsrModelPack("en-es-it-pt", "en-es-it-pt.tzf.gz", "en-es-it-pt.tzf", 32_201_841L, listOf("en", "es", "it", "pt")),
        TinyAsrModelPack("hi-mr-ur", "hi-mr-ur.tzf.gz", "hi-mr-ur.tzf", 31_845_582L, listOf("hi", "mr", "ur")),
        TinyAsrModelPack("ta-te-kn-ml", "ta-te-kn-ml.tzf.gz", "ta-te-kn-ml.tzf", 38_749_394L, listOf("ta", "te", "kn", "ml")),
        TinyAsrModelPack("gu-bn-pa-si-or-as", "gu-bn-pa-si-or-as.tzf.gz", "gu-bn-pa-si-or-as.tzf", 38_290_793L, listOf("gu", "bn", "pa", "si", "or", "as")),
        TinyAsrModelPack("fr-de", "fr-de.tzf.gz", "fr-de.tzf", 32_274_593L, listOf("fr", "de")),
        TinyAsrModelPack("en-ru-uk", "en-ru-uk.tzf.gz", "en-ru-uk.tzf", 33_400_935L, listOf("ru", "uk")),
        TinyAsrModelPack("nl-sv-no-da-is-af", "nl-sv-no-da-is-af.tzf.gz", "nl-sv-no-da-is-af.tzf", 38_278_216L, listOf("nl", "sv", "no", "da", "is", "af")),
        TinyAsrModelPack("pl-cs-sk", "pl-cs-sk.tzf.gz", "pl-cs-sk.tzf", 31_813_763L, listOf("pl", "cs", "sk")),
        TinyAsrModelPack("bg-sr-hr-bs-sl-mk", "bg-sr-hr-bs-sl-mk.tzf.gz", "bg-sr-hr-bs-sl-mk.tzf", 36_792_910L, listOf("bg", "sr", "hr", "bs", "sl", "mk")),
        TinyAsrModelPack("hu-fi-et", "hu-fi-et.tzf.gz", "hu-fi-et.tzf", 37_774_766L, listOf("hu", "fi", "et")),
        TinyAsrModelPack("ro-sq", "ro-sq.tzf.gz", "ro-sq.tzf", 36_809_390L, listOf("ro", "sq")),
        TinyAsrModelPack("lt-lv", "lt-lv.tzf.gz", "lt-lv.tzf", 36_807_639L, listOf("lt", "lv")),
        TinyAsrModelPack("el", "el.tzf.gz", "el.tzf", 35_845_004L, listOf("el")),
        TinyAsrModelPack("be", "be.tzf.gz", "be.tzf", 36_771_925L, listOf("be")),
        TinyAsrModelPack("zh", "zh.tzf.gz", "zh.tzf", 37_248_428L, listOf("zh")),
        TinyAsrModelPack("yue", "yue.tzf.gz", "yue.tzf", 39_728_127L, listOf("yue")),
        TinyAsrModelPack("ja", "ja.tzf.gz", "ja.tzf", 38_764_152L, listOf("ja")),
        TinyAsrModelPack("ko", "ko.tzf.gz", "ko.tzf", 37_771_646L, listOf("ko")),
        TinyAsrModelPack("id-ms", "id-ms.tzf.gz", "id-ms.tzf", 31_307_736L, listOf("id", "ms")),
        TinyAsrModelPack("vi", "vi.tzf.gz", "vi.tzf", 36_794_068L, listOf("vi")),
        TinyAsrModelPack("th-lo", "th-lo.tzf.gz", "th-lo.tzf", 36_804_870L, listOf("th", "lo")),
        TinyAsrModelPack("my", "my.tzf.gz", "my.tzf", 35_838_550L, listOf("my")),
        TinyAsrModelPack("en-km", "en-km.tzf.gz", "en-km.tzf", 30_127_841L, listOf("km")),
        TinyAsrModelPack("mn", "mn.tzf.gz", "mn.tzf", 36_715_471L, listOf("mn")),
        TinyAsrModelPack("ar", "ar.tzf.gz", "ar.tzf", 31_288_180L, listOf("ar")),
        TinyAsrModelPack("fa", "fa.tzf.gz", "fa.tzf", 35_815_690L, listOf("fa")),
        TinyAsrModelPack("he", "he.tzf.gz", "he.tzf", 37_799_563L, listOf("he")),
        TinyAsrModelPack("tr-az", "tr-az.tzf.gz", "tr-az.tzf", 31_313_496L, listOf("tr", "az")),
        TinyAsrModelPack("ka-hy", "ka-hy.tzf.gz", "ka-hy.tzf", 36_813_389L, listOf("ka", "hy")),
        TinyAsrModelPack("kk-ky", "kk-ky.tzf.gz", "kk-ky.tzf", 37_766_858L, listOf("kk", "ky")),
        TinyAsrModelPack("uz", "uz.tzf.gz", "uz.tzf", 34_192_838L, listOf("uz")),
        TinyAsrModelPack("tg", "tg.tzf.gz", "tg.tzf", 36_742_394L, listOf("tg")),
        TinyAsrModelPack("tk", "tk.tzf.gz", "tk.tzf", 36_778_359L, listOf("tk")),
        TinyAsrModelPack("tt-ba", "tt-ba.tzf.gz", "tt-ba.tzf", 37_754_681L, listOf("tt", "ba")),
        TinyAsrModelPack("ku", "ku.tzf.gz", "ku.tzf", 36_787_158L, listOf("ku-Kurmanji", "ku-Sorani")),
        TinyAsrModelPack("am", "am.tzf.gz", "am.tzf", 36_730_123L, listOf("am")),
    )

    val packById: Map<String, TinyAsrModelPack> = packs.associateBy { it.packId }

    val languages: List<LanguageItem> = listOf(
        // Featured / Priority order matching UI Showcase (English, Hindi, Telugu, Tamil, Kannada, Malayalam...)
        LanguageItem("en", "English", "English", "\uD83C\uDDFA\uD83C\uDDF8", LanguageCategory.EUROPEAN, "en-es-it-pt"),
        LanguageItem("hi", "Hindi", "हिन्दी", "\uD83C\uDDEE\uD83C\uDDF3", LanguageCategory.INDIAN, "hi-mr-ur"),
        LanguageItem("te", "Telugu", "తెలుగు", "\uD83C\uDDEE\uD83C\uDDF3", LanguageCategory.INDIAN, "ta-te-kn-ml"),
        LanguageItem("ta", "Tamil", "தமிழ்", "\uD83C\uDDEE\uD83C\uDDF3", LanguageCategory.INDIAN, "ta-te-kn-ml"),
        LanguageItem("kn", "Kannada", "ಕನ್ನಡ", "\uD83C\uDDEE\uD83C\uDDF3", LanguageCategory.INDIAN, "ta-te-kn-ml"),
        LanguageItem("ml", "Malayalam", "മലയാളം", "\uD83C\uDDEE\uD83C\uDDF3", LanguageCategory.INDIAN, "ta-te-kn-ml"),
        LanguageItem("mr", "Marathi", "मराठी", "\uD83C\uDDEE\uD83C\uDDF3", LanguageCategory.INDIAN, "hi-mr-ur"),
        LanguageItem("ur", "Urdu", "اردو", "\uD83C\uDDF5\uD83C\uDDF0", LanguageCategory.INDIAN, "hi-mr-ur"),
        LanguageItem("bn", "Bengali", "বাংলা", "\uD83C\uDDEE\uD83C\uDDF3", LanguageCategory.INDIAN, "gu-bn-pa-si-or-as"),
        LanguageItem("gu", "Gujarati", "ગુજરાતી", "\uD83C\uDDEE\uD83C\uDDF3", LanguageCategory.INDIAN, "gu-bn-pa-si-or-as"),
        LanguageItem("pa", "Punjabi", "ਪੰਜਾਬੀ", "\uD83C\uDDEE\uD83C\uDDF3", LanguageCategory.INDIAN, "gu-bn-pa-si-or-as"),
        LanguageItem("or", "Odia", "ଓଡ଼ିଆ", "\uD83C\uDDEE\uD83C\uDDF3", LanguageCategory.INDIAN, "gu-bn-pa-si-or-as"),
        LanguageItem("as", "Assamese", "অসমীয়া", "\uD83C\uDDEE\uD83C\uDDF3", LanguageCategory.INDIAN, "gu-bn-pa-si-or-as"),
        LanguageItem("si", "Sinhala", "සිංහල", "\uD83C\uDDF1\uD83C\uDDF0", LanguageCategory.INDIAN, "gu-bn-pa-si-or-as"),

        // European
        LanguageItem("es", "Spanish", "Español", "\uD83C\uDDEA\uD83C\uDDF8", LanguageCategory.EUROPEAN, "en-es-it-pt"),
        LanguageItem("fr", "French", "Français", "\uD83C\uDDEB\uD83C\uDDF7", LanguageCategory.EUROPEAN, "fr-de"),
        LanguageItem("de", "German", "Deutsch", "\uD83C\uDDE9\uD83C\uDDEA", LanguageCategory.EUROPEAN, "fr-de"),
        LanguageItem("it", "Italian", "Italiano", "\uD83C\uDDEE\uD83C\uDDF9", LanguageCategory.EUROPEAN, "en-es-it-pt"),
        LanguageItem("pt", "Portuguese", "Português", "\uD83C\uDDE7\uD83C\uDDF7", LanguageCategory.EUROPEAN, "en-es-it-pt"),
        LanguageItem("ru", "Russian", "Русский", "\uD83C\uDDF7\uD83C\uDDFA", LanguageCategory.EUROPEAN, "en-ru-uk"),
        LanguageItem("uk", "Ukrainian", "Українська", "\uD83C\uDDFA\uD83C\uDDE6", LanguageCategory.EUROPEAN, "en-ru-uk"),
        LanguageItem("nl", "Dutch", "Nederlands", "\uD83C\uDDF3\uD83C\uDDF1", LanguageCategory.EUROPEAN, "nl-sv-no-da-is-af"),
        LanguageItem("pl", "Polish", "Polski", "\uD83C\uDDF5\uD83C\uDDF1", LanguageCategory.EUROPEAN, "pl-cs-sk"),
        LanguageItem("sv", "Swedish", "Svenska", "\uD83C\uDDF8\uD83C\uDDEA", LanguageCategory.EUROPEAN, "nl-sv-no-da-is-af"),
        LanguageItem("no", "Norwegian", "Norsk", "\uD83C\uDDF3\uD83C\uDDF4", LanguageCategory.EUROPEAN, "nl-sv-no-da-is-af"),
        LanguageItem("da", "Danish", "Dansk", "\uD83C\uDDE9\uD83C\uDDF0", LanguageCategory.EUROPEAN, "nl-sv-no-da-is-af"),
        LanguageItem("is", "Icelandic", "Íslenska", "\uD83C\uDDEE\uD83C\uDDF8", LanguageCategory.EUROPEAN, "nl-sv-no-da-is-af"),
        LanguageItem("cs", "Czech", "Čeština", "\uD83C\uDDE8\uD83C\uDDFF", LanguageCategory.EUROPEAN, "pl-cs-sk"),
        LanguageItem("sk", "Slovak", "Slovenčina", "\uD83C\uDDF8\uD83C\uDDF0", LanguageCategory.EUROPEAN, "pl-cs-sk"),
        LanguageItem("el", "Greek", "Ελληνικά", "\uD83C\uDDEC\uD83C\uDDF7", LanguageCategory.EUROPEAN, "el"),
        LanguageItem("ro", "Romanian", "Română", "\uD83C\uDDF7\uD83C\uDDF4", LanguageCategory.EUROPEAN, "ro-sq"),
        LanguageItem("sq", "Albanian", "Shqip", "\uD83C\uDDE6\uD83C\uDDF1", LanguageCategory.EUROPEAN, "ro-sq"),
        LanguageItem("hu", "Hungarian", "Magyar", "\uD83C\uDDED\uD83C\uDDFA", LanguageCategory.EUROPEAN, "hu-fi-et"),
        LanguageItem("fi", "Finnish", "Suomi", "\uD83C\uDDEB\uD83C\uDDEE", LanguageCategory.EUROPEAN, "hu-fi-et"),
        LanguageItem("et", "Estonian", "Eesti", "\uD83C\uDDEA\uD83C\uDDEA", LanguageCategory.EUROPEAN, "hu-fi-et"),
        LanguageItem("bg", "Bulgarian", "Български", "\uD83C\uDDE7\uD83C\uDDEC", LanguageCategory.EUROPEAN, "bg-sr-hr-bs-sl-mk"),
        LanguageItem("sr", "Serbian", "Српски", "\uD83C\uDDF7\uD83C\uDDF8", LanguageCategory.EUROPEAN, "bg-sr-hr-bs-sl-mk"),
        LanguageItem("hr", "Croatian", "Hrvatski", "\uD83C\uDDED\uD83C\uDDF7", LanguageCategory.EUROPEAN, "bg-sr-hr-bs-sl-mk"),
        LanguageItem("bs", "Bosnian", "Bosanski", "\uD83C\uDDE7\uD83C\uDDE6", LanguageCategory.EUROPEAN, "bg-sr-hr-bs-sl-mk"),
        LanguageItem("sl", "Slovenian", "Slovenščina", "\uD83C\uDDF8\uD83C\uDDEE", LanguageCategory.EUROPEAN, "bg-sr-hr-bs-sl-mk"),
        LanguageItem("mk", "Macedonian", "Македонски", "\uD83C\uDDF2\uD83C\uDDF0", LanguageCategory.EUROPEAN, "bg-sr-hr-bs-sl-mk"),
        LanguageItem("lt", "Lithuanian", "Lietuvių", "\uD83C\uDDF1\uD83C\uDDF9", LanguageCategory.EUROPEAN, "lt-lv"),
        LanguageItem("lv", "Latvian", "Latviešu", "\uD83C\uDDF1\uD83C\uDDFB", LanguageCategory.EUROPEAN, "lt-lv"),
        LanguageItem("be", "Belarusian", "Беларуская", "\uD83C\uDDE7\uD83C\uDDFE", LanguageCategory.EUROPEAN, "be"),

        // Asian
        LanguageItem("zh", "Chinese (Mandarin)", "中文", "\uD83C\uDDE8\uD83C\uDDF3", LanguageCategory.ASIAN, "zh"),
        LanguageItem("yue", "Cantonese", "粵語", "\uD83C\uDDED\uD83C\uDDF0", LanguageCategory.ASIAN, "yue"),
        LanguageItem("ja", "Japanese", "日本語", "\uD83C\uDDEF\uD83C\uDDF5", LanguageCategory.ASIAN, "ja"),
        LanguageItem("ko", "Korean", "한국어", "\uD83C\uDDF0\uD83C\uDDF7", LanguageCategory.ASIAN, "ko"),
        LanguageItem("id", "Indonesian", "Bahasa Indonesia", "\uD83C\uDDEE\uD83C\uDDE9", LanguageCategory.ASIAN, "id-ms"),
        LanguageItem("ms", "Malay", "Bahasa Melayu", "\uD83C\uDDF2\uD83C\uDDFE", LanguageCategory.ASIAN, "id-ms"),
        LanguageItem("vi", "Vietnamese", "Tiếng Việt", "\uD83C\uDDFB\uD83C\uDDF3", LanguageCategory.ASIAN, "vi"),
        LanguageItem("th", "Thai", "ไทย", "\uD83C\uDDF9\uD83C\uDDED", LanguageCategory.ASIAN, "th-lo"),
        LanguageItem("lo", "Lao", "ລາວ", "\uD83C\uDDF1\uD83C\uDDE6", LanguageCategory.ASIAN, "th-lo"),
        LanguageItem("my", "Burmese", "မြန်မာ", "\uD83C\uDDF2\uD83C\uDDF2", LanguageCategory.ASIAN, "my"),
        LanguageItem("km", "Khmer", "ខ្មែរ", "\uD83C\uDDF0\uD83C\uDDED", LanguageCategory.ASIAN, "en-km"),
        LanguageItem("mn", "Mongolian", "Монгол", "\uD83C\uDDF2\uD83C\uDDF3", LanguageCategory.ASIAN, "mn"),
        LanguageItem("kk", "Kazakh", "Қазақша", "\uD83C\uDDF0\uD83C\uDDFF", LanguageCategory.ASIAN, "kk-ky"),
        LanguageItem("ky", "Kyrgyz", "Кыргызча", "\uD83C\uDDF0\uD83C\uDDEC", LanguageCategory.ASIAN, "kk-ky"),
        LanguageItem("uz", "Uzbek", "Oʻzbek", "\uD83C\uDDFA\uD83C\uDDFF", LanguageCategory.ASIAN, "uz"),
        LanguageItem("tg", "Tajik", "Тоҷикӣ", "\uD83C\uDDF9\uD83C\uDDEF", LanguageCategory.ASIAN, "tg"),
        LanguageItem("tk", "Turkmen", "Türkmen", "\uD83C\uDDF9\uD83C\uDDF2", LanguageCategory.ASIAN, "tk"),
        LanguageItem("tt", "Tatar", "Татарча", "\uD83C\uDF0F", LanguageCategory.ASIAN, "tt-ba"),
        LanguageItem("ba", "Bashkir", "Башҡортса", "\uD83C\uDF0F", LanguageCategory.ASIAN, "tt-ba"),

        // Middle East, Caucasus & Africa (Global)
        LanguageItem("ar", "Arabic", "العربية", "\uD83C\uDDF8\uD83C\uDDE6", LanguageCategory.GLOBAL, "ar"),
        LanguageItem("tr", "Turkish", "Türkçe", "\uD83C\uDDF9\uD83C\uDDF7", LanguageCategory.GLOBAL, "tr-az"),
        LanguageItem("az", "Azerbaijani", "Azərbaycan", "\uD83C\uDDE6\uD83C\uDDFF", LanguageCategory.GLOBAL, "tr-az"),
        LanguageItem("fa", "Persian", "فارسی", "\uD83C\uDDEE\uD83C\uDDF7", LanguageCategory.GLOBAL, "fa"),
        LanguageItem("he", "Hebrew", "עברית", "\uD83C\uDDEE\uD83C\uDDF1", LanguageCategory.GLOBAL, "he"),
        LanguageItem("ka", "Georgian", "ქართული", "\uD83C\uDDEC\uD83C\uDDEA", LanguageCategory.GLOBAL, "ka-hy"),
        LanguageItem("hy", "Armenian", "Հայերեն", "\uD83C\uDDE6\uD83C\uDDF2", LanguageCategory.GLOBAL, "ka-hy"),
        LanguageItem("ku-Kurmanji", "Kurdish (Kurmanji)", "Kurmancî", "\uD83C\uDF0D", LanguageCategory.GLOBAL, "ku"),
        LanguageItem("ku-Sorani", "Kurdish (Sorani)", "سۆرانی", "\uD83C\uDF0D", LanguageCategory.GLOBAL, "ku"),
        LanguageItem("am", "Amharic", "አማርኛ", "\uD83C\uDDEA\uD83C\uDDF9", LanguageCategory.GLOBAL, "am"),
        LanguageItem("af", "Afrikaans", "Afrikaans", "\uD83C\uDDFF\uD83C\uDDE6", LanguageCategory.GLOBAL, "nl-sv-no-da-is-af"),
    )

    fun findLanguage(code: String): LanguageItem? {
        val norm = code.trim().lowercase()
        return languages.firstOrNull { it.code.lowercase() == norm }
            ?: languages.firstOrNull { it.code.lowercase().startsWith("$norm-") }
    }

    fun packForLanguage(code: String): TinyAsrModelPack? {
        val item = findLanguage(code) ?: return null
        return packById[item.packId]
    }
}
