package com.looomix.zip361.core

import java.util.Locale

enum class AppLanguage(
    val code: String,
    val nativeName: String,
    val isRtl: Boolean = false
) {
    ZH_CN("zh_CN", "简体中文"),
    ZH_TW("zh_TW", "繁體中文"),
    EN("en", "English"),
    KO("ko", "한국어"),
    JA("ja", "日本語"),
    RU("ru", "Русский"),
    DE("de", "Deutsch"),
    FR("fr", "Français"),
    ES("es", "Español"),
    AR("ar", "العربية", isRtl = true);

    val locale: Locale
        get() = Locale.forLanguageTag(
            when (this) {
                ZH_CN -> "zh-CN"
                ZH_TW -> "zh-TW"
                EN -> "en"
                KO -> "ko"
                JA -> "ja"
                RU -> "ru"
                DE -> "de"
                FR -> "fr"
                ES -> "es"
                AR -> "ar"
            }
        )

    companion object {
        fun fromCode(code: String?): AppLanguage? =
            entries.firstOrNull { it.code.equals(code?.trim(), ignoreCase = true) || it.name.equals(code?.trim(), ignoreCase = true) }

        fun systemDefault(): AppLanguage {
            val locale = Locale.getDefault()
            val lang = locale.language.lowercase(Locale.ROOT)
            val country = locale.country.uppercase(Locale.ROOT)
            return when (lang) {
                "zh" -> if (country in setOf("TW", "HK", "MO")) ZH_TW else ZH_CN
                "ko" -> KO
                "ja" -> JA
                "ru" -> RU
                "de" -> DE
                "fr" -> FR
                "es" -> ES
                "ar" -> AR
                "en" -> EN
                else -> ZH_CN
            }
        }
    }
}