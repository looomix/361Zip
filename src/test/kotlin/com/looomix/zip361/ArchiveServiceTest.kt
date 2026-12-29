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
            val leftovers = Files.list(tmp).use { st -> st.map { it.fileName.toString() }.filter { it.startsWith(".361zip-") }.toList() }
            assertFalse(leftovers.isNotEmpty(), "成功的压缩/解压流程不应遗留暂存文件: $leftovers")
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
        assertEquals("backup", Formats.stripArchiveExtension("backup.7z.001"))
        assertEquals("7Z 压缩包", Formats.typeLabel("backup.7z.001", false))
        assertEquals("7Z", Formats.formatLabelForArchive(Paths.get("backup.7z.001")))
        assertEquals(FileKindValues.ARCHIVE, Formats.kindOf("a.zip", false))
        val s = AppSettings(recent = listOf("/a/b.zip"))
        assertNotNull(s)
    }

    private object FileKindValues {
        val ARCHIVE = com.looomix.zip361.core.FileKind.ARCHIVE
    }

    @Test
    fun settingsStoreFallbackWorks() {
        val tmp = Files.createTempDirectory("361zip-test-settings-")
        try {
            val file = tmp.resolve("settings.properties")
            val store = SettingsStore(file, allowLegacyMigration = false)
            val original = store.load()
            val updated = original.copy(customEngine = "/tmp/example-7zz", openAfterExtract = true, confirmDelete = false)
            assertTrue(store.save(updated), "设置应能写入临时目录")
            val loaded = store.load()
            assertEquals("/tmp/example-7zz", loaded.customEngine)
            assertTrue(loaded.openAfterExtract)
            assertFalse(loaded.confirmDelete)
            assertEquals(null, store.lastNotice)

            // A damaged settings file must be backed up and fall back to defaults with a notice.
            file.writeText("theme=NOT_A_THEME\n")
            val recovered = store.load()
            assertEquals(AppSettings().theme, recovered.theme)
            assertNotNull(store.lastNotice)
            val backups = Files.list(tmp).use { st -> st.map { it.fileName.toString() }.filter { it.startsWith("settings.properties.corrupt-") }.toList() }
            assertTrue(backups.isNotEmpty(), "损坏的设置文件应被备份: $backups")
        } finally {
            tmp.toFile().deleteRecursively()
        }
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

    @Test
    fun mixedFoldersWithDuplicateNamesRejectedSafely() {
        val svc = service() ?: return
        val tmp = Files.createTempDirectory("361zip-test-dupname-")
        try {
            val a = tmp.resolve("folderA").also { it.createDirectories() }.resolve("same.txt").also { it.writeText("alpha") }
            val b = tmp.resolve("folderB").also { it.createDirectories() }.resolve("same.txt").also { it.writeText("beta") }
            val zip = tmp.resolve("dup.zip")
            val ex = assertFailsWith<ArchiveException> {
                svc.compress(zip, listOf(a, b), CompressionOptions(ArchiveFormat.ZIP, CompressionLevel.FAST))
            }
            assertTrue(ex.message.orEmpty().contains("同名"), "应提示同名冲突: ${ex.message}")
            assertFalse(Files.exists(zip), "被拒绝的压缩不应产生输出文件")
            val leftovers = Files.list(tmp).use { st -> st.map { it.fileName.toString() }.filter { it.startsWith(".361zip-") }.toList() }
            assertTrue(leftovers.isEmpty(), "不应留下临时文件: $leftovers")
        } finally {
            tmp.toFile().deleteRecursively()
        }
    }

    @Test
    fun outputInsideSourceOrEqualToSourceRejected() {
        val svc = service() ?: return
        val tmp = Files.createTempDirectory("361zip-test-outcheck-")
        try {
            val dir = tmp.resolve("payload").also { it.createDirectories() }
            val data = dir.resolve("data.txt").also { it.writeText("hello") }
            val inside = dir.resolve("out.zip")
            val ex1 = assertFailsWith<ArchiveException> {
                svc.compress(inside, listOf(dir), CompressionOptions(ArchiveFormat.ZIP, CompressionLevel.FAST))
            }
            assertTrue(ex1.message.orEmpty().contains("内部"), "输出在源文件夹内部应被拒绝: ${ex1.message}")
            assertFalse(Files.exists(inside))

            val source = tmp.resolve("same.txt").also { it.writeText("keep me") }
            val ex2 = assertFailsWith<ArchiveException> {
                svc.compress(source, listOf(source), CompressionOptions(ArchiveFormat.ZIP, CompressionLevel.FAST))
            }
            assertTrue(ex2.message.orEmpty().contains("相同"), "输出与源文件相同应被拒绝: ${ex2.message}")
            assertEquals("keep me", Files.readString(source))
        } finally {
            tmp.toFile().deleteRecursively()
        }
    }

    @Test
    fun overwriteTypeConflictKeepsDestinationIntact() {
        val svc = service() ?: return
        val tmp = Files.createTempDirectory("361zip-test-typeconflict-")
        try {
            val base = tmp.resolve("src").also { it.createDirectories() }
            val file = base.resolve("conflict").also { it.writeText("new file") }
            val zip = tmp.resolve("type.zip")
            svc.compress(zip, listOf(file), CompressionOptions(ArchiveFormat.ZIP, CompressionLevel.FAST))
            val dest = tmp.resolve("dest").also { it.createDirectories() }
            val keepDir = dest.resolve("conflict").also { it.createDirectories() }
            val keep = keepDir.resolve("keep.txt").also { it.writeText("precious") }
            val ex = assertFailsWith<ArchiveException> { svc.extract(zip, dest, overwrite = true) }
            assertTrue(ex.message.orEmpty().contains("类型不同"), "应检测到文件/文件夹类型冲突: ${ex.message}")
            assertTrue(Files.isDirectory(keepDir), "原有文件夹不应被文件覆盖")
            assertEquals("precious", Files.readString(keep), "原有文件内容必须保持不变")
            val leftovers = Files.list(tmp).use { st -> st.map { it.fileName.toString() }.filter { it.startsWith(".361zip-") }.toList() }
            assertTrue(leftovers.isEmpty(), "失败后应清理暂存目录: $leftovers")
        } finally {
            tmp.toFile().deleteRecursively()
        }
    }

    @Test
    fun extractRefusesSymlinkInDestination() {
        val svc = service() ?: return
        val tmp = Files.createTempDirectory("361zip-test-symlink-")
        try {
            val build = tmp.resolve("build").also { it.createDirectories() }
            val folder = build.resolve("link").also { it.createDirectories() }
            folder.resolve("evil.txt").writeText("should stay inside archive")
            val zip = tmp.resolve("sym.zip")
            svc.compress(zip, listOf(folder), CompressionOptions(ArchiveFormat.ZIP, CompressionLevel.FAST))
            val dest = tmp.resolve("dest").also { it.createDirectories() }
            val outside = tmp.resolve("outside").also { it.createDirectories() }
            val link = dest.resolve("link")
            val linked = runCatching { Files.createSymbolicLink(link, outside) }.isSuccess
            if (!linked) return
            val ex = assertFailsWith<ArchiveException> { svc.extract(zip, dest, overwrite = false) }
            assertTrue(ex.message.orEmpty().contains("符号链接"), "应阻止写入符号链接目录: ${ex.message}")
            assertFalse(Files.exists(outside.resolve("evil.txt")), "不应通过符号链接写到目标目录之外")
        } finally {
            tmp.toFile().deleteRecursively()
        }
    }

    @Test
    fun failedDeleteKeepsOriginalArchiveIntact() {
        val svc = service() ?: return
        val tmp = Files.createTempDirectory("361zip-test-delfail-")
        try {
            val sample = createSample(tmp)
            val archive = tmp.resolve("protected.7z")
            svc.compress(
                archive, sample,
                CompressionOptions(ArchiveFormat.SEVEN_ZIP, CompressionLevel.FAST, password = "RightPass7", encryptNames = true)
            )
            val before = Files.readAllBytes(archive)
            val entry = svc.list(archive, "RightPass7").entries.first { !it.isDirectory }
            assertFailsWith<ArchiveException> { svc.deleteEntries(archive, listOf(entry), "wrong-pass") }
            assertTrue(before.contentEquals(Files.readAllBytes(archive)), "失败的删除不应修改原始压缩包")
            val leftovers = Files.list(tmp).use { st -> st.map { it.fileName.toString() }.filter { it.startsWith(".361zip-") }.toList() }
            assertTrue(leftovers.isEmpty(), "失败的删除应清理临时副本: $leftovers")
        } finally {
            tmp.toFile().deleteRecursively()
        }
    }

    @Test
    fun deleteRejectsUnsupportedFormatsSafely() {
        val svc = service() ?: return
        val tmp = Files.createTempDirectory("361zip-test-delformat-")
        try {
            val rar = tmp.resolve("fake.rar").also { Files.write(it, byteArrayOf(1, 2, 3, 4)) }
            val before = Files.readAllBytes(rar)
            val ex = assertFailsWith<ArchiveException> {
                svc.deleteEntries(rar, listOf(ArchiveEntry("a.txt", "a.txt", false, 1, 1, null, "", false, null, null)))
            }
            assertTrue(ex.message.orEmpty().contains("ZIP / 7Z"), "应给出格式限制提示: ${ex.message}")
            assertTrue(before.contentEquals(Files.readAllBytes(rar)))
        } finally {
            tmp.toFile().deleteRecursively()
        }
    }

}