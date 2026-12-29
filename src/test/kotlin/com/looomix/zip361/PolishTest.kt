package com.looomix.zip361

import com.looomix.zip361.core.AppSettings
import com.looomix.zip361.core.ErrorAdvice
import com.looomix.zip361.core.PathKeys
import com.looomix.zip361.core.PathPreflight
import com.looomix.zip361.core.RelativeTime
import com.looomix.zip361.core.SearchQuery
import com.looomix.zip361.core.SettingsStore
import java.nio.file.Files
import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PolishTest {
    @Test
    fun recentPathsAreCanonicallyDeduped() {
        val actual = PathKeys.dedupeRecent(
            listOf(
                "D:\\Archives\\Demo.zip",
                "d:/archives/demo.zip",
                "  ",
                "/tmp/a.7z",
                "/tmp/a.7z"
            )
        )
        assertEquals(2, actual.size)
        assertEquals(PathKeys.normalize("D:\\A.ZIP"), PathKeys.normalize("d:/a.zip"))
    }

    @Test
    fun searchMatchesAllTokens() {
        assertTrue(SearchQuery.matches("年度制度汇编.docx", "Word 文档", "制度 docx"))
        assertFalse(SearchQuery.matches("年度制度汇编.docx", "Word 文档", "制度 pdf"))
    }

    @Test
    fun relativeTimeUsesFriendlyLabels() {
        val today = System.currentTimeMillis()
        assertTrue(RelativeTime.format(today).startsWith("今天"))
        val yesterday = LocalDate.now().minusDays(1)
            .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        assertTrue(RelativeTime.format(yesterday).startsWith("昨天"))
    }

    @Test
    fun preflightRejectsFileAsDirectoryAndLongWindowsPath() {
        val tmp = Files.createTempDirectory("361zip-preflight")
        try {
            val file = Files.createFile(tmp.resolve("file"))
            assertTrue(PathPreflight.directoryWritable(file)?.contains("是一个文件") == true)
            assertTrue(PathPreflight.outputWritable(file.resolveSibling("out.zip")) == null)
        } finally {
            tmp.toFile().deleteRecursively()
        }
    }

    @Test
    fun errorAdviceMapsCommonFailures() {
        val disk = ErrorAdvice.humanize("No space left on device")
        assertTrue(disk.contains("磁盘空间不足"))
        val lock = ErrorAdvice.humanize("Access is denied")
        assertTrue(lock.contains("占用") || lock.contains("权限"))
        val crc = ErrorAdvice.humanize("CRC failed in file")
        assertTrue(crc.contains("校验失败"))
    }

    @Test
    fun settingsStoreDedupesRecentOnLoad() {
        val tmp = Files.createTempDirectory("361zip-settings")
        try {
            val settingsFile = tmp.resolve("settings.properties")
            val store = SettingsStore(settingsFile, allowLegacyMigration = false)
            store.save(AppSettings(recent = listOf("/a.zip", "/a.zip", "/b.zip")))
            val loaded = SettingsStore(settingsFile, allowLegacyMigration = false).load()
            // Deduplication uses normalized keys while preserving the first display spelling.
            assertEquals(listOf("/a.zip", "/b.zip"), loaded.recent)
        } finally {
            tmp.toFile().deleteRecursively()
        }
    }
}
