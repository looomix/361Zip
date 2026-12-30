package com.looomix.zip361.core

import java.util.Locale
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.StandardCopyOption
import java.nio.file.StandardOpenOption
import java.nio.file.attribute.PosixFilePermission
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

object Platform {
    val isWindows: Boolean = System.getProperty("os.name").lowercase(Locale.ROOT).contains("win")

    val appDataDir: Path by lazy {
        val home = Paths.get(System.getProperty("user.home"))
        val base = if (isWindows) {
            System.getenv("LOCALAPPDATA")?.takeIf { it.isNotBlank() }?.let { Paths.get(it) } ?: home.resolve("AppData/Local")
        } else {
            home
        }
        base.resolve(if (isWindows) "361Zip" else ".361zip").also {
            runCatching { Files.createDirectories(it) }
        }
    }
}

/** Translate the common English 7-Zip progress messages into concise Chinese labels. */
internal fun localizeProgressMessage(raw: String): String {
    val text = raw.trim()
    if (text.isEmpty()) return ""
    val lower = text.lowercase(Locale.ROOT)
    return when {
        lower.contains("scanning") -> "正在分析文件…"
        lower.contains("extracting") -> "正在解压…"
        lower.contains("testing") -> "正在校验数据…"
        lower.contains("compressing") -> "正在压缩…"
        lower.contains("updating") || lower.contains("adding") -> "正在写入压缩包…"
        lower.contains("copying") -> "正在复制…"
        lower.contains("deleting") || lower.contains("removing") -> "正在删除…"
        lower.contains("everything is ok") -> "全部正常"
        else -> text
    }
}

class SevenZipRunner(val binary: Path) {

    private val current = AtomicReference<Process?>(null)
    private val cancelled = AtomicBoolean(false)

    fun cancel() {
        cancelled.set(true)
        current.get()?.let { p ->
            runCatching { p.destroy() }
            runCatching { p.waitFor(800, TimeUnit.MILLISECONDS) }
            if (p.isAlive) {
                runCatching { p.destroyForcibly() }
                runCatching { p.waitFor(800, TimeUnit.MILLISECONDS) }
            }
        }
    }

    /**
     * Registers the running process and honors a cancellation that arrived before the process
     * handle was published. Without this check a cancel between start() and current.set() would
     * let the whole operation run to completion despite returning a cancelled result.
     */
    private fun attach(process: Process) {
        current.set(process)
        if (cancelled.get()) {
            runCatching { process.destroyForcibly() }
        }
    }

    fun run(
        args: List<String>,
        onProgress: ((Int, String) -> Unit)? = null,
        workingDir: Path? = null
    ): RunResult {
        val cmd = buildList {
            add(binary.toString())
            addAll(args)
        }
        val pb = ProcessBuilder(cmd).redirectErrorStream(true)
        if (workingDir != null) pb.directory(workingDir.toFile())
        pb.environment()["LC_ALL"] = "C.UTF-8"
        pb.environment()["LANG"] = "C.UTF-8"
        val process = try {
            pb.start()
        } catch (e: Exception) {
            return RunResult(127, "无法启动 7-Zip 内核：${e.message}", false)
        }
        attach(process)
        runCatching { process.outputStream.close() }

        val tail = StringBuilder()
        val token = StringBuilder()
        val percentRegex = Regex("""(\d{1,3})%""")
        val lock = Any()

        fun flushToken(lineBreak: Boolean) {
            val t = token.toString().trim()
            token.setLength(0)
            if (t.isNotEmpty()) {
                synchronized(lock) {
                    if (tail.length > 12000) tail.delete(0, tail.length - 12000)
                    tail.append(t).append('\n')
                }
                val m = percentRegex.find(t)
                if (m != null && onProgress != null) {
                    val p = m.groupValues[1].toIntOrNull()?.coerceIn(0, 100)
                    if (p != null) {
                        var msg = t.substring(m.range.last + 1).trim()
                        msg = msg.trimStart('+', '-', ' ').trim()
                        runCatching { onProgress(p, localizeProgressMessage(msg)) }
                    }
                }
            } else if (lineBreak) {
                // Preserve empty lines: "7z l -slt" separates entries with blank lines.
                synchronized(lock) {
                    if (tail.length > 12000) tail.delete(0, tail.length - 12000)
                    tail.append('\n')
                }
            }
        }

        val reader = Thread {
            try {
                InputStreamReader(process.inputStream, StandardCharsets.UTF_8).use { r ->
                    val buf = CharArray(1024)
                    // Windows emits CRLF. Treat the pair as one line break; otherwise the LF after
                    // CR would insert a blank line between every technical-listing field.
                    var skipLfAfterCr = false
                    while (true) {
                        val n = r.read(buf)
                        if (n < 0) break
                        for (i in 0 until n) {
                            val c = buf[i]
                            when {
                                c == '\n' && skipLfAfterCr -> skipLfAfterCr = false
                                c == '\n' -> flushToken(true)
                                c == '\r' -> {
                                    flushToken(true)
                                    skipLfAfterCr = true
                                }
                                c == '\b' -> {
                                    flushToken(false)
                                    skipLfAfterCr = false
                                }
                                else -> {
                                    token.append(c)
                                    skipLfAfterCr = false
                                }
                            }
                        }
                    }
                }
                flushToken(true)
            } catch (_: Exception) {
                // Process was killed or stream closed: keep whatever we already captured.
            }
        }
        reader.isDaemon = true
        reader.start()

        val exit: Int = try {
            process.waitFor()
            process.exitValue()
        } catch (e: InterruptedException) {
            cancel()
            Thread.currentThread().interrupt()
            runCatching { reader.join(500) }
            return RunResult(255, tail.toString(), true)
        }
        runCatching { reader.join(1500) }
        val wasCancelled = cancelled.get()
        current.compareAndSet(process, null)
        return RunResult(exit, tail.toString(), wasCancelled)
    }

    fun capture(args: List<String>, maxBytes: Int = 24 * 1024 * 1024, timeoutMs: Long = 30_000): CaptureResult {
        val cmd = buildList {
            add(binary.toString())
            addAll(args)
        }
        val pb = ProcessBuilder(cmd).redirectErrorStream(true)
        pb.environment()["LC_ALL"] = "C.UTF-8"
        pb.environment()["LANG"] = "C.UTF-8"
        val process = try {
            pb.start()
        } catch (e: Exception) {
            return CaptureResult(127, "无法启动 7-Zip 内核：${e.message}".toByteArray(StandardCharsets.UTF_8))
        }
        attach(process)
        runCatching { process.outputStream.close() }
        val out = ByteArrayOutputStream()
        val overflow = AtomicBoolean(false)
        val reader = Thread {
            try {
                process.inputStream.use { input ->
                    val buf = ByteArray(8192)
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        val remaining = maxBytes - out.size()
                        if (remaining <= 0) {
                            overflow.set(true)
                            runCatching { process.destroyForcibly() }
                            break
                        }
                        out.write(buf, 0, minOf(n, remaining))
                    }
                }
            } catch (_: Exception) {
                // Killed/timeout/cancelled: keep captured bytes.
            }
        }
        reader.isDaemon = true
        reader.start()
        var finished = false
        try {
            finished = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
        } catch (_: InterruptedException) {
            cancel()
            Thread.currentThread().interrupt()
        }
        if (!finished) {
            runCatching { process.destroyForcibly() }
            runCatching { process.waitFor(500, TimeUnit.MILLISECONDS) }
        }
        runCatching { reader.join(1200) }
        val wasCancelled = cancelled.get()
        val exit = if (finished && !overflow.get()) runCatching { process.exitValue() }.getOrDefault(2) else 124
        current.compareAndSet(process, null)
        return CaptureResult(exit, out.toByteArray(), wasCancelled)
    }

    /**
     * Extract a single entry and stream its bytes directly into [target], keeping large files out of memory.
     */
    fun extractToFile(args: List<String>, target: Path, timeoutMs: Long = 0L): RunResult {
        val cmd = buildList {
            add(binary.toString())
            addAll(args)
        }
        val pb = ProcessBuilder(cmd).redirectErrorStream(false)
        pb.environment()["LC_ALL"] = "C.UTF-8"
        pb.environment()["LANG"] = "C.UTF-8"
        val process = try {
            pb.start()
        } catch (e: Exception) {
            return RunResult(127, "无法启动 7-Zip 内核：${e.message}", false)
        }
        attach(process)
        runCatching { process.outputStream.close() }
        val errBytes = ByteArrayOutputStream()
        val errThread = Thread {
            try {
                process.errorStream.use { it.copyTo(errBytes) }
            } catch (_: Exception) {
            }
        }
        errThread.isDaemon = true
        errThread.start()

        var copyOk = false
        try {
            Files.newOutputStream(
                target,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING,
                StandardOpenOption.WRITE
            ).use { out ->
                process.inputStream.use { input -> input.copyTo(out, 64 * 1024) }
            }
            copyOk = true
        } catch (_: Exception) {
            // Process killed or target write failed. Stop the child so waitFor cannot hang
            // on a full stdout pipe after a write error.
            runCatching { if (process.isAlive) process.destroyForcibly() }
        }

        var finished = false
        try {
            finished = if (timeoutMs > 0) process.waitFor(timeoutMs, TimeUnit.MILLISECONDS) else {
                process.waitFor()
                true
            }
        } catch (_: InterruptedException) {
            cancel()
            Thread.currentThread().interrupt()
        }
        if (!finished) {
            runCatching { process.destroyForcibly() }
            runCatching { process.waitFor(500, TimeUnit.MILLISECONDS) }
        }
        runCatching { errThread.join(1000) }
        val wasCancelled = cancelled.get()
        val exit = if (!copyOk) 255 else if (finished) runCatching { process.exitValue() }.getOrDefault(2) else 255
        current.compareAndSet(process, null)
        val errText = String(errBytes.toByteArray(), StandardCharsets.UTF_8)
        return RunResult(exit, errText.ifBlank { if (!copyOk) "写入目标文件失败" else "" }, wasCancelled)
    }
}

object SevenZipEngine {

    private val versionRegex = Regex("""7-Zip(?:\s*\([^)]*\))?\s+(\d+\.\d+)""")
    private val digestCache = ConcurrentHashMap<String, String>()

    @Synchronized
    fun locate(customPath: String?): EngineStatus {
        val engineDir = Platform.appDataDir.resolve("engine")
        runCatching { Files.createDirectories(engineDir) }
        val bundled = extractBundled(engineDir)

        val attempts = ArrayList<Pair<Path, String>>()
        if (!customPath.isNullOrBlank()) {
            runCatching { Paths.get(customPath.trim()) }.getOrNull()?.let { attempts.add(it to "自定义") }
        }
        if (bundled != null) attempts.add(bundled to "内置")
        for (p in pathCandidates()) attempts.add(p to "系统")

        for ((path, source) in attempts) {
            if (!Files.isRegularFile(path)) continue
            val version = probeVersion(path)
            if (version != null) {
                return EngineStatus(
                    available = true,
                    binary = path,
                    version = version,
                    source = source,
                    message = "7-Zip $version · ${source}内核"
                )
            }
        }
        return EngineStatus(
            available = false,
            binary = null,
            version = null,
            source = "无",
            message = "未找到可用的 7-Zip 内核，请在设置中指定 7z 可执行文件"
        )
    }

    private fun extractBundled(engineDir: Path): Path? {
        return try {
            if (Platform.isWindows) {
                val exe = engineDir.resolve("7z.exe")
                val dll = engineDir.resolve("7z.dll")
                val okExe = copyResource("/engine/7z.exe", exe, executable = false)
                val okDll = copyResource("/engine/7z.dll", dll, executable = false)
                copyResource("/engine/License.txt", engineDir.resolve("License.txt"), executable = false)
                if (okExe && okDll) exe else null
            } else {
                val name = "7zz"
                val bin = engineDir.resolve(name)
                val ok = copyResource("/engine/$name", bin, executable = true)
                copyResource("/engine/License.txt", engineDir.resolve("License.txt"), executable = false)
                if (ok) bin else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun sha256Hex(input: InputStream): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buf = ByteArray(8192)
        while (true) {
            val n = input.read(buf)
            if (n < 0) break
            digest.update(buf, 0, n)
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun resourceSha256(resource: String): String? {
        digestCache[resource]?.let { return it }
        val stream = SevenZipEngine::class.java.getResourceAsStream(resource) ?: return null
        return try {
            stream.use { sha256Hex(it) }.also { digestCache[resource] = it }
        } catch (_: Exception) {
            null
        }
    }

    private fun fileSha256(path: Path): String? = runCatching {
        Files.newInputStream(path).use { sha256Hex(it) }
    }.getOrNull()

    private fun applyExecutable(target: Path, executable: Boolean) {
        if (executable && !Platform.isWindows) {
            runCatching {
                Files.setPosixFilePermissions(
                    target,
                    setOf(
                        PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE, PosixFilePermission.OWNER_EXECUTE,
                        PosixFilePermission.GROUP_READ, PosixFilePermission.GROUP_EXECUTE,
                        PosixFilePermission.OTHERS_READ, PosixFilePermission.OTHERS_EXECUTE
                    )
                )
            }
            runCatching { target.toFile().setExecutable(true, false) }
        }
    }

    /**
     * Extracts a bundled resource if missing or damaged. Compares SHA-256 so a corrupted or outdated
     * engine file (for example removed/modified by antivirus or an older version) is repaired automatically.
     */
    private fun copyResource(resource: String, target: Path, executable: Boolean): Boolean {
        val expected = resourceSha256(resource) ?: return false
        if (Files.isRegularFile(target) && fileSha256(target) == expected) {
            applyExecutable(target, executable)
            return true
        }
        return try {
            val stream: InputStream = SevenZipEngine::class.java.getResourceAsStream(resource) ?: return false
            stream.use { input ->
                Files.createDirectories(target.parent)
                val tmp = target.resolveSibling(target.fileName.toString() + ".tmp-" + UUID.randomUUID())
                try {
                    Files.newOutputStream(tmp, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE).use { out ->
                        input.copyTo(out)
                    }
                    if (fileSha256(tmp) != expected) return false
                    try {
                        Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
                    } catch (_: Exception) {
                        try {
                            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING)
                        } catch (_: Exception) {
                            Files.deleteIfExists(target)
                            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING)
                        }
                    }
                } finally {
                    runCatching { Files.deleteIfExists(tmp) }
                }
            }
            applyExecutable(target, executable)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun pathCandidates(): List<Path> {
        val names = if (Platform.isWindows) listOf("7z.exe", "7zz.exe") else listOf("7zz", "7z", "7za")
        val pathEnv = System.getenv("PATH") ?: return emptyList()
        val result = ArrayList<Path>()
        for (entry in pathEnv.split(File.pathSeparatorChar)) {
            if (entry.isBlank()) continue
            for (name in names) {
                val p = runCatching { Paths.get(entry, name) }.getOrNull() ?: continue
                if (Files.isRegularFile(p)) result.add(p)
            }
        }
        if (Platform.isWindows) {
            val pf = System.getenv("ProgramFiles")
            if (!pf.isNullOrBlank()) runCatching { Paths.get(pf, "7-Zip", "7z.exe") }.getOrNull()?.let { if (Files.isRegularFile(it)) result.add(it) }
        }
        return result
    }

    fun probeVersion(binary: Path): String? {
        return try {
            val pb = ProcessBuilder(binary.toString(), "i").redirectErrorStream(true)
            pb.environment()["LC_ALL"] = "C.UTF-8"
            val p = pb.start()
            runCatching { p.outputStream.close() }
            val found = AtomicReference<String?>()
            val reader = Thread {
                try {
                    // Read every line to keep the pipe drained; a verbose "7z i" output
                    // must not block the child, and the version can appear after long logs.
                    p.inputStream.bufferedReader(StandardCharsets.UTF_8).useLines { lines ->
                        for (line in lines) {
                            if (found.get() == null) {
                                versionRegex.find(line)?.let { found.set(it.groupValues[1]) }
                            }
                        }
                    }
                } catch (_: Exception) {
                }
            }
            reader.isDaemon = true
            reader.start()
            if (!p.waitFor(5, TimeUnit.SECONDS)) {
                p.destroyForcibly()
                reader.join(500)
                return null
            }
            reader.join(1500)
            return found.get()
        } catch (_: Exception) {
            null
        }
    }
}