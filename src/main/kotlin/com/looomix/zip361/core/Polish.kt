package com.looomix.zip361.core

import java.nio.file.Files
import java.nio.file.Path
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Locale

/** Cross-platform normalization helpers for recent paths and duplicate detection. */
object PathKeys {
    fun normalize(path: String): String {
        val trimmed = path.trim().trim('"')
        if (trimmed.isEmpty()) return ""
        val windowsLike = Platform.isWindows || Regex("^[A-Za-z]:[\\\\/]").containsMatchIn(trimmed)
        if (windowsLike) {
            return trimmed.lowercase(Locale.ROOT).replace('/', '\\').trimEnd('\\')
        }
        return runCatching {
            Path.of(trimmed).toAbsolutePath().normalize().toString()
        }.getOrDefault(trimmed.replace('/', java.io.File.separatorChar))
    }

    fun dedupeRecent(paths: List<String>, limit: Int = 12): List<String> {
        val seen = LinkedHashSet<String>()
        val result = ArrayList<String>()
        for (raw in paths) {
            val p = raw.trim()
            if (p.isEmpty()) continue
            val key = normalize(p)
            if (key.isBlank() || !seen.add(key)) continue
            result += p
            if (result.size >= limit) break
        }
        return result
    }
}

/** Fast, non-recursive preflight checks. Expensive size estimation stays in the archive engine. */
object PathPreflight {
    const val WINDOWS_MAX_PATH = 240

    fun directoryWritable(dir: Path): String? {
        val abs = dir.toAbsolutePath().normalize()
        if (Files.exists(abs) && !Files.isDirectory(abs)) {
            return "目标路径是一个文件而不是文件夹：$abs"
        }
        val existingAncestor = generateSequence(abs) { it.parent }.firstOrNull { Files.exists(it) }
            ?: return "目标盘符或上级目录不存在：$abs"
        if (!Files.isDirectory(existingAncestor)) {
            return "路径中的上级不是文件夹：$existingAncestor"
        }
        if (!Files.isWritable(existingAncestor)) {
            return "没有写入权限，请更换到用户目录或其他可写位置：$existingAncestor"
        }
        if (Platform.isWindows && abs.toString().length > WINDOWS_MAX_PATH) {
            return "目标路径过长（超过 $WINDOWS_MAX_PATH 个字符），请缩短文件夹名称或选择更浅的目录。"
        }
        val free = runCatching { existingAncestor.toFile().usableSpace }.getOrDefault(0L)
        if (free in 1 until 100L * 1024 * 1024) {
            return "目标磁盘剩余空间不足 100 MB，请清理空间或更换位置。"
        }
        return null
    }

    fun outputWritable(file: Path): String? {
        val abs = file.toAbsolutePath().normalize()
        val parent = abs.parent ?: return "输出路径无效：$abs"
        val dirError = directoryWritable(parent)
        if (dirError != null) return dirError
        if (Files.isDirectory(abs)) return "输出路径已存在且是文件夹：$abs"
        if (Files.exists(abs) && !Files.isWritable(abs)) {
            return "输出文件可能被占用或没有写入权限：$abs"
        }
        return null
    }
}

/** Converts common 7-Zip / filesystem failures into actionable Chinese messages. */
object ErrorAdvice {
    fun humanize(message: String?, output: String = ""): String {
        val raw = (message ?: "").ifBlank { output }
        val text = raw.replace(Regex("\\s+"), " ").trim()
        val lower = (text + "\n" + output).lowercase(Locale.ROOT)
        val advice = when {
            lower.contains("no space left") || lower.contains("disk full") ||
                lower.contains("not enough space") || lower.contains("磁盘空间不足") ->
                "磁盘空间不足。请清理目标磁盘，或更换到剩余空间更大的位置后重试。"

            lower.contains("access is denied") || lower.contains("permission denied") ||
                lower.contains("被另一个程序") || lower.contains("being used by another process") ||
                lower.contains("sharing violation") ->
                "文件可能正被其他程序占用，或当前目录没有写入权限。请关闭已打开的文件、压缩包预览或资源管理器占用后重试。"

            lower.contains("filename too long") || lower.contains("path too long") ||
                lower.contains("路径过长") ->
                "路径过长。请缩短压缩包文件名或解压目标目录层级后重试。"

            lower.contains("cannot find the file") || lower.contains("no such file or directory") ||
                lower.contains("系统找不到指定的文件") ->
                "找不到源文件或目标路径。文件可能已被移动、删除，或位于已断开的移动磁盘上。"

            lower.contains("unsupported archive") || lower.contains("is not archive") ||
                lower.contains("cannot open the file as archive") ->
                "无法识别该压缩格式，或文件已损坏。若为新版 RAR5/加密头或分卷包，请确认分卷完整且使用受支持的格式。"

            lower.contains("wrong password") || lower.contains("password required") ->
                "密码不正确，或压缩包使用了当前内核不支持的加密方式。"

            lower.contains("crc failed") || lower.contains("data error") ||
                lower.contains("headers error") || lower.contains("unexpected end") ->
                "压缩数据校验失败，文件可能已损坏、下载不完整或分卷缺失。请重新下载或补齐所有分卷后再试。"

            lower.contains("missing volume") || lower.contains("can not open the file as archive") &&
                lower.contains(".001") ->
                "分卷不完整。请确认所有分卷位于同一文件夹，且第一个分卷（通常为 .001 或 .part1.rar）存在。"

            else -> null
        }
        val detail = text.take(500)
        val localizedAdvice = advice?.let { I18n.translate(it) }
        return when {
            localizedAdvice != null && detail.isNotEmpty() ->
                "$localizedAdvice\n\n${I18n.translate("详细信息：")}$detail"
            localizedAdvice != null -> localizedAdvice
            else -> detail.ifBlank { I18n.translate("操作失败，但内核未返回更多信息。") }
        }
    }
}

object SearchQuery {
    private val whitespace = Regex("\\s+")

    fun matches(name: String, typeLabel: String, query: String): Boolean {
        val tokens = query.trim().split(whitespace).filter { it.isNotBlank() }
        if (tokens.isEmpty()) return true
        val haystack = "$name $typeLabel".lowercase(Locale.ROOT)
        return tokens.all { haystack.contains(it.lowercase(Locale.ROOT)) }
    }
}

object RelativeTime {
    private val timeFormat = java.time.format.DateTimeFormatter.ofPattern("HH:mm")
    private val yearDateFormat = java.time.format.DateTimeFormatter.ofPattern("yyyy/M/d")
    private val monthDayCache = java.util.concurrent.ConcurrentHashMap<String, java.time.format.DateTimeFormatter>()

    private fun monthDayFormat(language: AppLanguage): java.time.format.DateTimeFormatter {
        val pattern = I18n.translate("M月d日", language)
        val key = language.code + "\u0000" + pattern
        return monthDayCache.computeIfAbsent(key) {
            java.time.format.DateTimeFormatter.ofPattern(pattern, language.locale)
        }
    }

    fun format(millis: Long?, now: Long = System.currentTimeMillis()): String {
        if (millis == null || millis <= 0) return "—"
        val language = I18n.current
        val date = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
        val today = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).toLocalDate()
        val days = ChronoUnit.DAYS.between(date, today)
        val time = timeFormat.format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))
        return when {
            days == 0L -> I18n.translate("今天 $time", language)
            days == 1L -> I18n.translate("昨天 $time", language)
            days in 2..6 -> I18n.translate("${days} 天前", language)
            date.year == today.year -> monthDayFormat(language).format(date)
            else -> yearDateFormat.format(date)
        }
    }

    fun full(millis: Long?): String = Formats.formatDate(millis)
}

object DiagnosticLog {
    private const val MAX_BYTES = 256L * 1024
    private val file: Path by lazy { Platform.appDataDir.resolve("logs").resolve("operations.log") }

    @Synchronized
    fun record(operation: String, success: Boolean, detail: String = "") {
        runCatching {
            Files.createDirectories(file.parent)
            val safe = detail.replace(Regex("(?i)(-p\\s*)[^\\s\"]+"), "$1***")
                .replace(Regex("(?i)(password[=: ]+)[^\\s,;]+"), "$1***")
                .take(4000)
            val stamp = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
                .format(java.time.LocalDateTime.now())
            val line = "[$stamp] ${if (success) "OK" else "FAIL"} $operation" +
                (if (safe.isBlank()) "" else " :: ${safe.replace('\n', ' ')}") + "\n"
            if (Files.exists(file) && Files.size(file) > MAX_BYTES) {
                val old = file.resolveSibling("operations.old.log")
                runCatching { Files.move(file, old, java.nio.file.StandardCopyOption.REPLACE_EXISTING) }
            }
            Files.writeString(
                file,
                line,
                Charsets.UTF_8,
                java.nio.file.StandardOpenOption.CREATE,
                java.nio.file.StandardOpenOption.APPEND
            )
        }
    }

    fun logFile(): Path = file
}
