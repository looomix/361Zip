package com.looomix.zip361.core

import java.nio.file.Path

enum class ThemeMode(val label: String) {
    LIGHT("浅色"),
    DARK("深色")
}

enum class ArchiveFormat(val label: String, val ext: String) {
    ZIP("ZIP", "zip"),
    SEVEN_ZIP("7Z", "7z")
}

enum class CompressionLevel(val label: String, val mx: Int, val hint: String) {
    STORE("存储", 0, "仅打包，不压缩"),
    FAST("快速", 1, "速度快，体积一般"),
    NORMAL("标准", 5, "速度与压缩率均衡"),
    MAXIMUM("极限", 9, "体积最小，耗时较长")
}

data class ArchiveEntry(
    val path: String,
    val rawPath: String,
    val isDirectory: Boolean,
    val size: Long,
    val packedSize: Long?,
    val modifiedMillis: Long?,
    val attributes: String,
    val encrypted: Boolean,
    val crc: String?,
    val method: String?
)

data class ArchiveListing(
    val archive: Path,
    val entries: List<ArchiveEntry>,
    val formatLabel: String
) {
    val totalSize: Long get() = entries.sumOf { it.size }
    val totalPacked: Long get() = entries.sumOf { it.packedSize ?: 0L }
    val fileCount: Int get() = entries.count { !it.isDirectory }
    val folderCount: Int get() = entries.count { it.isDirectory }
    val encryptedCount: Int get() = entries.count { it.encrypted }
}

data class EngineStatus(
    val available: Boolean,
    val binary: Path?,
    val version: String?,
    val source: String,
    val message: String
)

data class SafetyIssue(val fatal: Boolean, val title: String, val detail: String)

data class SafetyReport(val issues: List<SafetyIssue>) {
    val hasFatal: Boolean get() = issues.any { it.fatal }
    val warnings: List<SafetyIssue> get() = issues.filter { !it.fatal }
    val fatals: List<SafetyIssue> get() = issues.filter { it.fatal }
}

data class CompressionOptions(
    val format: ArchiveFormat,
    val level: CompressionLevel,
    val password: String? = null,
    val encryptNames: Boolean = false,
    val volumeSizeMb: Int? = null
)

data class TaskProgress(val percent: Int, val message: String)

data class RunResult(
    val exitCode: Int,
    val output: String,
    val cancelled: Boolean
) {
    val ok: Boolean get() = !cancelled && (exitCode == 0 || exitCode == 1)
}

data class CaptureResult(
    val exitCode: Int,
    val bytes: ByteArray,
    val cancelled: Boolean = false
) {
    val ok: Boolean get() = !cancelled && (exitCode == 0 || exitCode == 1)
}

class ArchiveException(
    message: String,
    val passwordRequired: Boolean = false,
    val output: String = ""
) : Exception(message)

data class AppSettings(
    val theme: ThemeMode = ThemeMode.LIGHT,
    val defaultFormat: ArchiveFormat = ArchiveFormat.ZIP,
    val defaultLevel: CompressionLevel = CompressionLevel.NORMAL,
    val customEngine: String = "",
    val openAfterExtract: Boolean = false,
    val confirmDelete: Boolean = true,
    val recent: List<String> = emptyList(),
    val windowWidth: Int = 1260,
    val windowHeight: Int = 820,
    val windowX: Int? = null,
    val windowY: Int? = null,
    val windowMaximized: Boolean = false,
    val colSizeWidth: Int = 96,
    val colPackedWidth: Int = 96,
    val colTypeWidth: Int = 126,
    val colDateWidth: Int = 142
)

sealed interface Location {
    data class Fs(val dir: Path) : Location
    data class Archive(val archive: Path, val innerDir: String = "") : Location
}

enum class SortField(val label: String) {
    NAME("名称"),
    SIZE("大小"),
    TYPE("类型"),
    DATE("修改时间")
}

data class SortSpec(val field: SortField = SortField.NAME, val ascending: Boolean = true)

enum class FileKind(val label: String) {
    FOLDER("文件夹"),
    ARCHIVE("压缩包"),
    IMAGE("图片"),
    VIDEO("视频"),
    AUDIO("音频"),
    DOCUMENT("文档"),
    CODE("代码"),
    EXECUTABLE("程序"),
    DISK("磁盘"),
    GENERIC("文件")
}

data class UiItem(
    val key: String,
    val name: String,
    val isDirectory: Boolean,
    val size: Long,
    val packedSize: Long?,
    val modified: Long?,
    val typeLabel: String,
    val kind: FileKind,
    val isArchive: Boolean,
    val fsPath: Path? = null,
    val entry: ArchiveEntry? = null,
    val childCount: Int? = null
)