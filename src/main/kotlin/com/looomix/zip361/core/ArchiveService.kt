package com.looomix.zip361.core

import java.util.Locale
import java.nio.charset.StandardCharsets
import java.nio.file.FileVisitResult
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.SimpleFileVisitor
import java.nio.file.StandardCopyOption
import java.nio.file.StandardOpenOption
import java.nio.file.attribute.BasicFileAttributes
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

/**
 * Keeps track of hidden staging folders/files so leftovers from a crash or forced power-off can be
 * safely removed on the next start. Only paths recorded by this app are ever touched.
 */
object StagingRegistry {
    private val lock = Any()
    private val registryFile: Path by lazy { Platform.appDataDir.resolve("pending-staging.txt") }

    fun register(path: Path) {
        synchronized(lock) {
            runCatching {
                Files.createDirectories(registryFile.parent)
                Files.writeString(
                    registryFile,
                    path.toAbsolutePath().normalize().toString() + "\n",
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND
                )
            }
        }
    }

    fun unregister(path: Path) {
        synchronized(lock) {
            runCatching {
                if (!Files.exists(registryFile)) return
                val norm = path.toAbsolutePath().normalize().toString()
                val lines = Files.readAllLines(registryFile, StandardCharsets.UTF_8)
                if (lines.none { it.trim() == norm }) return
                val remain = lines.filter { it.trim() != norm && it.isNotBlank() }
                if (remain.isEmpty()) Files.deleteIfExists(registryFile)
                else Files.write(registryFile, remain, StandardCharsets.UTF_8)
            }
        }
    }

    fun cleanupStale() {
        synchronized(lock) {
            runCatching {
                if (!Files.exists(registryFile)) return
                val lines = Files.readAllLines(registryFile, StandardCharsets.UTF_8)
                val remaining = ArrayList<String>()
                for (line in lines) {
                    val p = line.trim().takeIf { it.isNotEmpty() } ?: continue
                    val path = runCatching { Paths.get(p) }.getOrNull() ?: continue
                    // Safety: only delete entries that carry our hidden staging prefix.
                    if (path.fileName?.toString()?.startsWith(".361zip-") != true) continue
                    deleteTree(path)
                    // Keep entries that are still locked/in use so the next launch can retry
                    // instead of silently forgetting a leftover staging folder forever.
                    if (Files.exists(path)) remaining.add(p)
                }
                if (remaining.isEmpty()) {
                    Files.deleteIfExists(registryFile)
                } else {
                    Files.write(registryFile, remaining, StandardCharsets.UTF_8)
                }
            }
        }
    }

    fun deleteTree(path: Path) {
        if (!Files.exists(path)) return
        if (Files.isRegularFile(path)) {
            runCatching { Files.deleteIfExists(path) }
            return
        }
        runCatching {
            Files.walkFileTree(path, object : SimpleFileVisitor<Path>() {
                override fun visitFile(file: Path, attrs: BasicFileAttributes): FileVisitResult {
                    runCatching { Files.deleteIfExists(file) }
                    return FileVisitResult.CONTINUE
                }

                override fun postVisitDirectory(dir: Path, exc: java.io.IOException?): FileVisitResult {
                    runCatching { Files.deleteIfExists(dir) }
                    return FileVisitResult.CONTINUE
                }
            })
        }
        runCatching { Files.deleteIfExists(path) }
    }
}

class ArchiveService(private val engineProvider: () -> Path?) {

    @Volatile
    private var currentRunner: SevenZipRunner? = null

    fun cancelCurrent() {
        currentRunner?.cancel()
    }

    private fun newRunner(): SevenZipRunner {
        val bin = engineProvider() ?: throw ArchiveException("未找到 7-Zip 内核，请在「设置」中指定 7z 可执行文件路径。")
        return SevenZipRunner(bin).also { currentRunner = it }
    }

    private fun pwArgs(password: String?): List<String> =
        if (password.isNullOrEmpty()) emptyList() else listOf("-p$password")

    fun list(archive: Path, password: String? = null): ArchiveListing {
        val abs = archive.toAbsolutePath().normalize()
        if (!Files.isRegularFile(abs)) throw ArchiveException("压缩包不存在或不是文件：$abs")
        val runner = newRunner()
        val res = runner.run(
            listOf("l", "-slt", "-ba", "-spd", "-sccUTF-8", "-bd") +
                pwArgs(password) + listOf("--", abs.toString())
        )
        if (res.cancelled) throw ArchiveException("操作已取消")
        if (!res.ok) {
            if (looksLikePasswordError(res.output)) {
                throw ArchiveException(
                    if (password.isNullOrEmpty()) "该压缩包已加密，请输入密码。" else "密码错误，请重新输入。",
                    passwordRequired = true,
                    output = res.output
                )
            }
            throw ArchiveException(cleanError(res.output, "无法打开压缩包"), output = res.output)
        }
        val entries = parseTechnicalListing(res.output)
        return ArchiveListing(abs, entries, Formats.formatLabelForArchive(abs))
    }

    /**
     * Extract to a hidden staging folder first, then merge into the destination. On failure or cancel
     * the destination is left untouched and the partial staging folder is removed.
     */
    fun extract(
        archive: Path,
        destination: Path,
        overwrite: Boolean,
        password: String? = null,
        onProgress: ((Int, String) -> Unit)? = null
    ): RunResult {
        val abs = archive.toAbsolutePath().normalize()
        val dest = destination.toAbsolutePath().normalize()
        if (Files.exists(dest) && !Files.isDirectory(dest)) {
            throw ArchiveException("解压目标是一个文件，请选择文件夹或更改目标路径：$dest")
        }
        val parent = dest.parent ?: throw ArchiveException("无效的解压目标：$dest")
        Files.createDirectories(parent)
        val staging = createTrackedStaging(parent)
        try {
            val res = extractRaw(abs, staging, overwrite = true, password = password, onProgress = onProgress)
            mergeStagingInto(staging, dest, overwrite)
            return res
        } finally {
            discardStaging(staging)
        }
    }

    private fun extractRaw(
        abs: Path,
        destDir: Path,
        overwrite: Boolean,
        password: String?,
        onProgress: ((Int, String) -> Unit)?
    ): RunResult {
        Files.createDirectories(destDir)
        val runner = newRunner()
        val args = mutableListOf(
            "x", "-y", "-spd", "-bsp1", "-sccUTF-8",
            if (overwrite) "-aoa" else "-aos",
            "-o$destDir"
        )
        args += pwArgs(password)
        args += listOf("--", abs.toString())
        val res = runner.run(args, onProgress)
        finishOrThrow(res, if (password.isNullOrEmpty()) "该压缩包已加密，请输入密码。" else "密码错误，请重新输入。")
        return res
    }

    private fun mergeStagingInto(staging: Path, dest: Path, overwrite: Boolean) {
        if (Files.exists(dest, LinkOption.NOFOLLOW_LINKS)) ensureMergeCompatible(staging, dest, overwrite)
        Files.createDirectories(dest)
        val children = Files.list(staging).use { it.toList() }
        for (child in children) {
            moveMerged(child, dest.resolve(child.fileName.toString()), overwrite)
        }
    }

    /**
     * Preflight for merging into an existing destination:
     * - never write through an existing symbolic link (prevents escaping the destination);
     * - in overwrite mode, never replace a directory with a file or vice versa.
     * The check runs before anything is moved so a conflict leaves the destination untouched.
     */
    private fun ensureMergeCompatible(staging: Path, dest: Path, overwrite: Boolean) {
        fun visit(src: Path, target: Path) {
            if (!Files.exists(target, LinkOption.NOFOLLOW_LINKS)) return
            if (Files.isSymbolicLink(target)) {
                throw ArchiveException("目标位置存在符号链接，已停止解压以避免写入链接指向的位置：$target")
            }
            val srcIsDir = Files.isDirectory(src)
            val targetIsDir = Files.isDirectory(target)
            if (srcIsDir != targetIsDir) {
                if (!overwrite) return
                throw ArchiveException("目标位置存在同名但类型不同的项目，已停止解压以避免覆盖原文件：$target")
            }
            if (srcIsDir) {
                val children = Files.list(src).use { it.toList() }
                for (child in children) visit(child, target.resolve(child.fileName.toString()))
            }
        }
        val children = Files.list(staging).use { it.toList() }
        for (child in children) visit(child, dest.resolve(child.fileName.toString()))
    }

    private fun moveMerged(src: Path, target: Path, overwrite: Boolean) {
        if (Files.isDirectory(src)) {
            if (Files.exists(target)) {
                if (!Files.isDirectory(target)) {
                    if (!overwrite) return
                    throw ArchiveException("目标位置存在同名文件，无法用文件夹覆盖：$target")
                }
            }
            Files.createDirectories(target)
            val children = Files.list(src).use { it.toList() }
            for (child in children) moveMerged(child, target.resolve(child.fileName.toString()), overwrite)
            return
        }
        if (Files.exists(target)) {
            if (!overwrite) return
            if (Files.isDirectory(target)) {
                throw ArchiveException("目标位置存在同名文件夹，无法用文件覆盖：$target")
            }
        }
        Files.createDirectories(target.parent)
        try {
            Files.move(src, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        } catch (_: Exception) {
            Files.move(src, target, StandardCopyOption.REPLACE_EXISTING)
        }
    }

    /**
     * Extracts into a temporary staging folder first, then promotes the single top-level folder
     * (if present) to the final destination. Avoids the classic "folder inside folder" annoyance.
     */
    fun extractSmart(
        archive: Path,
        password: String? = null,
        onProgress: ((Int, String) -> Unit)? = null
    ): Pair<Path, RunResult> {
        val abs = archive.toAbsolutePath().normalize()
        val parent = abs.parent ?: Paths.get(".").toAbsolutePath().normalize()
        val base = Formats.stripArchiveExtension(abs.fileName?.toString() ?: "解压文件")
        var dest = parent.resolve(base.ifBlank { "解压文件" })
        var index = 2
        while (Files.exists(dest)) {
            dest = parent.resolve("$base ($index)")
            index++
        }
        val staging = createTrackedStaging(parent)
        try {
            val res = extractRaw(abs, staging, overwrite = true, password = password, onProgress = onProgress)
            val children = Files.list(staging).use { it.toList() }
            if (children.size == 1 && Files.isDirectory(children[0])) {
                val only = children[0]
                movePath(only, dest)
            } else {
                movePath(staging, dest)
            }
            return dest to res
        } finally {
            if (Files.exists(staging)) discardStaging(staging)
            else StagingRegistry.unregister(staging)
        }
    }

    private fun createTrackedStaging(parent: Path): Path {
        Files.createDirectories(parent)
        val dir = parent.resolve(".361zip-tmp-${UUID.randomUUID()}")
        Files.createDirectories(dir)
        StagingRegistry.register(dir)
        return dir
    }

    private fun discardStaging(staging: Path) {
        StagingRegistry.deleteTree(staging)
        // If a file is still locked, keep the registry entry so the next launch retries cleanup.
        if (!Files.exists(staging)) StagingRegistry.unregister(staging)
    }

    private fun movePath(src: Path, dest: Path) {
        try {
            Files.move(src, dest, StandardCopyOption.ATOMIC_MOVE)
        } catch (_: Exception) {
            Files.move(src, dest)
        }
    }

    fun compress(
        archive: Path,
        sources: List<Path>,
        options: CompressionOptions,
        password: String? = options.password,
        replaceExisting: Boolean = true,
        onProgress: ((Int, String) -> Unit)? = null
    ): RunResult {
        if (sources.isEmpty()) throw ArchiveException("没有选择要压缩的文件或文件夹。")
        val absSources = sources.map { it.toAbsolutePath().normalize() }.distinct()
        for (s in absSources) {
            if (!Files.exists(s)) throw ArchiveException("要压缩的项目不存在：$s")
        }
        val parents = absSources.mapNotNull { it.parent }
        if (parents.size != absSources.size) throw ArchiveException("不支持直接压缩磁盘根目录。")
        val common = commonAncestor(parents)
        val relativeNames = common?.let { cwd -> absSources.map { cwd.relativize(it).toString() } }
        val mixed = relativeNames == null || relativeNames.any { it.contains('/') || it.contains('\\') }

        val abs = archive.toAbsolutePath().normalize()
        if (absSources.any { it == abs }) throw ArchiveException("输出文件不能和要压缩的源文件相同。")
        if (absSources.any { Files.isDirectory(it) && abs.startsWith(it) }) {
            val containing = absSources.first { Files.isDirectory(it) && abs.startsWith(it) }
            throw ArchiveException("输出文件不能保存在要压缩的文件夹内部：$containing")
        }
        if (mixed) {
            fun collisionKey(p: Path): String {
                val name = p.fileName?.toString().orEmpty()
                return if (Platform.isWindows) name.lowercase(Locale.ROOT) else name
            }
            val duplicate = absSources.groupBy(::collisionKey).values.firstOrNull { it.size > 1 }
            if (duplicate != null) {
                throw ArchiveException("跨文件夹压缩时存在同名项目“${duplicate.first().fileName}”，无法同时保存到压缩包根目录。请重命名其中一个后重试，或分别压缩。")
            }
        }
        val outDir = abs.parent ?: throw ArchiveException("无效的输出路径：$abs")
        Files.createDirectories(outDir)
        if (Files.isDirectory(abs)) throw ArchiveException("输出路径是一个文件夹：$abs")
        val isVolume = options.volumeSizeMb != null
        val appendToExisting = !replaceExisting && Files.exists(abs)
        if (isVolume && mixed) {
            throw ArchiveException("分卷压缩暂不支持跨文件夹或跨磁盘选择，请选择同一文件夹下的项目，或不设置分卷大小。")
        }
        if (isVolume) {
            val existingParts = listVolumeParts(outDir, abs.fileName.toString())
            if (!replaceExisting && (existingParts.isNotEmpty() || Files.exists(abs))) {
                throw ArchiveException("目标分卷文件已存在：$abs")
            }
        }

        val workspace = createTrackedStaging(outDir)
        val tempBase = workspace.resolve("output.${options.format.ext}")
        try {
            if (appendToExisting) {
                // Work on a private copy and swap in only after the append succeeds.
                Files.copy(abs, tempBase, StandardCopyOption.REPLACE_EXISTING)
            }
            val runner = newRunner()
            val res: RunResult
            if (!mixed) {
                val cwd = common!!
                val names = relativeNames!!
                val args = baseCompressArgs(options, password).apply {
                    options.volumeSizeMb?.let { add("-v${it}m") }
                    add("--")
                    add(tempBase.toString())
                    addAll(names)
                }
                res = runner.run(args, onProgress, workingDir = cwd)
                finishOrThrow(res, "该压缩包已加密，请输入密码。")
            } else {
                // Items come from different folders/drives: add them one by one with their own working
                // directory so each item keeps only its own name at the archive root.
                var last: RunResult? = null
                val total = absSources.size
                for ((index, source) in absSources.withIndex()) {
                    val wd = source.parent ?: throw ArchiveException("不支持直接压缩磁盘根目录。")
                    val singleName = source.fileName?.toString() ?: throw ArchiveException("无效的文件名：$source")
                    val args = baseCompressArgs(options, password).apply {
                        add("--")
                        add(tempBase.toString())
                        add(singleName)
                    }
                    val itemProgress: ((Int, String) -> Unit)? = if (onProgress == null) null else { p, msg ->
                        val combined = ((index * 100) + p.coerceIn(0, 100)) / total
                        val label = if (msg.isBlank()) "正在添加 ${singleName}（${index + 1}/$total）"
                        else "$msg（${index + 1}/$total）"
                        onProgress(combined, label)
                    }
                    last = runner.run(args, itemProgress, workingDir = wd)
                    if (last.cancelled) throw ArchiveException("操作已取消")
                    if (!last.ok) finishOrThrow(last, "该压缩包已加密，请输入密码。")
                }
                res = last ?: throw ArchiveException("没有可压缩的项目。")
            }
            finalizeOutput(tempBase, abs, isVolume)
            return res
        } finally {
            discardStaging(workspace)
        }
    }

    private fun baseCompressArgs(options: CompressionOptions, password: String?): MutableList<String> {
        val args = mutableListOf(
            "a",
            "-t${options.format.ext}",
            "-mx=${options.level.mx}",
            "-spd",
            "-y", "-bsp1", "-sccUTF-8"
        )
        if (!password.isNullOrEmpty()) {
            args += "-p$password"
            if (options.format == ArchiveFormat.SEVEN_ZIP) {
                if (options.encryptNames) args += "-mhe=on"
            } else if (options.format == ArchiveFormat.ZIP) {
                args += "-mem=AES256"
            }
        }
        return args
    }

    private fun finalizeOutput(tempBase: Path, targetBase: Path, isVolume: Boolean) {
        val outDir = targetBase.parent
        if (!isVolume) {
            if (!Files.isRegularFile(tempBase)) throw ArchiveException("压缩完成但未找到输出文件：$tempBase")
            try {
                Files.move(tempBase, targetBase, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
            } catch (_: Exception) {
                Files.move(tempBase, targetBase, StandardCopyOption.REPLACE_EXISTING)
            }
            return
        }
        val prefix = tempBase.fileName.toString() + "."
        val partsDir = tempBase.parent ?: throw ArchiveException("分卷暂存目录无效：$tempBase")
        val parts = Files.list(partsDir).use { stream ->
            stream.filter { it.fileName.toString().startsWith(prefix) }.sorted().toList()
        }
        if (parts.isEmpty()) throw ArchiveException("分卷压缩未生成分卷文件。")
        if (Files.isRegularFile(targetBase)) runCatching { Files.delete(targetBase) }
        val targetName = targetBase.fileName.toString()
        for ((i, part) in parts.withIndex()) {
            val finalName = targetName + "." + "%03d".format(Locale.ROOT, i + 1)
            val target = outDir.resolve(finalName)
            try {
                Files.move(part, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
            } catch (_: Exception) {
                Files.move(part, target, StandardCopyOption.REPLACE_EXISTING)
            }
        }
        // Remove stale volumes that belonged to a previous, larger volume set.
        val oldParts = listVolumeParts(outDir, targetName)
        for (p in oldParts) {
            val idx = p.fileName.toString().removePrefix(targetName + ".").toIntOrNull() ?: continue
            if (idx > parts.size) runCatching { Files.deleteIfExists(p) }
        }
    }

    private fun listVolumeParts(dir: Path, baseName: String): List<Path> {
        val regex = Regex("^" + Regex.escape(baseName) + "\\.\\d{3,}$")
        return runCatching {
            Files.list(dir).use { stream ->
                stream.filter { regex.matches(it.fileName.toString()) }.toList()
                    .sortedBy { it.fileName.toString().substringAfterLast('.').toIntOrNull() ?: Int.MAX_VALUE }
            }
        }.getOrDefault(emptyList())
    }

    fun test(archive: Path, password: String? = null, onProgress: ((Int, String) -> Unit)? = null): RunResult {
        val abs = archive.toAbsolutePath().normalize()
        val runner = newRunner()
        val args = mutableListOf("t", "-y", "-spd", "-bsp1", "-sccUTF-8") + pwArgs(password) + listOf("--", abs.toString())
        val res = runner.run(args, onProgress)
        finishOrThrow(res, if (password.isNullOrEmpty()) "该压缩包已加密，请输入密码。" else "密码错误，请重新输入。")
        return res
    }

    fun deleteEntries(
        archive: Path,
        entries: List<ArchiveEntry>,
        password: String? = null,
        onProgress: ((Int, String) -> Unit)? = null
    ): RunResult {
        if (entries.isEmpty()) throw ArchiveException("没有选择要删除的条目。")
        val abs = archive.toAbsolutePath().normalize()
        if (!Files.isRegularFile(abs)) throw ArchiveException("压缩包不存在：$abs")
        val ext = Formats.extensionOf(abs.fileName?.toString() ?: "")
        if (ext != "zip" && ext != "7z") {
            throw ArchiveException("仅支持删除 ZIP / 7Z 压缩包内的条目，其他格式请解压后重新压缩。")
        }
        val outDir = abs.parent ?: throw ArchiveException("无效的压缩包路径：$abs")
        val workspace = createTrackedStaging(outDir)
        val tempBase = workspace.resolve("archive.$ext")
        try {
            // Modify a private copy and swap it in only on success, so a failed or cancelled
            // delete can never leave the original archive half-modified.
            Files.copy(abs, tempBase, StandardCopyOption.REPLACE_EXISTING)
            val runner = newRunner()
            // -spd disables 7-Zip wildcard matching so names containing * or ? are removed exactly.
            val args = mutableListOf("d", "-y", "-spd", "-bsp1", "-sccUTF-8").apply {
                addAll(pwArgs(password))
                addAll(listOf("--", tempBase.toString()))
            }
            for (e in entries) {
                // For a directory entry 7-Zip deletes the folder recursively when given its own
                // path; appending "/*" would turn wildcard-like names into unintended matches.
                args += e.rawPath.trimEnd('/', '\\')
            }
            val res = runner.run(args, onProgress)
            finishOrThrow(res, if (password.isNullOrEmpty()) "该压缩包已加密，请输入密码。" else "密码错误，请重新输入。")
            try {
                Files.move(tempBase, abs, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
            } catch (_: Exception) {
                Files.move(tempBase, abs, StandardCopyOption.REPLACE_EXISTING)
            }
            return res
        } finally {
            discardStaging(workspace)
        }
    }

    fun extractEntryBytes(
        archive: Path,
        entry: ArchiveEntry,
        password: String? = null,
        maxBytes: Int = 24 * 1024 * 1024
    ): ByteArray {
        if (entry.size > maxBytes) {
            throw ArchiveException("文件大小为 ${Formats.formatSize(entry.size)}，超过预览上限 ${Formats.formatSize(maxBytes.toLong())}，请提取后再查看。")
        }
        val abs = archive.toAbsolutePath().normalize()
        val runner = newRunner()
        val args = mutableListOf("e", "-so", "-spd", "-y", "-sccUTF-8").apply {
            addAll(pwArgs(password))
            addAll(listOf("--", abs.toString(), entry.rawPath))
        }
        val cap = runner.capture(args, maxBytes)
        val text = String(cap.bytes, 0, minOf(cap.bytes.size, 2048), StandardCharsets.UTF_8)
        if (cap.cancelled) throw ArchiveException("操作已取消")
        if (cap.exitCode == 124) throw ArchiveException("读取压缩包内容超时或输出超过大小限制，请提取后再查看。")
        if (!cap.ok) {
            if (looksLikePasswordError(text)) {
                throw ArchiveException(
                    if (password.isNullOrEmpty()) "该文件已加密，请输入密码后预览。" else "密码错误，请重新输入。",
                    passwordRequired = true,
                    output = text
                )
            }
            throw ArchiveException(cleanError(text, "无法读取压缩包内的文件"), output = text)
        }
        return cap.bytes
    }

    /**
     * Extract a single entry straight to disk by streaming 7-Zip's stdout, avoiding loading large
     * files into memory. Uses a temporary sibling file and replaces the target only after success.
     */
    fun extractEntryToFile(
        archive: Path,
        entry: ArchiveEntry,
        target: Path,
        password: String? = null,
        onProgress: ((Int, String) -> Unit)? = null
    ): RunResult {
        if (entry.isDirectory) throw ArchiveException("无法把文件夹作为单个文件提取。")
        val abs = archive.toAbsolutePath().normalize()
        val targetAbs = target.toAbsolutePath().normalize()
        val parent = targetAbs.parent ?: throw ArchiveException("无效的输出路径：$targetAbs")
        Files.createDirectories(parent)
        val tmp = parent.resolve(".361zip-file-tmp-${UUID.randomUUID()}")
        StagingRegistry.register(tmp)
        val runner = newRunner()
        val args = mutableListOf("e", "-so", "-spd", "-y", "-sccUTF-8").apply {
            addAll(pwArgs(password))
            addAll(listOf("--", abs.toString(), entry.rawPath))
        }
        try {
            val res = runner.extractToFile(args, tmp)
            if (res.cancelled) throw ArchiveException("操作已取消")
            if (!res.ok) {
                if (looksLikePasswordError(res.output)) {
                    throw ArchiveException(
                        if (password.isNullOrEmpty()) "该文件已加密，请输入密码后再提取。" else "密码错误，请重新输入。",
                        passwordRequired = true,
                        output = res.output
                    )
                }
                throw ArchiveException(cleanError(res.output, "无法提取文件（退出码 ${res.exitCode}）"), output = res.output)
            }
            try {
                Files.move(tmp, targetAbs, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
            } catch (_: Exception) {
                Files.move(tmp, targetAbs, StandardCopyOption.REPLACE_EXISTING)
            }
            return res
        } finally {
            runCatching { Files.deleteIfExists(tmp) }
            StagingRegistry.unregister(tmp)
        }
    }

    fun inspectSafety(entries: List<ArchiveEntry>): SafetyReport {
        val issues = ArrayList<SafetyIssue>()
        val badPaths = ArrayList<String>()
        val reserved = Regex("""^(CON|PRN|AUX|NUL|COM[1-9]|LPT[1-9])(\..*)?$""", RegexOption.IGNORE_CASE)
        for (e in entries) {
            val p = e.path
            var fatal = false
            if (p.isBlank() || p.contains('\u0000')) fatal = true
            if (p.startsWith("/") || p.startsWith("\\")) fatal = true
            if (Regex("""^[A-Za-z]:""").containsMatchIn(p)) fatal = true
            val segments = p.split('/', '\\').filter { it.isNotEmpty() }
            if (segments.any { it == ".." }) fatal = true
            if (Platform.isWindows && segments.any { reserved.matches(it) || it.endsWith(" ") || it.endsWith(".") || it.contains(':') }) fatal = true
            if (fatal && badPaths.size < 5) badPaths.add(p)
        }
        if (badPaths.isNotEmpty()) {
            val samplePaths = badPaths.joinToString("；")
            issues.add(
                SafetyIssue(
                    fatal = true,
                    title = "检测到不安全的文件路径",
                    detail = "压缩包内存在绝对路径、上级目录跳转或非法文件名，可能试图把文件写到目标目录之外。示例：$samplePaths"
                )
            )
        }
        val fileEntries = entries.filter { !it.isDirectory }
        if (entries.size > 200_000) {
            issues.add(SafetyIssue(true, "条目数量异常", "压缩包包含 ${entries.size} 个条目，超过安全上限（200000），已阻止解压。"))
        } else if (entries.size > 50_000) {
            issues.add(SafetyIssue(false, "条目数量很多", "压缩包包含 ${entries.size} 个条目，解压可能需要较长时间并占用大量磁盘空间。"))
        }
        val total = fileEntries.sumOf { it.size }
        val packed = fileEntries.sumOf { it.packedSize ?: 0L }
        val ratio = if (packed > 0) total.toDouble() / packed.toDouble() else 1.0
        if (total > 2L * 1024 * 1024 * 1024 && ratio > 1500.0) {
            issues.add(
                SafetyIssue(
                    false,
                    "压缩比异常，可能是压缩炸弹",
                    "解压后约 ${Formats.formatSize(total)}，压缩包仅约 ${Formats.formatSize(packed)}（约 ${ratio.toInt()} 倍），请确认来源可信并确保磁盘空间充足。"
                )
            )
        } else if (total > 20L * 1024 * 1024 * 1024) {
            issues.add(SafetyIssue(false, "解压后体积较大", "解压后约 ${Formats.formatSize(total)}，请确认目标磁盘有足够空间。"))
        }
        return SafetyReport(issues)
    }

    private fun finishOrThrow(res: RunResult, passwordMessage: String) {
        if (res.cancelled) throw ArchiveException("操作已取消")
        if (!res.ok) {
            if (looksLikePasswordError(res.output)) {
                throw ArchiveException(passwordMessage, passwordRequired = true, output = res.output)
            }
            throw ArchiveException(cleanError(res.output, "7-Zip 操作失败（退出码 ${res.exitCode}）"), output = res.output)
        }
    }

    private fun commonAncestor(paths: List<Path>): Path? {
        if (paths.isEmpty()) return null
        var common = paths.first().normalize()
        for (p in paths.drop(1)) {
            val n = p.normalize()
            while (!n.startsWith(common)) {
                common = common.parent ?: return null
            }
        }
        return common
    }

    companion object {
        fun looksLikePasswordError(output: String): Boolean {
            val lower = output.lowercase(Locale.ROOT)
            return lower.contains("wrong password") ||
                lower.contains("cannot open encrypted archive") ||
                lower.contains("can not open encrypted archive") ||
                lower.contains("enter password") ||
                lower.contains("data error in encrypted file")
        }

        fun cleanError(output: String, fallback: String): String {
            val lines = output.lines().map { it.trim() }.filter { it.isNotEmpty() }
            val preferred = lines.filter { line ->
                val l = line.lowercase(Locale.ROOT)
                l.contains("error") || l.contains("cannot") || l.contains("can not") ||
                    l.contains("unsupported") || l.contains("wrong") || l.contains("no such file") ||
                    l.contains("is not archive") || l.contains("access is denied") || l.contains("headers error")
            }
            val text = (if (preferred.isNotEmpty()) preferred.joinToString("；") else lines.takeLast(2).joinToString("；"))
                .replace(Regex("""\s+"""), " ")
            return text.take(420).ifBlank { fallback }
        }

        private val timeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

        fun parseSevenZipTime(raw: String?): Long? {
            if (raw.isNullOrBlank()) return null
            return try {
                val base = raw.trim().take(19)
                val dt = LocalDateTime.parse(base, timeFormatter)
                dt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            } catch (_: Exception) {
                null
            }
        }

        fun parseTechnicalListing(text: String): List<ArchiveEntry> {
            val entries = ArrayList<ArchiveEntry>()
            val normalized = text.replace("\r\n", "\n").replace('\r', '\n')
            val blocks = normalized.split(Regex("""\n\s*\n"""))
            for (block in blocks) {
                val map = HashMap<String, String>()
                for (rawLine in block.lineSequence()) {
                    val line = rawLine
                    if (line.isBlank()) continue
                    val idx = line.indexOf(" = ")
                    if (idx > 0) {
                        map[line.substring(0, idx).trim()] = line.substring(idx + 3).trim()
                    } else if (line.endsWith("=")) {
                        map[line.dropLast(1).trim()] = ""
                    }
                }
                val rawPath = map["Path"]?.takeIf { it.isNotBlank() } ?: continue
                val normalizedPath = rawPath.replace('\\', '/').removePrefix("./").trimEnd('/')
                if (normalizedPath.isBlank()) continue
                val attrs = map["Attributes"].orEmpty()
                val isDir = map["Folder"] == "+" || attrs.startsWith("D")
                val size = map["Size"]?.toLongOrNull() ?: 0L
                val packed = map["Packed Size"]?.toLongOrNull()
                entries.add(
                    ArchiveEntry(
                        path = normalizedPath,
                        rawPath = rawPath,
                        isDirectory = isDir,
                        size = size,
                        packedSize = packed,
                        modifiedMillis = parseSevenZipTime(map["Modified"]),
                        attributes = attrs,
                        encrypted = map["Encrypted"] == "+",
                        crc = map["CRC"]?.takeIf { it.isNotBlank() },
                        method = map["Method"]?.takeIf { it.isNotBlank() }
                    )
                )
            }
            return entries
        }
    }
}