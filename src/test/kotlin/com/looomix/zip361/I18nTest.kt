package com.looomix.zip361

import com.looomix.zip361.core.AppLanguage
import com.looomix.zip361.core.I18n
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals

class I18nTest {
    @Test fun allTenLanguagesAreAvailable() {
        assertEquals(10, AppLanguage.entries.size)
        assertEquals(
            listOf("zh_CN", "zh_TW", "en", "ko", "ja", "ru", "de", "fr", "es", "ar"),
            AppLanguage.entries.map { it.code }
        )
    }

    @Test fun eachLanguageTranslatesCoreUi() {
        val expected = mapOf(
            AppLanguage.ZH_TW to "設定",
            AppLanguage.EN to "Settings",
            AppLanguage.KO to "설정",
            AppLanguage.JA to "設定",
            AppLanguage.RU to "Настройки",
            AppLanguage.DE to "Einstellungen",
            AppLanguage.FR to "Paramètres",
            AppLanguage.ES to "Configuración",
            AppLanguage.AR to "الإعدادات"
        )
        expected.forEach { (lang, value) ->
            assertEquals(value, I18n.translate("设置", lang))
        }
    }

    @Test fun templatesKeepPlaceholdersAndEnglishFallbackWorks() {
        assertEquals(
            "Added 3 items to demo.7z",
            I18n.translate("已添加 3 个项目到 demo.7z", AppLanguage.EN)
        )
        // Rare core messages without a dedicated pack fall back to English, never Chinese.
        val fallback = I18n.translate("操作失败，但内核未返回更多信息。", AppLanguage.DE)
        assertEquals("Operation failed, and the engine returned no further details.", fallback)
        assertFalse(fallback.any { it.code in 0x4E00..0x9FFF })
    }

    @Test fun switchingLanguageChangesLookupsImmediately() {
        val before = I18n.current
        try {
            I18n.current = AppLanguage.JA
            assertEquals("設定", I18n.translate("设置"))
            I18n.current = AppLanguage.FR
            assertEquals("Paramètres", I18n.translate("设置"))
            assertNotEquals("设置", I18n.translate("取消"))
        } finally {
            I18n.current = before
        }
    }
}
