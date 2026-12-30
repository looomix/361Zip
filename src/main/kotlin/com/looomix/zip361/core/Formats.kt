package com.looomix.zip361.core

import java.nio.file.Path
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Formats {

    private val sizeFormat = DecimalFormat("0.#")
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
    private val volumeSuffix = Regex(""".\.\d{3,}$""")

    /** For multi-volume names such as "backup.7z.001", returns "backup.7z"; others are unchanged. */
    private fun withoutVolumeSuffix(name: String): String {
        if (!volumeSuffix.containsMatchIn(name.lowercase(Locale.ROOT))) return name
        val dot = name.lastIndexOf('.')
        return if (dot > 0) name.substring(0, dot) else name
    }

    private val archiveExtensions = setOf(
        "zip", "7z", "rar", "tar", "gz", "tgz", "bz2", "tbz2", "xz", "txz", "zst", "lz4", "lz",
        "iso", "cab", "wim", "swm", "arj", "lzh", "lha", "ace", "jar", "war", "apk", "ipa", "xar",
        "cpio", "rpm", "deb", "dmg", "sqlite", "001", "pea", "alz", "egg", "z", "zz"
    )

    private val imageExtensions = setOf("png", "jpg", "jpeg", "gif", "bmp", "webp", "ico", "tif", "tiff", "svg", "heic", "avif")
    private val videoExtensions = setOf("mp4", "mkv", "avi", "mov", "wmv", "flv", "webm", "m4v", "ts", "3gp", "rmvb")
    private val audioExtensions = setOf("mp3", "flac", "wav", "aac", "ogg", "m4a", "wma", "ape", "opus", "mid")
    private val documentExtensions = setOf("doc", "docx", "xls", "xlsx", "ppt", "pptx", "pdf", "txt", "md", "rtf", "odt", "ods", "csv", "epub", "mobi")
    private val codeExtensions = setOf("kt", "kts", "java", "py", "go", "rs", "c", "cpp", "h", "hpp", "js", "ts", "tsx", "jsx", "html", "css", "json", "xml", "yml", "yaml", "toml", "gradle", "sh", "bat", "ps1", "sql", "properties", "ini")
    private val executableExtensions = setOf("exe", "msi", "dll", "com", "scr", "appimage", "run", "bin", "pkg")

    fun formatSize(bytes: Long): String {
        if (bytes < 0) return "—"
        if (bytes < 1024) return "$bytes B"
        val units = arrayOf("KB", "MB", "GB", "TB", "PB")
        var value = bytes.toDouble() / 1024.0
        var index = 0
        while (value >= 1024.0 && index < units.lastIndex) {
            value /= 1024.0
            index++
        }
        return synchronized(sizeFormat) { sizeFormat.format(value) } + " " + units[index]
    }

    fun formatDate(millis: Long?): String {
        if (millis == null || millis <= 0) return "—"
        return synchronized(dateFormat) { dateFormat.format(Date(millis)) }
    }

    fun extensionOf(name: String): String {
        val clean = name.trimEnd('/')
        val lastDot = clean.lastIndexOf('.')
        return if (lastDot > 0 && lastDot < clean.length - 1) clean.substring(lastDot + 1).lowercase(Locale.ROOT) else ""
    }

    fun isArchiveName(name: String): Boolean {
        val lower = name.lowercase(Locale.ROOT)
        if (lower.endsWith(".tar.gz") || lower.endsWith(".tar.bz2") || lower.endsWith(".tar.xz") || lower.endsWith(".tar.zst")) return true
        return extensionOf(lower) in archiveExtensions
    }

    fun kindOf(name: String, isDirectory: Boolean): FileKind {
        if (isDirectory) return FileKind.FOLDER
        if (isArchiveName(name)) return FileKind.ARCHIVE
        val ext = extensionOf(name)
        return when (ext) {
            in imageExtensions -> FileKind.IMAGE
            in videoExtensions -> FileKind.VIDEO
            in audioExtensions -> FileKind.AUDIO
            in codeExtensions -> FileKind.CODE
            in documentExtensions -> FileKind.DOCUMENT
            in executableExtensions -> FileKind.EXECUTABLE
            else -> FileKind.GENERIC
        }
    }

    fun typeLabel(name: String, isDirectory: Boolean): String {
        if (isDirectory) return "文件夹"
        if (isArchiveName(name)) {
            val base = withoutVolumeSuffix(name)
            val lower = base.lowercase(Locale.ROOT)
            return when {
                lower.endsWith(".tar.gz") -> "TAR.GZ 压缩包"
                lower.endsWith(".tar.bz2") -> "TAR.BZ2 压缩包"
                lower.endsWith(".tar.xz") -> "TAR.XZ 压缩包"
                lower.endsWith(".tar.zst") -> "TAR.ZST 压缩包"
                else -> extensionOf(base).uppercase(Locale.ROOT).ifBlank { "分卷" } + " 压缩包"
            }
        }
        val ext = extensionOf(name)
        if (ext.isBlank()) return "文件"
        return ext.uppercase(Locale.ROOT) + " 文件"
    }

    fun formatLabelForArchive(path: Path): String {
        val raw = path.fileName?.toString() ?: return "压缩包"
        val name = withoutVolumeSuffix(raw).lowercase(Locale.ROOT)
        return when {
            name.endsWith(".tar.gz") -> "TAR.GZ"
            name.endsWith(".tar.bz2") -> "TAR.BZ2"
            name.endsWith(".tar.xz") -> "TAR.XZ"
            name.endsWith(".tar.zst") -> "TAR.ZST"
            else -> extensionOf(name).uppercase(Locale.ROOT).ifBlank { "分卷" }
        }
    }

    fun stripArchiveExtension(name: String): String {
        val base = withoutVolumeSuffix(name)
        val lower = base.lowercase(Locale.ROOT)
        val doubles = listOf(".tar.gz", ".tar.bz2", ".tar.xz", ".tar.zst")
        for (d in doubles) if (lower.endsWith(d)) return base.dropLast(d.length)
        val dot = base.lastIndexOf('.')
        return if (dot > 0) base.substring(0, dot) else base
    }

    fun compressRatio(original: Long, packed: Long): String {
        if (original <= 0) return "—"
        val saved = ((original - packed).toDouble() / original.toDouble() * 100.0).coerceIn(0.0, 100.0)
        return synchronized(sizeFormat) { sizeFormat.format(saved) } + "%"
    }

    fun naturalCompare(a: String, b: String): Int {
        if (a.equals(b, ignoreCase = true)) return a.compareTo(b)
        var i = 0
        var j = 0
        while (i < a.length && j < b.length) {
            val ca = a[i]
            val cb = b[j]
            if (ca.isDigit() && cb.isDigit()) {
                var si = i
                while (si < a.length && a[si].isDigit()) si++
                var sj = j
                while (sj < b.length && b[sj].isDigit()) sj++
                val na = a.substring(i, si).trimStart('0')
                val nb = b.substring(j, sj).trimStart('0')
                if (na.length != nb.length) return na.length.compareTo(nb.length)
                val cmp = na.compareTo(nb)
                if (cmp != 0) return cmp
                i = si
                j = sj
            } else {
                val cmp = ca.lowercaseChar().compareTo(cb.lowercaseChar())
                if (cmp != 0) return cmp
                i++
                j++
            }
        }
        return (a.length - i).compareTo(b.length - j)
    }
}