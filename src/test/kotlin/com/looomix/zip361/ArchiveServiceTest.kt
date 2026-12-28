package com.looomix.zip361

import com.looomix.zip361.core.AppSettings
import com.looomix.zip361.core.ArchiveEntry
import com.looomix.zip361.core.ArchiveException
import com.looomix.zip361.core.ArchiveFormat
import com.looomix.zip361.core.ArchiveService
import com.looomix.zip361.core.CompressionLevel
import com.looomix.zip361.core.CompressionOptions
import com.looomix.zip361.core.Formats
import com.looomix.zip361.core.SafetyReport
import com.looomix.zip361.core.SettingsStore
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import kotlin.io.path.createDirectories
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ArchiveServiceTest {

    private fun engineBinary(): Path? {
        val env = System.getenv("SEVENZIP_TEST_BIN")
        if (!env.isNullOrBlank()) return Paths.get(env)
        val base = Paths.get(System.getProperty("user.dir"), "src", "main", "resources", "engine")
        val candidates = if (System.getProperty("os.name").lowercase().contains("win")) {
            listOf("7z.exe")
        } else listOf("7zz", "7z", "7za")
        return candidates.map { base.resolve(it) }.firstOrNull { Files.isRegularFile(it) }
    }

    private fun service(): ArchiveService? {
        val bin = engineBinary() ?: return null
        return ArchiveService { bin }
    }

    private fun createSample(root: Path): List<Path> {
        val dir = root.resolve("样本目录")
        dir.createDirectories()
        dir.resolve("说明.txt").writeText("361Zip 是一个开源、纯净的压缩软件。\nHello 361Zip!\n")
        dir.resolve("sub").createDirectories()
        dir.resolve("sub").resolve("notes.md").writeText("# 361Zip\n\n- 7-Zip 内核\n- Compose Desktop\n")
        dir.resolve("sub").resolve("data.bin").also { Files.write(it, ByteArray(4096) { i -> (i % 251).toByte() }) }
        return listOf(dir)
    }

    @Test
    fun roundTripZipAnd7z() {
        val svc = service() ?: return
        val tmp = Files.createTempDirectory("361zip-test-")
        try {
            val sources = createSample(tmp)
            val zip = tmp.resolve("out.zip")
            svc.compress(zip, sources, CompressionOptions(ArchiveFormat.ZIP, CompressionLevel.NORMAL))
            val listing = svc.list(zip)
            assertTrue(listing.entries.isNotEmpty())
            assertTrue(listing.entries.any { it.path.endsWith("说明.txt") && !it.isDirectory })
            assertTrue(listing.entries.any { it.isDirectory })

            val (dest, _) = svc.extractSmart(zip)
            assertEquals("out", dest.fileName.toString())
            val text = Files.readString(dest.resolve("说明.txt"))
            assertTrue(text.contains("Hello 361Zip"))
            assertTrue(Files.exists(dest.resolve("sub").resolve("data.bin")))

            val seven = tmp.resolve("out.7z")
            svc.compress(seven, sources, CompressionOptions(ArchiveFormat.SEVEN_ZIP, CompressionLevel.FAST))
            val listing7 = svc.list(seven)
            assertTrue(listing7.entries.any { it.path.endsWith("sub/notes.md") })
            val testRes = svc.test(seven)
            assertTrue(testRes.ok)
        } finally {
            tmp.toFile().deleteRecursively()
        }
    }

    @Test
    fun encrypted7zRequiresPassword() {
        val svc = service() ?: return
        val tmp = Files.createTempDirectory("361zip-test-enc-")
        try {
            val sources = createSample(tmp)
            val enc = tmp.resolve("secret.7z")
            svc.compress(
                enc, sources,
                CompressionOptions(ArchiveFormat.SEVEN_ZIP, CompressionLevel.NORMAL, password = "Secret123", encryptNames = true)
            )
            val noPw = assertFailsWith<ArchiveException> { svc.list(enc) }
            assertTrue(noPw.passwordRequired, "没有密码时应提示需要密码: ${noPw.message}")
            val wrong = assertFailsWith<ArchiveException> { svc.list(enc, "bad-password") }
            assertTrue(wrong.passwordRequired)
            val listing = svc.list(enc, "Secret123")
            val note = listing.entries.first { it.path.endsWith("notes.md") && !it.isDirectory }
            assertTrue(note.encrypted)
            val bytes = svc.extractEntryBytes(enc, note, "Secret123")
            assertTrue(String(bytes).contains("Compose Desktop"))
            val wrongBytes = assertFailsWith<ArchiveException> { svc.extractEntryBytes(enc, note, "nope") }
            assertTrue(wrongBytes.passwordRequired)

            val out = tmp.resolve("out-enc")
            val res = svc.extract(enc, out, overwrite = true, password = "Secret123")
            assertTrue(res.ok)
            assertTrue(Files.exists(out.resolve("样本目录").resolve("说明.txt")))
        } finally {
            tmp.toFile().deleteRecursively()
        }
    }

    @Test
    fun encryptedZipUsesAes() {
        val svc = service() ?: return
        val tmp = Files.createTempDirectory("361zip-test-zipenc-")
        try {
            val sources = createSample(tmp)
            val enc = tmp.resolve("secret.zip")
            svc.compress(
                enc, sources,
                CompressionOptions(ArchiveFormat.ZIP, CompressionLevel.STORE, password = "ZipPass!42")
            )
            val listing = svc.list(enc, "ZipPass!42")
            assertTrue(listing.entries.isNotEmpty())
            assertTrue(listing.entries.any { it.encrypted })
            assertFailsWith<ArchiveException> { svc.extract(enc, tmp.resolve("out-nopw"), true, null) }
            val raw = String(Files.readAllBytes(enc), Charsets.ISO_8859_1)
            // 7-Zip with -mem=AES256 marks entries with the AES extra field (0x9901)
            assertTrue(raw.contains("AE"), "ZIP 应使用 AES 加密")
            svc.extract(enc, tmp.resolve("out"), true, "ZipPass!42")
            assertTrue(Files.exists(tmp.resolve("out").resolve("样本目录").resolve("说明.txt")))
        } finally {
            tmp.toFile().deleteRecursively()
        }
    }

    @Test
    fun deleteEntriesWorks() {
        val svc = service() ?: return
        val tmp = Files.createTempDirectory("361zip-test-del-")
        try {
            val sources = createSample(tmp)
            val archive = tmp.resolve("mod.7z")
            svc.compress(archive, sources, CompressionOptions(ArchiveFormat.SEVEN_ZIP, CompressionLevel.FAST))
            val listing = svc.list(archive)
            val root = listing.entries.first { it.path == "样本目录" }
            val sub = listing.entries.first { it.path == "样本目录/sub" }
            svc.deleteEntries(archive, listOf(sub))
            val after = svc.list(archive)
            assertFalse(after.entries.any { it.path == "样本目录/sub" || it.path.startsWith("样本目录/sub/") })
            assertTrue(after.entries.any { it.path.endsWith("说明.txt") })
            svc.deleteEntries(archive, listOf(root))
            val after2 = svc.list(archive)
            assertTrue(after2.entries.isEmpty(), "删除根目录后应为空: ${after2.entries.map { it.path }}")
        } finally {
            tmp.toFile().deleteRecursively()
        }
    }

    @Test
    fun addingFilesToExistingArchive() {
        val svc = service() ?: return
        val tmp = Files.createTempDirectory("361zip-test-add-")
        try {
            val archive = tmp.resolve("bundle.zip")
            val first = tmp.resolve("first.txt").also { it.writeText("first") }
            val dir = tmp.resolve("extra").also { it.createDirectories() }
            val second = dir.resolve("second.txt").also { it.writeText("second") }
            svc.compress(archive, listOf(first), CompressionOptions(ArchiveFormat.ZIP, CompressionLevel.FAST))
            svc.compress(
                archive, listOf(second),
                CompressionOptions(ArchiveFormat.ZIP, CompressionLevel.FAST),
                replaceExisting = false
            )
            val listing = svc.list(archive)
            assertTrue(listing.entries.any { it.path == "first.txt" })
            assertTrue(listing.entries.any { it.path == "second.txt" })
        } finally {
            tmp.toFile().deleteRecursively()
        }
    }

    @Test
    fun safetyCheckBlocksZipSlipAndBombs() {
        val svc = service() ?: return
        val entries = listOf(
            ArchiveEntry("../../evil.exe", "../../evil.exe", false, 100, 50, null, "", false, null, null),
            ArchiveEntry("/etc/passwd", "/etc/passwd", false, 100, 50, null, "", false, null, null),
            ArchiveEntry("C:/Windows/system32/x.dll", "C:/Windows/system32/x.dll", false, 100, 50, null, "", false, null, null),
            ArchiveEntry("ok/file.txt", "ok/file.txt", false, 10, 10, null, "", false, null, null)
        )
        val report: SafetyReport = svc.inspectSafety(entries)
        assertTrue(report.hasFatal)

        val huge = listOf(
            ArchiveEntry("huge.bin", "huge.bin", false, 100L * 1024 * 1024 * 1024, 1024, null, "", false, null, null)
        )
        val bomb = svc.inspectSafety(huge)
        assertFalse(bomb.hasFatal)
        assertTrue(bomb.warnings.isNotEmpty())

        val clean = svc.inspectSafety(listOf(ArchiveEntry("a/b.txt", "a/b.txt", false, 5, 5, null, "", false, null, null)))
        assertTrue(clean.issues.isEmpty())
    }

    @Test
    fun formatsAndSettingsSmokeTest() {
        assertEquals("1 KB", Formats.formatSize(1024))
        assertEquals("1.5 MB", Formats.formatSize(1024L * 1024 * 3 / 2))
        assertTrue(Formats.isArchiveName("a.tar.gz"))
        assertTrue(Formats.isArchiveName("x.7z"))
        assertFalse(Formats.isArchiveName("readme.txt"))
        assertEquals("photos", Formats.stripArchiveExtension("photos.tar.gz"))
        assertEquals(FileKindValues.ARCHIVE, Formats.kindOf("a.zip", false))
        val s = AppSettings(recent = listOf("/a/b.zip"))
        assertNotNull(s)
    }

    private object FileKindValues {
        val ARCHIVE = com.looomix.zip361.core.FileKind.ARCHIVE
    }

    @Test
    fun settingsStoreFallbackWorks() {
        val store = SettingsStore()
        val original = store.load()
        val updated = original.copy(customEngine = "/tmp/example-7zz", openAfterExtract = true, confirmDelete = false)
        store.save(updated)
        val loaded = store.load()
        assertEquals("/tmp/example-7zz", loaded.customEngine)
        assertTrue(loaded.openAfterExtract)
        assertFalse(loaded.confirmDelete)
        store.save(original.copy(recent = original.recent))
        store.save(original)
    }
    @Test
    fun mixedFoldersCompressToArchiveRoot() {
        val svc = service() ?: return
        val tmp = Files.createTempDirectory("361zip-test-mixed-")
        try {
            val dirA = tmp.resolve("folderA").also { it.createDirectories() }
            val dirB = tmp.resolve("folderB").also { it.createDirectories() }
            val a = dirA.resolve("a.txt").also { it.writeText("alpha") }
            val b = dirB.resolve("b.txt").also { it.writeText("beta") }
            val zip = tmp.resolve("mixed.zip")
            svc.compress(zip, listOf(a, b), CompressionOptions(ArchiveFormat.ZIP, CompressionLevel.FAST))
            val names = svc.list(zip).entries.map { it.path.replace('\\', '/') }
            assertTrue(names.contains("a.txt"), "跨目录压缩应保留自身文件名: $names")
            assertTrue(names.contains("b.txt"), "跨目录压缩应保留自身文件名: $names")
            assertFalse(names.any { it.startsWith("folderA/") || it.startsWith("folderB/") }, "不应带上级目录: $names")

            // Appending another item from a third directory must keep existing entries intact.
            val dirC = tmp.resolve("folderC").also { it.createDirectories() }
            val c = dirC.resolve("c.txt").also { it.writeText("gamma") }
            svc.compress(zip, listOf(c), CompressionOptions(ArchiveFormat.ZIP, CompressionLevel.FAST), replaceExisting = false)
            val namesAfter = svc.list(zip).entries.map { it.path.replace('\\', '/') }
            assertTrue(namesAfter.containsAll(listOf("a.txt", "b.txt", "c.txt")), "追加后条目应完整: $namesAfter")

            // Mixed folders with encryption enabled.
            val enc = tmp.resolve("mixed.7z")
            svc.compress(
                enc, listOf(a, b),
                CompressionOptions(ArchiveFormat.SEVEN_ZIP, CompressionLevel.FAST, password = "MixPass!9", encryptNames = true)
            )
            assertFailsWith<ArchiveException> { svc.list(enc) }
            val encNames = svc.list(enc, "MixPass!9").entries.map { it.path.replace('\\', '/') }
            assertTrue(encNames.contains("a.txt") && encNames.contains("b.txt"), "加密跨目录包条目异常: $encNames")
        } finally {
            tmp.toFile().deleteRecursively()
        }
    }

    @Test
    fun failedExtractKeepsDestinationIntactAndCleansStaging() {
        val svc = service() ?: return
        val tmp = Files.createTempDirectory("361zip-test-clean-")
        try {
            val sample = createSample(tmp)
            val enc = tmp.resolve("secret.7z")
            svc.compress(
                enc, sample,
                CompressionOptions(ArchiveFormat.SEVEN_ZIP, CompressionLevel.FAST, password = "RightPass7", encryptNames = true)
            )
            val dest = tmp.resolve("dest").also { it.createDirectories() }
            val keep = dest.resolve("keep.txt").also { it.writeText("untouched") }
            assertFailsWith<ArchiveException> { svc.extract(enc, dest, overwrite = true, password = "wrong-pass") }
            assertEquals("untouched", Files.readString(keep), "失败后目标目录不应被改动")
            val leftovers = Files.list(tmp).use { st -> st.map { it.fileName.toString() }.toList() }
            assertFalse(leftovers.any { it.startsWith(".361zip-tmp-") }, "失败后应清理暂存目录: $leftovers")
        } finally {
            tmp.toFile().deleteRecursively()
        }
    }

    @Test
    fun extractEntryStreamsToDiskAndLeavesNoTempFile() {
        val svc = service() ?: return
        val tmp = Files.createTempDirectory("361zip-test-stream-")
        try {
            val sample = createSample(tmp)
            val zip = tmp.resolve("stream.zip")
            svc.compress(zip, sample, CompressionOptions(ArchiveFormat.ZIP, CompressionLevel.NORMAL))
            val entry = svc.list(zip).entries.first { it.path.endsWith("notes.md") && !it.isDirectory }
            val outDir = tmp.resolve("single").also { it.createDirectories() }
            val target = outDir.resolve("notes.md")
            val res = svc.extractEntryToFile(zip, entry, target)
            assertTrue(res.ok)
            assertTrue(Files.readString(target).contains("Compose Desktop"))
            val files = Files.list(outDir).use { st -> st.map { it.fileName.toString() }.toList() }
            assertFalse(files.any { it.startsWith(".361zip-file-tmp-") }, "提取后不应遗留临时文件: $files")
        } finally {
            tmp.toFile().deleteRecursively()
        }
    }

    @Test
    fun volumeCompressReplacesOldVolumes() {
        val svc = service() ?: return
        val tmp = Files.createTempDirectory("361zip-test-vol-")
        try {
            val dir = tmp.resolve("payload").also { it.createDirectories() }
            val big = dir.resolve("big.bin")
            Files.write(big, ByteArray(2_400_000) { i -> ((i * 31) % 251).toByte() })
            val out = tmp.resolve("split.7z")
            svc.compress(out, listOf(big), CompressionOptions(ArchiveFormat.SEVEN_ZIP, CompressionLevel.STORE, volumeSizeMb = 1))
            fun parts() = Files.list(tmp).use { st ->
                st.map { it.fileName.toString() }.filter { it.matches(Regex("split\\.7z\\.\\d{3}")) }.sorted().toList()
            }
            val firstParts = parts()
            assertTrue(firstParts.size >= 2, "应生成多个分卷: $firstParts")
            assertTrue(firstParts.any { it == "split.7z.001" })

            val smallDir = tmp.resolve("small").also { it.createDirectories() }
            val small = smallDir.resolve("small.txt").also { it.writeText("tiny") }
            svc.compress(out, listOf(small), CompressionOptions(ArchiveFormat.SEVEN_ZIP, CompressionLevel.STORE, volumeSizeMb = 1))
            val secondParts = parts()
            assertEquals(listOf("split.7z.001"), secondParts, "覆盖分卷时应清理旧的多余分卷: $secondParts")
            assertTrue(svc.list(tmp.resolve("split.7z.001")).entries.any { it.path == "small.txt" })
        } finally {
            tmp.toFile().deleteRecursively()
        }
    }

    @Test
    fun mixedFoldersWithVolumesRejectedSafely() {
        val svc = service() ?: return
        val tmp = Files.createTempDirectory("361zip-test-mixvol-")
        try {
            val a = tmp.resolve("a").also { it.createDirectories() }.resolve("a.bin")
            val b = tmp.resolve("b").also { it.createDirectories() }.resolve("b.bin")
            Files.write(a, ByteArray(900_000) { i -> (i % 251).toByte() })
            Files.write(b, ByteArray(900_000) { i -> ((i + 7) % 251).toByte() })
            val out = tmp.resolve("mixvol.7z")
            val ex = assertFailsWith<ArchiveException> {
                svc.compress(out, listOf(a, b), CompressionOptions(ArchiveFormat.SEVEN_ZIP, CompressionLevel.STORE, volumeSizeMb = 1))
            }
            assertTrue(ex.message.orEmpty().contains("分卷"), "应给出清晰的分卷限制提示: ${ex.message}")
            val leftovers = Files.list(tmp).use { st ->
                st.map { it.fileName.toString() }.filter { it.startsWith("mixvol") || it.startsWith(".361zip-") }.toList()
            }
            assertTrue(leftovers.isEmpty(), "被拒绝的分卷压缩不应留下半成品: $leftovers")
        } finally {
            tmp.toFile().deleteRecursively()
        }
    }

}