package com.looomix.zip361

import com.looomix.zip361.core.AppLanguage
import com.looomix.zip361.core.ArchiveFormat
import com.looomix.zip361.core.ArchiveService
import com.looomix.zip361.core.CompressionLevel
import com.looomix.zip361.core.CompressionOptions
import com.looomix.zip361.core.EngineStatus
import com.looomix.zip361.core.ErrorAdvice
import com.looomix.zip361.core.Formats
import com.looomix.zip361.core.I18n
import com.looomix.zip361.core.Platform
import com.looomix.zip361.core.RelativeTime
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import kotlin.io.path.createDirectories
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class LogicAuditTest {

    private fun engineBinary(): Path? {
        val env = System.getenv("SEVENZIP_TEST_BIN")
        if (!env.isNullOrBlank()) return Paths.get(env)
        val base = Paths.get(System.getProperty("user.dir"), "src", "main", "resources", "engine")
        val candidates = if (System.getProperty("os.name").lowercase().contains("win")) listOf("7z.exe") else listOf("7zz", "7z", "7za")
        return candidates.map { base.resolve(it) }.firstOrNull { Files.isRegularFile(it) }
    }

    @Test
    fun wildcardLikeNamesAreCompressedExtractedAndDeletedLiterally() {
        val bin = engineBinary() ?: return
        val svc = ArchiveService { bin }
        val tmp = Files.createTempDirectory("361zip-audit-wildcard-")
        try {
            // Build a ZIP containing literal * names in its entry paths. This works on Windows too,
            // where the filesystem itself does not allow such characters in real file names.
            val archive = tmp.resolve("literal.zip")
            ZipOutputStream(Files.newOutputStream(archive)).use { zip ->
                for ((entryName, content) in listOf(
                    "a*.txt" to "star-only",
                    "ab.txt" to "other-only",
                    "dir*/" to "",
                    "dir*/inside.txt" to "inside",
                    "dirx/keep.txt" to "keep"
                )) {
                    zip.putNextEntry(ZipEntry(entryName))
                    if (content.isNotEmpty()) zip.write(content.toByteArray(Charsets.UTF_8))
                    zip.closeEntry()
                }
            }
            val listing = svc.list(archive)
            val paths = listing.entries.map { it.path }
            assertTrue("a*.txt" in paths, "字面量含 * 的条目应被原样列出: $paths")
            assertTrue("ab.txt" in paths)
            assertTrue("dir*" in paths, "目录条目应原样列出: $paths")
            assertTrue("dirx/keep.txt" in paths)

            val starEntry = listing.entries.first { it.path == "a*.txt" }
            assertEquals("star-only", String(svc.extractEntryBytes(archive, starEntry)))
            val out = tmp.resolve("out-star.txt")
            svc.extractEntryToFile(archive, starEntry, out)
            assertEquals("star-only", Files.readString(out), "单条提取不应把 a*.txt 当作通配符同时提取 ab.txt")

            val dirEntry = listing.entries.first { it.path == "dir*" }
            svc.deleteEntries(archive, listOf(dirEntry, starEntry))
            val after = svc.list(archive).entries.map { it.path }
            assertFalse(after.any { it == "a*.txt" || it.startsWith("dir*") }, "应仅删除字面量目标: $after")
            assertTrue("ab.txt" in after)
            assertTrue("dirx/keep.txt" in after)
            assertTrue(svc.test(archive).ok)

            if (Platform.isWindows) return
            // On POSIX filesystems we can also exercise creating, compressing, opening and extracting
            // real files whose own names contain wildcard characters.
            val star = tmp.resolve("a*.txt").also { it.writeText("star-only") }
            val other = tmp.resolve("ab.txt").also { it.writeText("other-only") }
            val starDir = tmp.resolve("dir*").also { it.createDirectories() }
            starDir.resolve("inside.txt").writeText("inside")
            val otherDir = tmp.resolve("dirx").also { it.createDirectories() }
            otherDir.resolve("keep.txt").writeText("keep")
            val compressed = tmp.resolve("compressed.zip")
            svc.compress(
                compressed,
                listOf(star, other, starDir, otherDir),
                CompressionOptions(ArchiveFormat.ZIP, CompressionLevel.FAST)
            )
            val compressedPaths = svc.list(compressed).entries.map { it.path }
            assertTrue("a*.txt" in compressedPaths, "字面量含 * 的文件名应被原样加入压缩包: $compressedPaths")
            assertTrue("dir*" in compressedPaths)
            assertTrue(svc.extractEntryBytes(compressed, svc.list(compressed).entries.first { it.path == "a*.txt" }).contentEquals("star-only".toByteArray()))

            // Archive paths containing * or ? must also be opened literally (no multi-archive wildcard match).
            val wildcardArchive = tmp.resolve("lit*.zip")
            Files.copy(compressed, wildcardArchive)
            Files.copy(compressed, tmp.resolve("litX.zip"))
            val wildcardListing = svc.list(wildcardArchive)
            assertTrue(wildcardListing.entries.any { it.path == "a*.txt" })
            val extracted = tmp.resolve("wildcard-out")
            svc.extract(wildcardArchive, extracted, overwrite = true)
            assertTrue(Files.exists(extracted.resolve("a*.txt")))
            assertTrue(svc.test(wildcardArchive).ok)
        } finally {
            tmp.toFile().deleteRecursively()
        }
    }

    @Test
    fun englishTemplatesCoverTypeLabelsAdviceEngineAndRelativeTime() {
        val old = I18n.current
        try {
            I18n.current = AppLanguage.EN
            assertEquals("ZIP archive", I18n.translate(Formats.typeLabel("demo.zip", false)))
            assertEquals("TXT file", I18n.translate(Formats.typeLabel("demo.txt", false)))
            assertEquals("Details: ", I18n.translate("详细信息："))
            assertEquals("Settings", I18n.translateMessage("设置"))
            assertEquals("raw 设置", I18n.translateMessage("raw 设置"))

            val advice = ErrorAdvice.humanize("Not enough space")
            assertTrue(advice.contains("Not enough disk space"), advice)
            assertFalse(Regex("[\\u4e00-\\u9fff]").containsMatchIn(advice), "英文错误建议不应残留中文: $advice")

            val engine = EngineStatus(true, null, "26.06", "内置", "7-Zip 26.06 · 内置内核")
            val engineText = engine.localizedMessage()
            assertTrue(engineText.contains("Built-in engine"), engineText)
            assertFalse(Regex("[\\u4e00-\\u9fff]").containsMatchIn(engineText), engineText)

            val now = System.currentTimeMillis()
            val recent = RelativeTime.format(now - 3L * 24 * 60 * 60 * 1000, now)
            assertTrue(recent.contains("days ago"), recent)
            assertFalse(Regex("[\\u4e00-\\u9fff]").containsMatchIn(recent), recent)
            val older = RelativeTime.format(now - 40L * 24 * 60 * 60 * 1000, now)
            assertFalse(Regex("[\\u4e00-\\u9fff]").containsMatchIn(older), older)
        } finally {
            I18n.current = old
        }
    }
}
