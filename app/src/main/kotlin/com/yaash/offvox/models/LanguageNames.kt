package com.yaash.offvox.models

object LanguageNames {
    private val displayMap = mapOf(
        "en" to "English",
        "hi" to "हिन्दी (Hindi)",
        "ta" to "தமிழ் (Tamil)",
        "te" to "తెలుగు (Telugu)",
        "kn" to "ಕನ್ನಡ (Kannada)",
        "ml" to "മലയാളം (Malayalam)",
        "mr" to "मराठी (Marathi)",
        "ur" to "اردو (Urdu)",
        "gu" to "ગુજરાતી (Gujarati)",
        "bn" to "বাংলা (Bengali)",
        "pa" to "ਪੰਜਾਬੀ (Punjabi)",
        "si" to "සිංහල (Sinhala)",
        "or" to "ଓଡ଼ିଆ (Odia)",
        "as" to "অসমীয়া (Assamese)",
        "es" to "Español",
        "it" to "Italiano",
        "pt" to "Português",
        "ru" to "Русский",
        "uk" to "Українська"
    )

    private val shortLabelMap = mapOf(
        "en" to "EN",
        "hi" to "HI हिन्दी",
        "ta" to "TA தமிழ்",
        "te" to "TE",
        "kn" to "KN",
        "ml" to "ML",
        "mr" to "MR",
        "ur" to "UR",
        "gu" to "GU",
        "bn" to "BN",
        "pa" to "PA",
        "si" to "SI",
        "or" to "OR",
        "as" to "AS",
        "es" to "ES",
        "it" to "IT",
        "pt" to "PT",
        "ru" to "RU",
        "uk" to "UK"
    )

    fun display(code: String): String = displayMap[code.lowercase()] ?: code.uppercase()

    fun shortLabel(code: String): String = shortLabelMap[code.lowercase()] ?: code.uppercase()
}
