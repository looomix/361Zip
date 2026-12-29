package com.looomix.zip361

import com.looomix.zip361.core.AppSettings
import com.looomix.zip361.core.Formats
import com.looomix.zip361.core.Platform
import com.looomix.zip361.core.SettingsStore
import com.looomix.zip361.core.SevenZipEngine
import com.looomix.zip361.core.SevenZipRunner
import java.nio.file.Files
import java.nio.file.Paths
import kotlin.io.path.createDirectories
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReviewFixTest {

    @Test
    fun plainVolumeNamesGetStableLabels() {
        assertEquals("分卷 压缩包", Formats.typeLabel("backup.001", false))
        assertEquals("分卷", Formats.formatLabelForArchive(Paths.get("backup.001")))
        assertEquals("7Z 压缩包", Formats.typeLabel("backup.7z.001", false))
        assertEquals("7Z", Formats.formatLabelForArchive(Paths.get("backup.7z.001")))
    }

    @Test
    fun settingsStorePreservesFullColumnWidthRange() {
        val tmp = Files.createTempDirectory("361zip-review-settings-")
        try {
            val file = tmp.resolve("settings.properties")
            val store = SettingsStore(file, allowLegacyMigration = false)
            assertTrue(
                store.save(
                    AppSettings(
                        colSizeWidth = 250,
                        colPackedWidth = 72,
                        colTypeWidth = 260,
                        colDateWidth = 180
                    )
                )
            )
            val loaded = SettingsStore(file, allowLegacyMigration = false).load()
            assertEquals(250, loaded.colSizeWidth)
            assertEquals(72, loaded.colPackedWidth)
            assertEquals(260, loaded.colTypeWidth)
            assertEquals(180, loaded.colDateWidth)
        } finally {
            tmp.toFile().deleteRecursively()
        }
    }

    @Test
    fun probeVersionDrainsOutputLargerThanCaptureBuffer() {
        if (Platform.isWindows) return
        val tmp = Files.createTempDirectory("361zip-review-probe-")
        try {
            val script = tmp.resolve("fake-7z")
            script.writeText(
                """
                #!/bin/sh
                i=0
                while [ ${'$'}i -lt 1200 ]; do
                  echo "noise line 0123456789 abcdefghijklmnopqrstuvwxyz"
                  i=${'$'}((i + 1))
                done
                echo "7-Zip (x64) 26.06 : Copyright (c) 1999-2026 Igor Pavlov"
                """.trimIndent() + "\n"
            )
            assertTrue(script.toFile().setExecutable(true))
            assertEquals("26.06", SevenZipEngine.probeVersion(script))
        } finally {
            tmp.toFile().deleteRecursively()
        }
    }

    @Test
    fun extractToFileReportsWriteFailureEvenWhenChildExitsZero() {
        if (Platform.isWindows) return
        val tmp = Files.createTempDirectory("361zip-review-write-")
        try {
            val script = tmp.resolve("fake-7z")
            script.writeText("#!/bin/sh\necho payload\n")
            assertTrue(script.toFile().setExecutable(true))
            // A directory cannot be opened as a target output stream, so the copy step fails
            // while the child process still exits with code 0.
            val target = tmp.resolve("target-dir").createDirectories()
            val res = SevenZipRunner(script).extractToFile(emptyList(), target)
            assertFalse(res.ok, "写入目标文件失败时绝不能报告成功")
            assertEquals(255, res.exitCode)
        } finally {
            tmp.toFile().deleteRecursively()
        }
    }
}