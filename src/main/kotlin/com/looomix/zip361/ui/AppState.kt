package com.looomix.zip361.ui

import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.awt.ComposeWindow
import com.looomix.zip361.core.AppSettings
import com.looomix.zip361.core.AppLanguage
import com.looomix.zip361.core.I18n
import com.looomix.zip361.core.ArchiveEntry
import com.looomix.zip361.core.ArchiveException
import com.looomix.zip361.core.ArchiveFormat
import com.looomix.zip361.core.ArchiveListing
import com.looomix.zip361.core.ArchiveService
import com.looomix.zip361.core.CompressionLevel
import com.looomix.zip361.core.CompressionOptions
import com.looomix.zip361.core.DiagnosticLog
import com.looomix.zip361.core.ErrorAdvice
import com.looomix.zip361.core.EngineStatus
import com.looomix.zip361.core.PathKeys
import com.looomix.zip361.core.PathPreflight
import com.looomix.zip361.core.RelativeTime
import com.looomix.zip361.core.SearchQuery
import com.looomix.zip361.core.FileKind
import com.looomix.zip361.core.FilePickers
import com.looomix.zip361.core.Formats
import com.looomix.zip361.core.Location
import com.looomix.zip361.core.Platform
import com.looomix.zip361.core.SafetyReport
import com.looomix.zip361.core.SevenZipEngine
import com.looomix.zip361.core.SettingsStore
import com.looomix.zip361.core.SortField
import com.looomix.zip361.core.SortSpec
import com.looomix.zip361.core.StagingRegistry
import com.looomix.zip361.core.ThemeMode
import com.looomix.zip361.core.UiItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

const val PROJECT_URL = "https://github.com/looomix/361Zip"
const val AUTHOR_EMAIL = "wu011111@gmail.com"
const val APP_VERSION = "1.1.3"

data class CompressForm(
    val output: String,
    val format: ArchiveFormat,
    val level: CompressionLevel,
    val password: String = "",
    val confirmPassword: String = "",
    val encryptNames: Boolean = false,
    val volumeSizeMb: String = ""
)

sealed interface AppDialog {
    data class Compress(val sources: List<Path>, val form: CompressForm) : AppDialog
    data class Extract(val archive: Path, val destination: Path, val password: String, val overwrite: Boolean, val openAfter: Boolean = false) : AppDialog
    data class Password(val title: String, val hint: String, val onSubmit: (String) -> Unit) : AppDialog
    data class Confirm(
        val title: String,
        val message: String,
        val confirmLabel: String = "确定",
        val cancelLabel: String = "取消",
        val danger: Boolean = true,
        val onConfirm: () -> Unit
    ) : AppDialog
    data class Alert(val title: String, val message: String, val details: String? = null) : AppDialog
    data class Info(val title: String, val subtitle: String, val rows: List<Pair<String, String>>) : AppDialog
    data class Preview(val archive: Path, val entry: ArchiveEntry) : AppDialog
    data class Settings(val initial: AppSettings) : AppDialog
    data object About : AppDialog
}

data class TaskState(
    val title: String,
    val subtitle: String,
    val percent: Int = 0,
    val message: String = "正在准备…",
    val startedAt: Long = System.currentTimeMillis(),
    val indeterminate: Boolean = false
)

enum class ToastKind { INFO, SUCCESS, ERROR, WARNING }

data class ToastMessage(
    val text: String,
    val kind: ToastKind = ToastKind.INFO,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null
)

sealed interface PreviewResult {
    data class Success(val bytes: ByteArray) : PreviewResult
    data class NeedPassword(val message: String) : PreviewResult
    data class Failed(val message: String) : PreviewResult
}

private sealed interface LoadResult {
    data class Success(val items: List<UiItem>, val listing: ArchiveListing?) : LoadResult
    data class Failure(val error: Throwable) : LoadResult
}

private sealed interface PrepResult {
    data class Ready(val report: SafetyReport, val password: String?) : PrepResult
    data class NeedPassword(val wrong: Boolean = false) : PrepResult
    data class Failed(val message: String) : PrepResult
}

class AppState(
    private val scope: CoroutineScope,
    val window: ComposeWindow?,
    private val onExit: () -> Unit
) {

    private val store = SettingsStore()
    var settings by mutableStateOf(store.load())
        private set
    private var settingsNotice: String? = store.lastNotice

    var location by mutableStateOf<Location>(initialLocation())
        private set
    var items by mutableStateOf<List<UiItem>>(emptyList())
        private set
    var loading by mutableStateOf(false)
        private set
    var errorMessage by mutableStateOf<String?>(null)
        private set
    var selectedKey by mutableStateOf<String?>(null)
        private set
    val selectedKeys = mutableStateListOf<String>()
    @Volatile var ctrlHeld: Boolean = false
    @Volatile var shiftHeld: Boolean = false
    private var typeAhead = ""
    private var typeAheadAt = 0L
    var filter by mutableStateOf("")
    var sort by mutableStateOf(SortSpec(SortField.NAME, true))
        private set
    var dialog by mutableStateOf<AppDialog?>(null)
    var task by mutableStateOf<TaskState?>(null)
        private set
    var preparing by mutableStateOf(false)
        private set
    var toast by mutableStateOf<ToastMessage?>(null)
        private set
    var engine by mutableStateOf<EngineStatus?>(null)
        private set
    var currentListing by mutableStateOf<ArchiveListing?>(null)
        private set
    var themePreview by mutableStateOf<ThemeMode?>(null)
    var dragActive by mutableStateOf(false)
    var filterFocusTick by mutableStateOf(0)
        private set
    var filterBlurTick by mutableStateOf(0)
        private set
    val textFocus = TextInputFocusTracker()

    /** Optional Enter key handler registered by the currently shown dialog. */
    var dialogEnterHandler: (() -> Unit)? = null

    private val backStack = mutableStateListOf<Location>()
    private val forwardStack = mutableStateListOf<Location>()

    private val archivePasswords = ConcurrentHashMap<String, String>()
    private val loadedById = ConcurrentHashMap<String, ArchiveListing>()
    private val loadedWithPassword = ConcurrentHashMap<String, String>()

    private var loadJob: Job? = null
    private var loadSeq = 0
    private var taskRunId = 0
    private var prepJob: Job? = null
    private var prepSeq = 0
    private var toastJob: Job? = null
    private var pendingSelect: String? = null
    private var cancelRequested = false
    private var exitCallback: (() -> Unit)? = null
    var lastTaskElapsedMs: Long = 0L
        private set

    private val engineProvider: () -> Path? = {
        engine?.binary ?: SevenZipEngine.locate(settings.customEngine).binary
    }

    /** Runs compress/extract/test/delete tasks; cancelCurrent only ever affects the active task. */
    private val taskService = ArchiveService(engineProvider)

    /** Runs directory/archive listing; isolates list cancellation from running tasks. */
    private val listService = ArchiveService(engineProvider)

    /** Runs the pre-extraction archive inspection (safety check / password probe). */
    private val prepService = ArchiveService(engineProvider)

    /** Runs overwrite-conflict inspection for the extract dialog; can be cancelled without affecting other reads. */
    private val conflictService = ArchiveService(engineProvider)

    /** Single-file extraction from preview; isolated from both listing and tasks. */
    private val entryService = ArchiveService(engineProvider)

    /** Separate runner for preview reads so cancelling a preview never aborts an extract/save task. */
    private val previewService = ArchiveService(engineProvider)

    init {
        I18n.current = settings.language
        runCatching { StagingRegistry.cleanupStale() }
        val pruned = settings.recent.filter { p -> runCatching { Files.isRegularFile(Paths.get(p)) }.getOrDefault(false) }
        if (pruned.size != settings.recent.size) {
            settings = settings.copy(recent = pruned)
            store.save(settings)
        }
        refreshEngine()
        loadCurrent()
        settingsNotice?.let {
            settingsNotice = null
            toast(it, ToastKind.WARNING)
        }
    }

    private fun initialLocation(): Location {
        val home = runCatching { Paths.get(System.getProperty("user.home")) }.getOrNull()
            ?: Paths.get(".").toAbsolutePath().normalize()
        val desktop = home.resolve("Desktop").takeIf { Files.isDirectory(it) }
        return Location.Fs((desktop ?: home).toAbsolutePath().normalize())
    }

    private fun archiveKey(path: Path): String = path.toAbsolutePath().normalize().toString()

    // ------------------------------------------------------------------ derived state

    val isArchiveView: Boolean get() = location is Location.Archive

    val isBusy: Boolean get() = loading || preparing || task != null

    private fun matchesFilter(item: UiItem, q: String): Boolean =
        SearchQuery.matches(item.name, I18n.translate(item.typeLabel), q)

    private val visibleItemsState = derivedStateOf {
        val q = filter
        val base = items.filter { matchesFilter(it, q) }
        base.sortedWith(comparatorFor(sort))
    }

    val visibleItems: List<UiItem> get() = visibleItemsState.value

    val selectedItem: UiItem?
        get() = selectedKey?.let { key -> visibleItems.firstOrNull { it.key == key } }

    val selectedItems: List<UiItem>
        get() = selectedKeys.mapNotNull { key -> visibleItems.firstOrNull { it.key == key } }
            .ifEmpty { listOfNotNull(selectedItem) }

    val selectedFileSystemPaths: List<Path>
        get() = selectedItems.mapNotNull { it.fsPath }.distinct()

    val archiveTarget: Path?
        get() = when (val loc = location) {
            is Location.Archive -> loc.archive
            is Location.Fs -> {
                val sel = selectedItem
                when {
                    sel == null -> visibleItems.filter { !it.isDirectory && it.isArchive && it.fsPath != null }.singleOrNull()?.fsPath
                    !sel.isDirectory && sel.isArchive && sel.fsPath != null -> sel.fsPath
                    else -> null
                }
            }
        }

    val canGoBack: Boolean get() = backStack.isNotEmpty()
    val canGoForward: Boolean get() = forwardStack.isNotEmpty()

    val canGoUp: Boolean
        get() = when (val loc = location) {
            is Location.Archive -> true
            is Location.Fs -> loc.dir.parent != null
        }

    val canPreview: Boolean
        get() = location is Location.Archive && selectedItem?.isDirectory == false && !loading && task == null

    val canDelete: Boolean
        get() = location is Location.Archive && selectedItems.any { it.entry != null } && !loading && task == null

    val canInfo: Boolean
        get() = (location is Location.Archive) || selectedItem != null

    private fun comparatorFor(spec: SortSpec): Comparator<UiItem> = Comparator { a, b ->
        if (a.isDirectory != b.isDirectory) return@Comparator if (a.isDirectory) -1 else 1
        val c = when (spec.field) {
            SortField.NAME -> Formats.naturalCompare(a.name, b.name)
            SortField.SIZE -> a.size.compareTo(b.size).let { if (it == 0) Formats.naturalCompare(a.name, b.name) else it }
            SortField.TYPE -> Formats.naturalCompare(I18n.translate(a.typeLabel), I18n.translate(b.typeLabel)).let { if (it == 0) Formats.naturalCompare(a.name, b.name) else it }
            SortField.DATE -> (a.modified ?: 0L).compareTo(b.modified ?: 0L).let { if (it == 0) Formats.naturalCompare(a.name, b.name) else it }
        }
        if (spec.ascending) c else -c
    }

    fun toggleSort(field: SortField) {
        sort = if (sort.field == field) sort.copy(ascending = !sort.ascending) else SortSpec(field, true)
    }

    fun archivePassword(archive: Path): String? = archivePasswords[archiveKey(archive)]

    // ------------------------------------------------------------------ filter & selection

    private fun reconcileSelection(availableKeys: Set<String>) {
        selectedKeys.retainAll { it in availableKeys }
        val primary = selectedKey
        if (primary == null || primary !in availableKeys) {
            selectedKey = selectedKeys.lastOrNull()
        } else if (primary !in selectedKeys) {
            selectedKeys.add(primary)
        }
    }

    fun updateFilter(q: String) {
        filter = q
        reconcileSelection(visibleItems.map { it.key }.toSet())
    }

    fun requestFilterFocus() {
        if (dialog == null && task == null) filterFocusTick++
    }

    fun clearFilterAndBlur() {
        filter = ""
        reconcileSelection(items.map { it.key }.toSet())
        filterBlurTick++
    }

    fun selectOnly(key: String?) {
        selectedKey = key
        selectedKeys.clear()
        if (key != null) selectedKeys.add(key)
    }

    /** Right-click keeps an existing multi-selection but makes the clicked row the primary target. */
    fun selectContextTarget(key: String) {
        if (key in selectedKeys) {
            selectedKey = key
        } else {
            selectOnly(key)
        }
    }

    fun toggleSelection(key: String) {
        if (key in selectedKeys) {
            selectedKeys.remove(key)
            if (selectedKey == key) selectedKey = selectedKeys.lastOrNull()
        } else {
            selectedKeys.add(key)
            selectedKey = key
        }
    }

    fun selectRangeTo(key: String) {
        val list = visibleItems
        val anchorIndex = list.indexOfFirst { it.key == (selectedKey ?: key) }
        val targetIndex = list.indexOfFirst { it.key == key }
        if (anchorIndex < 0 || targetIndex < 0) {
            selectOnly(key)
            return
        }
        val from = minOf(anchorIndex, targetIndex)
        val to = maxOf(anchorIndex, targetIndex)
        selectedKeys.clear()
        selectedKeys.addAll(list.subList(from, to + 1).map { it.key })
        selectedKey = key
    }

    fun handleRowClick(key: String, ctrl: Boolean = ctrlHeld, shift: Boolean = shiftHeld) {
        when {
            shift -> selectRangeTo(key)
            ctrl -> toggleSelection(key)
            else -> selectOnly(key)
        }
    }

    fun selectRelative(delta: Int) {
        val list = visibleItems
        if (list.isEmpty()) {
            selectOnly(null)
            return
        }
        val current = list.indexOfFirst { it.key == selectedKey }
        val next = when {
            current < 0 -> if (delta >= 0) 0 else list.lastIndex
            else -> (current + delta).coerceIn(0, list.lastIndex)
        }
        selectOnly(list[next].key)
    }

    fun selectFirst() = selectOnly(visibleItems.firstOrNull()?.key)

    fun selectLast() = selectOnly(visibleItems.lastOrNull()?.key)

    fun selectAll() {
        val keys = visibleItems.map { it.key }
        selectedKeys.clear()
        selectedKeys.addAll(keys)
        selectedKey = keys.firstOrNull()
    }

    fun typeAheadSelect(char: Char) {
        if (!char.isLetterOrDigit()) return
        val now = System.currentTimeMillis()
        if (now - typeAheadAt > 900) typeAhead = ""
        typeAheadAt = now
        typeAhead += char.lowercaseChar()
        val query = typeAhead
        val currentIndex = visibleItems.indexOfFirst { it.key == selectedKey }
        val ordered = if (currentIndex < 0) visibleItems else
            visibleItems.drop(currentIndex + 1) + visibleItems.take(currentIndex + 1)
        val match = ordered.firstOrNull { it.name.lowercase(Locale.ROOT).startsWith(query) }
            ?: visibleItems.firstOrNull { it.name.lowercase(Locale.ROOT).contains(query) }
        if (match != null) selectOnly(match.key)
    }

    fun openSelected() {
        selectedItem?.let { openItem(it) }
    }

    fun compressSelectedPaths() {
        if (isBusy) return
        val paths = selectedFileSystemPaths
        if (paths.isEmpty()) {
            toast("请先选择一个或多个文件/文件夹", ToastKind.INFO)
            return
        }
        openCompressDialog(paths)
    }

    fun copySelectedPath() {
        val path = selectedItem?.fsPath?.toString()
            ?: (location as? Location.Archive)?.let { loc ->
                val e = selectedItem?.entry?.path
                if (e.isNullOrBlank()) loc.archive.toString() else "${loc.archive}/$e"
            }
        if (path != null) {
            runCatching {
                java.awt.Toolkit.getDefaultToolkit().systemClipboard
                    .setContents(java.awt.datatransfer.StringSelection(path), null)
            }
            toast("路径已复制到剪贴板", ToastKind.SUCCESS)
        }
    }

    // ------------------------------------------------------------------ engine

    fun refreshEngine() {
        scope.launch {
            val status = withContext(Dispatchers.IO) { SevenZipEngine.locate(settings.customEngine) }
            engine = status
        }
    }

    // ------------------------------------------------------------------ navigation

    fun cancelPreparing() {
        if (!preparing) return
        prepSeq++
        prepJob?.cancel()
        prepJob = null
        prepService.cancelCurrent()
        preparing = false
        toast("已取消本次解压准备", ToastKind.WARNING)
    }

    private fun blockNavigationDuringTask(): Boolean {
        if (task == null && !preparing) return false
        toast(
            if (task != null) "当前有任务正在进行，请等待完成或先取消任务。"
            else "正在准备解压，请稍候…",
            ToastKind.WARNING
        )
        return true
    }

    fun navigateTo(target: Location, selectAfter: String? = null) {
        if (blockNavigationDuringTask()) return
        if (target == location) {
            pendingSelect = selectAfter
            loadCurrent()
            return
        }
        backStack.add(location)
        forwardStack.clear()
        location = target
        selectOnly(null)
        filter = ""
        pendingSelect = selectAfter
        if (target is Location.Archive) addRecent(target.archive)
        loadCurrent()
    }

    fun navigateToInput(raw: String): Boolean {
        if (blockNavigationDuringTask()) return false
        val cleaned = raw.trim().trim('"')
        if (cleaned.isEmpty()) return false
        val p = runCatching { Paths.get(cleaned) }.getOrNull()
        if (p == null) {
            toast("路径格式不正确", ToastKind.WARNING)
            return false
        }
        val abs = p.toAbsolutePath().normalize()
        if (!Files.exists(abs)) {
            toast("路径不存在：$abs", ToastKind.WARNING)
            return false
        }
        return when {
            Files.isDirectory(abs) -> {
                navigateTo(Location.Fs(abs))
                true
            }
            Formats.isArchiveName(abs.fileName?.toString() ?: "") -> {
                navigateTo(Location.Archive(abs))
                true
            }
            else -> {
                toast("该路径既不是文件夹，也不是支持的压缩包", ToastKind.WARNING)
                false
            }
        }
    }

    fun navigateToFs(dir: Path) = navigateTo(Location.Fs(dir.toAbsolutePath().normalize()))

    fun navigateToArchiveInner(archive: Path, innerDir: String) =
        navigateTo(Location.Archive(archive.toAbsolutePath().normalize(), innerDir.trim('/')))

    fun goBack() {
        if (blockNavigationDuringTask()) return
        if (backStack.isEmpty()) return
        val prev = backStack.removeAt(backStack.lastIndex)
        forwardStack.add(location)
        location = prev
        selectOnly(null)
        filter = ""
        pendingSelect = null
        loadCurrent()
    }

    fun goForward() {
        if (blockNavigationDuringTask()) return
        if (forwardStack.isEmpty()) return
        val next = forwardStack.removeAt(forwardStack.lastIndex)
        backStack.add(location)
        location = next
        selectOnly(null)
        filter = ""
        pendingSelect = null
        loadCurrent()
    }

    fun goUp() {
        when (val loc = location) {
            is Location.Fs -> {
                val parent = loc.dir.parent ?: return
                navigateTo(Location.Fs(parent))
            }
            is Location.Archive -> {
                val inner = loc.innerDir.trimEnd('/')
                if (inner.isNotEmpty()) {
                    val parentInner = inner.substringBeforeLast('/', "")
                    navigateTo(Location.Archive(loc.archive, if (parentInner.isEmpty()) "" else "$parentInner/"))
                } else {
                    val parent = loc.archive.parent ?: return
                    navigateTo(Location.Fs(parent))
                }
            }
        }
    }

    fun refresh() = loadCurrent()

    fun loadCurrent() {
        if (task != null || preparing) return
        val loc = location
        val seq = ++loadSeq
        loadJob?.cancel()
        listService.cancelCurrent()
        loading = true
        errorMessage = null
        if (loc !is Location.Archive) {
            currentListing = null
        }
        loadJob = scope.launch {
            val result = withContext(Dispatchers.IO) {
                try {
                    when (loc) {
                        is Location.Fs -> LoadResult.Success(buildFsItems(loc.dir), null)
                        is Location.Archive -> {
                            val key = archiveKey(loc.archive)
                            val pw = archivePasswords[key]
                            val listing = listService.list(loc.archive, pw)
                            loadedById[key] = listing
                            loadedWithPassword[key] = pw.orEmpty()
                            LoadResult.Success(buildArchiveItems(listing, loc.innerDir), listing)
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (t: Throwable) {
                    LoadResult.Failure(t)
                }
            }
            if (seq != loadSeq || location != loc) return@launch
            loading = false
            when (result) {
                is LoadResult.Success -> {
                    items = result.items
                    currentListing = result.listing
                    reconcileSelection(result.items.map { it.key }.toSet())
                    pendingSelect?.let { pending ->
                        pendingSelect = null
                        if (result.items.any { it.key == pending }) selectOnly(pending)
                    }
                }
                is LoadResult.Failure -> {
                    val err = result.error
                    items = emptyList()
                    currentListing = if (loc is Location.Archive) loadedById[archiveKey(loc.archive)] else null
                    if (err is ArchiveException && err.passwordRequired && loc is Location.Archive) {
                        errorMessage = "该压缩包已加密，需要输入正确密码后才能查看。"
                        promptPassword(
                            title = "需要密码",
                            hint = "“${loc.archive.fileName}”已加密，请输入打开密码。",
                            onSubmit = { entered ->
                                dialog = null
                                archivePasswords[archiveKey(loc.archive)] = entered
                                loadCurrent()
                            }
                        )
                    } else {
                        errorMessage = err.message ?: "无法读取当前位置"
                    }
                }
            }
        }
    }

    private fun buildFsItems(dir: Path): List<UiItem> {
        if (!Files.exists(dir)) throw ArchiveException("文件夹不存在：$dir")
        if (!Files.isDirectory(dir)) throw ArchiveException("不是文件夹：$dir")
        val children = Files.newDirectoryStream(dir).use { stream -> stream.toList() }
        return children.map { p ->
            val name = p.fileName?.toString() ?: p.toString()
            val isDir = Files.isDirectory(p)
            val size = if (isDir) 0L else runCatching { Files.size(p) }.getOrDefault(0L)
            val modified = runCatching { Files.getLastModifiedTime(p).toMillis() }.getOrNull()
            UiItem(
                key = p.toAbsolutePath().normalize().toString(),
                name = name,
                isDirectory = isDir,
                size = size,
                packedSize = null,
                modified = modified,
                typeLabel = Formats.typeLabel(name, isDir),
                kind = Formats.kindOf(name, isDir),
                isArchive = !isDir && Formats.isArchiveName(name),
                fsPath = p.toAbsolutePath().normalize()
            )
        }
    }

    private class DirAgg(val name: String, val key: String) {
        var totalSize: Long = 0
        var totalPacked: Long = 0
        var packedKnown: Boolean = true
        var modified: Long = 0
        var childCount: Int = 0
        var entry: ArchiveEntry? = null
    }

    private fun buildArchiveItems(listing: ArchiveListing, innerDir: String): List<UiItem> {
        val prefix = innerDir.trimEnd('/').let { if (it.isEmpty()) "" else "$it/" }
        val dirs = LinkedHashMap<String, DirAgg>()
        val files = ArrayList<UiItem>()
        val usedKeys = HashSet<String>()
        for (e in listing.entries) {
            val path = e.path
            if (prefix.isNotEmpty() && !path.startsWith(prefix)) continue
            val rest = if (prefix.isEmpty()) path else path.substring(prefix.length)
            if (rest.isEmpty()) continue
            val slash = rest.indexOf('/')
            if (slash >= 0) {
                val dirName = rest.substring(0, slash)
                val key = prefix + dirName + "/"
                val agg = dirs.getOrPut(key) { DirAgg(dirName, key) }
                if (e.isDirectory && rest.trimEnd('/') == dirName && agg.entry == null) agg.entry = e
                if (!e.isDirectory) {
                    agg.totalSize += e.size
                    if (e.packedSize == null) agg.packedKnown = false else agg.totalPacked += e.packedSize
                    agg.childCount++
                }
                if (e.modifiedMillis != null && e.modifiedMillis > agg.modified) agg.modified = e.modifiedMillis
            } else {
                if (e.isDirectory) {
                    val key = prefix + rest + "/"
                    val agg = dirs.getOrPut(key) { DirAgg(rest, key) }
                    if (agg.entry == null) agg.entry = e
                    if (e.modifiedMillis != null && e.modifiedMillis > agg.modified) agg.modified = e.modifiedMillis
                } else {
                    // Corrupt or merged archives can contain duplicate paths; keep UI keys unique
                    // so the lazy list never crashes on duplicate keys.
                    var uniqueKey = path
                    var suffix = 2
                    while (!usedKeys.add(uniqueKey)) {
                        uniqueKey = "$path#$suffix"
                        suffix++
                    }
                    files.add(
                        UiItem(
                            key = uniqueKey,
                            name = rest,
                            isDirectory = false,
                            size = e.size,
                            packedSize = e.packedSize,
                            modified = e.modifiedMillis,
                            typeLabel = Formats.typeLabel(rest, false),
                            kind = Formats.kindOf(rest, false),
                            isArchive = false,
                            entry = e
                        )
                    )
                }
            }
        }
        val dirItems = dirs.values.map { agg ->
            val modified = agg.modified.takeIf { it > 0 }
            val dirPath = agg.key.trimEnd('/')
            val dirEntry = agg.entry ?: ArchiveEntry(
                path = dirPath,
                rawPath = dirPath,
                isDirectory = true,
                size = 0L,
                packedSize = null,
                modifiedMillis = modified,
                attributes = "",
                encrypted = false,
                crc = null,
                method = null
            )
            UiItem(
                key = agg.key,
                name = agg.name,
                isDirectory = true,
                size = agg.totalSize,
                packedSize = if (agg.packedKnown) agg.totalPacked else null,
                modified = modified,
                typeLabel = if (agg.childCount > 0) "文件夹 · ${agg.childCount} 项" else "文件夹",
                kind = FileKind.FOLDER,
                isArchive = false,
                childCount = agg.childCount,
                entry = dirEntry
            )
        }
        return dirItems + files
    }

    // ------------------------------------------------------------------ opening items

    fun openItem(item: UiItem) {
        if (isBusy) return
        val loc = location
        if (item.isDirectory) {
            when (loc) {
                is Location.Fs -> item.fsPath?.let { navigateTo(Location.Fs(it)) }
                is Location.Archive -> {
                    val inner = item.key.trimEnd('/')
                    navigateTo(Location.Archive(loc.archive, "$inner/"))
                }
            }
            return
        }
        when (loc) {
            is Location.Fs -> {
                val p = item.fsPath ?: return
                if (item.isArchive) {
                    navigateTo(Location.Archive(p))
                } else {
                    if (!FilePickers.openInSystem(p)) toast("无法调用系统程序打开该文件", ToastKind.WARNING)
                }
            }
            is Location.Archive -> {
                if (item.entry != null) previewEntry(loc.archive, item.entry)
            }
        }
    }

    fun handleOpenFiles(paths: List<Path>) {
        if (dialog != null) return
        if (task != null || preparing) {
            toast(
                if (task != null) "当前有任务正在进行，请完成后再试。" else "正在准备解压，请稍候再试。",
                ToastKind.WARNING
            )
            return
        }
        val existing = paths.map { it.toAbsolutePath().normalize() }.distinct().filter { Files.exists(it) }
        if (existing.isEmpty()) return
        if (existing.size == 1) {
            val p = existing[0]
            when {
                Files.isDirectory(p) -> navigateTo(Location.Fs(p))
                Formats.isArchiveName(p.fileName?.toString() ?: "") -> navigateTo(Location.Archive(p))
                else -> openCompressDialog(listOf(p))
            }
            return
        }
        openCompressDialog(existing)
    }

    // ------------------------------------------------------------------ dialogs / toast helpers

    private fun scheduleToastDismiss(kind: ToastKind) {
        toastJob?.cancel()
        if (kind == ToastKind.ERROR) return
        val current = toast ?: return
        toastJob = scope.launch {
            var remaining = if (kind == ToastKind.WARNING) 6000L else 4200L
            while (remaining > 0) {
                delay(200)
                // Pause the countdown while a modal dialog hides the toast, so it is still
                // visible for its full duration after the dialog closes.
                if (dialog != null) {
                    if (toast !== current) return@launch
                    continue
                }
                remaining -= 200
            }
            if (toast === current) toast = null
        }
    }

    fun toast(
        text: String,
        kind: ToastKind = ToastKind.INFO,
        actionLabel: String? = null,
        onAction: (() -> Unit)? = null
    ) {
        val message = ToastMessage(text, kind, actionLabel, onAction)
        toast = message
        scheduleToastDismiss(kind)
    }

    fun setToastHovered(hovered: Boolean) {
        val current = toast ?: return
        if (hovered) {
            toastJob?.cancel()
        } else {
            scheduleToastDismiss(current.kind)
        }
    }

    fun dismissToast() {
        toastJob?.cancel()
        toast = null
    }

    fun showAlert(title: String, message: String, details: String? = null) {
        dialog = AppDialog.Alert(title, message, details)
    }

    fun closeDialog() {
        themePreview = null
        I18n.current = settings.language
        dialogEnterHandler = null
        dialog = null
    }

    private fun promptPassword(title: String, hint: String, onSubmit: (String) -> Unit) {
        dialog = AppDialog.Password(title, hint, onSubmit)
    }

    fun showAbout() {
        dialog = AppDialog.About
    }

    fun showSettings() {
        dialog = AppDialog.Settings(settings)
    }

    fun saveSettings(newSettings: AppSettings) {
        val current = settings
        // Settings dialog edits preferences only; keep window bounds, recent files and column
        // widths that may have been updated in the background while the dialog was open.
        val merged = newSettings.copy(
            recent = current.recent,
            windowWidth = current.windowWidth,
            windowHeight = current.windowHeight,
            windowX = current.windowX,
            windowY = current.windowY,
            windowMaximized = current.windowMaximized,
            colSizeWidth = current.colSizeWidth,
            colPackedWidth = current.colPackedWidth,
            colTypeWidth = current.colTypeWidth,
            colDateWidth = current.colDateWidth
        )
        val engineChanged = merged.customEngine != current.customEngine
        settings = merged
        I18n.current = merged.language
        themePreview = null
        val saved = store.save(merged)
        if (engineChanged) refreshEngine()
        if (saved) toast("设置已保存", ToastKind.SUCCESS)
        else toast("设置已在本次运行中生效，但写入磁盘失败，请检查磁盘空间或权限。", ToastKind.WARNING)
    }

    fun previewTheme(mode: ThemeMode) {
        themePreview = mode
    }

    fun setTheme(mode: ThemeMode) {
        if (settings.theme == mode) return
        val updated = settings.copy(theme = mode)
        settings = updated
        store.save(updated)
    }

    fun saveWindowBounds(width: Int, height: Int, x: Int, y: Int, maximized: Boolean) {
        if (width <= 0 || height <= 0) return
        val updated = if (maximized) {
            settings.copy(windowMaximized = true)
        } else {
            settings.copy(
                windowWidth = width,
                windowHeight = height,
                windowX = x,
                windowY = y,
                windowMaximized = false
            )
        }
        if (updated != settings) {
            settings = updated
            store.save(updated)
        }
    }

    fun updateColumnWidth(column: String, width: Int, persist: Boolean = false) {
        val clamped = width.coerceIn(72, 260)
        val updated = when (column) {
            "size" -> settings.copy(colSizeWidth = clamped)
            "packed" -> settings.copy(colPackedWidth = clamped)
            "type" -> settings.copy(colTypeWidth = clamped)
            "date" -> settings.copy(colDateWidth = clamped)
            else -> return
        }
        settings = updated
        if (persist) store.save(updated)
    }

    // ------------------------------------------------------------------ compress

    private fun nextAvailablePath(baseDir: Path, baseName: String, ext: String): Path {
        var candidate = baseDir.resolve("$baseName.$ext")
        var index = 1
        while (Files.exists(candidate) || Files.exists(baseDir.resolve(candidate.fileName.toString() + ".001"))) {
            candidate = baseDir.resolve("$baseName ($index).$ext")
            index++
        }
        return candidate
    }

    fun openCompressDialog(sources: List<Path>) {
        if (task != null || preparing) return
        val abs = sources.map { it.toAbsolutePath().normalize() }.distinct().filter { Files.exists(it) }
        if (abs.isEmpty()) {
            toast("所选项目不存在", ToastKind.WARNING)
            return
        }
        val currentDir = when (val loc = location) {
            is Location.Fs -> loc.dir
            is Location.Archive -> loc.archive.parent ?: Paths.get(".").toAbsolutePath().normalize()
        }
        val baseDir = if (abs.size == 1) abs[0].parent ?: currentDir else currentDir
        val defaultName = if (abs.size == 1) {
            val fileName = abs[0].fileName?.toString() ?: I18n.translate("压缩包")
            val stem = Formats.stripArchiveExtension(fileName)
            val suffix = if (!abs[0].toFile().isDirectory && Formats.isArchiveName(fileName)) I18n.translate("_压缩") else ""
            (stem + suffix).ifBlank { I18n.translate("压缩包") }
        } else {
            I18n.translate("压缩包_") + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        }
        val fmt = settings.defaultFormat
        val out = nextAvailablePath(baseDir, defaultName, fmt.ext)
        dialog = AppDialog.Compress(
            sources = abs,
            form = CompressForm(
                output = out.toString(),
                format = fmt,
                level = settings.defaultLevel,
                encryptNames = false
            )
        )
    }

    fun resolveCompressOutput(rawOutput: String): Path? {
        val raw = rawOutput.trim()
        if (raw.isEmpty()) return null
        return try {
            val p = Paths.get(raw)
            if (p.isAbsolute) p.normalize() else {
                val base = when (val loc = location) {
                    is Location.Fs -> loc.dir
                    is Location.Archive -> loc.archive.parent ?: Paths.get(".").toAbsolutePath().normalize()
                }
                base.resolve(p).normalize()
            }
        } catch (_: Exception) {
            null
        }
    }

    fun compressValidationError(sources: List<Path>, form: CompressForm): String? {
        val rawOutput = form.output.trim()
        if (rawOutput.isEmpty()) return "请填写输出压缩包的保存路径。"
        val outPath = resolveCompressOutput(rawOutput) ?: return "输出路径格式不正确，请检查后重新填写。"
        if (Files.isDirectory(outPath)) return "输出路径是一个文件夹，请填写完整的压缩包文件名。"
        val parent = outPath.parent
        if (parent == null || !Files.exists(parent) || !Files.isDirectory(parent)) {
            return "保存文件夹不存在：${parent ?: outPath}，请先创建或更换保存位置。"
        }
        if (!Files.isWritable(parent)) return "保存文件夹不可写，请更换输出位置：$parent"
        PathPreflight.directoryWritable(parent)?.let { return it }
        val absSources = sources.map { it.toAbsolutePath().normalize() }.distinct()
        if (absSources.isEmpty()) return "没有选择要压缩的文件或文件夹。"
        val withExt = withExtension(outPath, form.format)
        if (Files.isDirectory(withExt)) return "输出位置已存在同名文件夹：$withExt，请更换文件名。"
        PathPreflight.outputWritable(withExt)?.let { return it }
        if (absSources.any { it == withExt }) return "输出文件不能和要压缩的源文件相同。"
        if (absSources.any { src -> Files.isDirectory(src) && withExt.startsWith(src) }) {
            return "输出文件不能保存在要压缩的文件夹内部，请选择其他保存位置。"
        }
        val mixedDirs = absSources.mapNotNull { it.parent }.distinct().size > 1
        if (mixedDirs) {
            fun key(p: Path): String {
                val n = p.fileName?.toString().orEmpty()
                return if (Platform.isWindows) n.lowercase(Locale.ROOT) else n
            }
            val duplicate = absSources.groupBy(::key).values.firstOrNull { it.size > 1 }
            if (duplicate != null) {
                return "所选项目来自不同文件夹，但存在同名项目“${duplicate.first().fileName}”。请重命名其中一个后再压缩，或分别压缩。"
            }
        }
        if (form.password != form.confirmPassword) return "两次输入的密码不一致，请重新输入。"
        if (form.format == ArchiveFormat.SEVEN_ZIP) {
            val rawVolume = form.volumeSizeMb.trim()
            if (rawVolume.isNotEmpty()) {
                val volume = rawVolume.toIntOrNull()
                if (volume == null || volume < 1 || volume > 65536) return "分卷大小请输入 1 ~ 65536 之间的整数（单位 MB）。"
                if (mixedDirs) {
                    return "分卷压缩暂不支持跨文件夹或跨磁盘选择，请选择同一文件夹下的项目，或不设置分卷大小。"
                }
            }
        }
        return null
    }

    private fun describeExistingForConfirm(out: Path): Pair<Path, String> {
        val main = if (Files.isRegularFile(out)) out else out.resolveSibling(out.fileName.toString() + ".001")
        val size = runCatching { Files.size(main) }.getOrDefault(0L)
        val mtime = runCatching { Files.getLastModifiedTime(main).toMillis() }.getOrNull()
        // Build from separately localized pieces so the user's path never passes through translation.
        val text = buildString {
            append(I18n.translate("目标文件已存在，是否覆盖？\n\n"))
            append(main.toAbsolutePath().normalize())
            append(I18n.translate("\n大小：")).append(Formats.formatSize(size))
            append(I18n.translate(" · 修改时间：")).append(Formats.formatDate(mtime))
        }
        return main to text
    }

    fun startCompress(sources: List<Path>, form: CompressForm) {
        val validation = compressValidationError(sources, form)
        if (validation != null) {
            showAlert("无法压缩", I18n.translate(validation))
            return
        }
        val outPath = resolveCompressOutput(form.output) ?: return
        val rawVolume = form.volumeSizeMb.trim().ifEmpty { null }
        val volume = rawVolume?.toIntOrNull()
        val options = CompressionOptions(
            format = form.format,
            level = form.level,
            password = form.password.takeIf { it.isNotEmpty() },
            encryptNames = form.encryptNames,
            volumeSizeMb = if (form.format == ArchiveFormat.SEVEN_ZIP) volume else null
        )
        val out = withExtension(outPath, form.format)
        val existingFirstVolume = out.resolveSibling(out.fileName.toString() + ".001")
        val hasExisting = Files.exists(out) || (options.volumeSizeMb != null && Files.exists(existingFirstVolume))
        if (hasExisting) {
            val (_, message) = describeExistingForConfirm(out)
            dialog = AppDialog.Confirm(
                title = "覆盖文件",
                message = message,
                confirmLabel = "覆盖",
                danger = true,
                onConfirm = {
                    dialog = null
                    doCompress(sources, out, options)
                }
            )
        } else {
            dialog = null
            doCompress(sources, out, options)
        }
    }

    private fun withExtension(out: Path, format: ArchiveFormat): Path {
        val name = out.fileName?.toString().orEmpty()
        val lower = name.lowercase(Locale.ROOT)
        val ext = format.ext
        val known = listOf(".zip", ".7z")
        val newName = when {
            lower.endsWith(".$ext") -> name
            known.any { lower.endsWith(it) } -> name.substringBeforeLast('.') + ".$ext"
            else -> "$name.$ext"
        }
        return out.resolveSibling(newName)
    }

    private fun outputDisplaySize(out: Path, isVolume: Boolean): Long {
        if (!isVolume) return runCatching { Files.size(out) }.getOrDefault(0L)
        val prefix = out.fileName.toString() + "."
        val dir = out.parent ?: return 0L
        return runCatching {
            Files.list(dir).use { stream ->
                stream.filter { it.fileName.toString().startsWith(prefix) }.toList()
            }.sumOf { runCatching { Files.size(it) }.getOrDefault(0L) }
        }.getOrDefault(0L)
    }

    private fun doCompress(sources: List<Path>, out: Path, options: CompressionOptions) {
        if (task != null) return
        val outKey = archiveKey(out)
        loadedById.remove(outKey)
        loadedWithPassword.remove(outKey)
        val isVolume = options.volumeSizeMb != null
        val outputArtifact = if (isVolume) out.resolveSibling(out.fileName.toString() + ".001") else out
        runTask(
            title = "正在压缩",
            subtitle = out.fileName?.toString() ?: I18n.translate("压缩包"),
            block = { progress ->
                taskService.compress(out, sources, options, password = options.password, replaceExisting = true, onProgress = progress)
            },
            onSuccess = {
                addRecent(outputArtifact)
                val size = outputDisplaySize(out, isVolume)
                val label = if (isVolume) I18n.translate("${out.fileName} 分卷") else out.fileName.toString()
                val seconds = (lastTaskElapsedMs / 1000).coerceAtLeast(1)
                toast(
                    "压缩完成：$label（${Formats.formatSize(size)}，${seconds} 秒）",
                    ToastKind.SUCCESS,
                    actionLabel = "打开目录",
                    onAction = { FilePickers.openInSystem(out.parent ?: out) }
                )
                val loc = location
                when {
                    loc is Location.Fs && out.parent == loc.dir -> {
                        pendingSelect = outputArtifact.toString()
                        loadCurrent()
                    }
                    loc is Location.Archive && archiveKey(loc.archive) == outKey -> loadCurrent()
                }
            },
            onError = { message ->
                showAlert("压缩失败", message, I18n.translate("请检查输出目录是否可写、文件是否被占用，以及是否有足够磁盘空间。"))
            }
        )
    }

    fun addToCurrentArchive() {
        if (isBusy) return
        val loc = location as? Location.Archive ?: return
        val archive = loc.archive
        val ext = Formats.extensionOf(archive.fileName?.toString() ?: "")
        if (ext != "zip" && ext != "7z") {
            toast("仅支持向 ZIP / 7Z 压缩包内追加文件", ToastKind.WARNING)
            return
        }
        val files = FilePickers.pickFiles(
            parent = window,
            title = "选择要添加到 ${archive.fileName} 的文件",
            startDir = archive.parent,
            multi = true,
            directories = true,
            files = true
        )
        if (files.isEmpty()) return
        val key = archiveKey(archive)
        val pw = archivePasswords[key]
        val listing = currentListing ?: loadedById[key]
        fun proceed(usablePw: String?) {
            val existingPaths = listing?.entries?.map { it.path.replace('\\', '/').trimEnd('/') }.orEmpty()
            val addedNames = files.mapNotNull { it.fileName?.toString() }.distinct()
            val collisions = addedNames.filter { name ->
                existingPaths.any { path -> path == name || path.startsWith("$name/") }
            }
            if (collisions.isNotEmpty()) {
                val message = I18n.translate("压缩包中已存在以下同名项目：\n\n") +
                    collisions.joinToString("\n") { "• $it" } +
                    I18n.translate("\n\n继续添加将替换这些同名条目，是否继续？")
                dialog = AppDialog.Confirm(
                    title = "覆盖压缩包内条目",
                    message = message,
                    confirmLabel = "覆盖并添加",
                    danger = true,
                    onConfirm = {
                        dialog = null
                        appendFilesToArchive(archive, files, usablePw)
                    }
                )
            } else {
                appendFilesToArchive(archive, files, usablePw)
            }
        }
        if (pw.isNullOrEmpty() && listing?.entries?.any { it.encrypted } == true) {
            promptPassword("需要密码", "该压缩包已加密，请输入密码后再添加文件。", onSubmit = { entered ->
                dialog = null
                archivePasswords[key] = entered
                proceed(entered)
            })
            return
        }
        proceed(pw)
    }

    private fun appendFilesToArchive(archive: Path, files: List<Path>, password: String?) {
        val format = if (Formats.extensionOf(archive.fileName?.toString() ?: "") == "7z") ArchiveFormat.SEVEN_ZIP else ArchiveFormat.ZIP
        val options = CompressionOptions(
            format = format,
            level = settings.defaultLevel,
            password = password?.takeIf { it.isNotEmpty() },
            encryptNames = format == ArchiveFormat.SEVEN_ZIP,
            volumeSizeMb = null
        )
        val key = archiveKey(archive)
        loadedById.remove(key)
        loadedWithPassword.remove(key)
        runTask(
            title = "正在添加到压缩包",
            subtitle = archive.fileName?.toString() ?: "",
            block = { progress ->
                taskService.compress(archive, files, options, password = password, replaceExisting = false, onProgress = progress)
            },
            onSuccess = {
                toast("已添加 ${files.size} 个项目到 ${archive.fileName}", ToastKind.SUCCESS)
                loadCurrent()
            },
            onPasswordError = {
                archivePasswords.remove(key)
                promptPassword("密码错误", "无法写入加密压缩包，请重新输入密码。", onSubmit = { entered ->
                    archivePasswords[key] = entered
                    dialog = null
                    appendFilesToArchive(archive, files, entered)
                })
            },
            onError = { showAlert("添加失败", it) }
        )
    }

    // ------------------------------------------------------------------ extract

    fun openExtractDialog(archive: Path) {
        if (task != null || preparing) return
        val key = archiveKey(archive)
        val parent = archive.toAbsolutePath().normalize().parent ?: Paths.get(".").toAbsolutePath().normalize()
        val base = Formats.stripArchiveExtension(archive.fileName?.toString() ?: "解压文件").ifBlank { "解压文件" }
        val defaultDest = parent.resolve(base)
        dialog = AppDialog.Extract(
            archive = archive,
            destination = defaultDest,
            password = archivePasswords[key].orEmpty(),
            overwrite = false,
            openAfter = settings.openAfterExtract
        )
    }

    fun cancelConflictCheck() {
        conflictService.cancelCurrent()
    }

    suspend fun countConflicts(archive: Path, destination: Path, password: String, overwrite: Boolean): Int {
        if (!overwrite) return 0
        return withContext(Dispatchers.IO) {
            try {
                conflictService.cancelCurrent()
                val destAbs = destination.toAbsolutePath().normalize()
                val key = archiveKey(archive)
                val pw = password.takeIf { it.isNotEmpty() } ?: archivePasswords[key]
                val cached = loadedById[key]?.takeIf { loadedWithPassword[key].orEmpty() == pw.orEmpty() }
                val listing = cached ?: conflictService.list(archive, pw).also {
                    loadedById[key] = it
                    loadedWithPassword[key] = pw.orEmpty()
                }
                if (!Files.isDirectory(destAbs)) return@withContext 0
                listing.entries.count { e ->
                    val target = runCatching {
                        val rel = Paths.get(e.path.replace('\\', '/'))
                        if (rel.isAbsolute) return@runCatching null
                        destAbs.resolve(rel).normalize().takeIf { it.startsWith(destAbs) }
                    }.getOrNull() ?: return@count false
                    if (e.isDirectory) Files.exists(target) && !Files.isDirectory(target)
                    else Files.exists(target)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                // -1 means "could not determine"; the UI asks for a generic overwrite confirmation
                // instead of silently assuming there are no conflicts.
                -1
            }
        }
    }

    fun requestExtractFromDialog(
        archive: Path,
        destination: Path,
        password: String,
        overwrite: Boolean,
        conflictCount: Int = 0,
        openAfter: Boolean = settings.openAfterExtract
    ) {
        if (task != null) return
        val destAbs = destination.toAbsolutePath().normalize()
        if (Files.exists(destAbs) && !Files.isDirectory(destAbs)) {
            dialog = AppDialog.Extract(archive, destination, password, overwrite, openAfter)
            toast("解压目标是一个文件，请选择文件夹或更改目标路径。", ToastKind.ERROR)
            return
        }
        PathPreflight.directoryWritable(destAbs)?.let { error ->
            dialog = AppDialog.Extract(archive, destination, password, overwrite, openAfter)
            toast(error, ToastKind.ERROR)
            return
        }
        if (overwrite && conflictCount != 0) {
            val detail = if (conflictCount > 0) {
                I18n.translate("目标文件夹中已有 $conflictCount 个同名项目，继续解压将覆盖它们。")
            } else {
                I18n.translate("暂时无法确认目标文件夹中的同名项目（压缩包可能需要密码或无法读取）。继续解压仍会覆盖同名内容。")
            }
            dialog = AppDialog.Confirm(
                title = "确认覆盖文件",
                message = I18n.translate("$detail\n\n目标：$destAbs"),
                confirmLabel = "覆盖并解压",
                danger = true,
                onConfirm = {
                    dialog = null
                    startExtract(archive, destAbs, overwrite, password.takeIf { it.isNotEmpty() }, openAfter)
                }
            )
        } else {
            dialog = null
            startExtract(archive, destAbs, overwrite, password.takeIf { it.isNotEmpty() }, openAfter)
        }
    }

    fun startExtract(archive: Path, destination: Path, overwrite: Boolean, password: String?, openAfter: Boolean = settings.openAfterExtract) {
        if (task != null) return
        val key = archiveKey(archive)
        val pw = password?.takeIf { it.isNotEmpty() } ?: archivePasswords[key]
        prepareExtraction(
            archive = archive,
            password = pw,
            onReady = { usablePw -> doExtract(archive, destination, overwrite, usablePw, openAfter) }
        )
    }

    fun oneClickExtract() {
        if (isBusy) return
        val target = archiveTarget
        if (target == null) {
            toast("请先选择一个压缩包", ToastKind.WARNING)
            return
        }
        startSmartExtract(target)
    }

    fun startSmartExtract(archive: Path, password: String? = null) {
        if (task != null) return
        val key = archiveKey(archive)
        val pw = password?.takeIf { it.isNotEmpty() } ?: archivePasswords[key]
        prepareExtraction(
            archive = archive,
            password = pw,
            onReady = { usablePw -> doSmartExtract(archive, usablePw) }
        )
    }

    private fun formatSafetyIssues(issues: List<com.looomix.zip361.core.SafetyIssue>): String =
        issues.joinToString("\n\n") { issue ->
            "• ${I18n.translate(issue.title)}\n${I18n.translate(issue.detail)}"
        }

    private fun prepareExtraction(
        archive: Path,
        password: String?,
        onReady: (String?) -> Unit
    ) {
        if (!Files.isRegularFile(archive)) {
            showAlert("无法解压", I18n.translate("压缩包不存在：$archive"))
            return
        }
        if (task != null) return
        val key = archiveKey(archive)
        val pwKey = password.orEmpty()
        val seq = ++prepSeq
        prepJob?.cancel()
        prepService.cancelCurrent()
        preparing = true
        prepJob = scope.launch {
            try {
                val prep = withContext(Dispatchers.IO) {
                    try {
                        // Always list fresh before extraction: the safety report must describe the
                        // archive as it exists on disk right now, not a possibly stale cached listing.
                        val listing = prepService.list(archive, password).also {
                            loadedById[key] = it
                            loadedWithPassword[key] = pwKey
                        }
                        if (password.isNullOrEmpty() && listing.entries.any { it.encrypted }) {
                            PrepResult.NeedPassword(wrong = false)
                        } else {
                            PrepResult.Ready(prepService.inspectSafety(listing.entries), password)
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: ArchiveException) {
                        if (e.passwordRequired) {
                            loadedById.remove(key)
                            loadedWithPassword.remove(key)
                            if (!password.isNullOrEmpty()) archivePasswords.remove(key)
                            PrepResult.NeedPassword(wrong = !password.isNullOrEmpty())
                        } else {
                            PrepResult.Failed(e.message ?: "无法读取压缩包")
                        }
                    } catch (t: Throwable) {
                        PrepResult.Failed(t.message ?: "无法读取压缩包")
                    }
                }
                if (seq != prepSeq || task != null) return@launch
                if (dialog != null) {
                    // Another dialog opened while the archive was being inspected; do not
                    // overwrite it with extraction prompts.
                    toast("解压准备期间已打开其他窗口，本次解压已取消，请关闭后重试。", ToastKind.WARNING)
                    return@launch
                }
                preparing = false
                when (prep) {
                    is PrepResult.NeedPassword -> {
                        val title = if (prep.wrong) "密码错误" else "需要密码"
                        val hint = if (prep.wrong) {
                            "密码不正确，请重新输入“${archive.fileName}”的密码。"
                        } else {
                            "“${archive.fileName}”已加密，请输入密码。"
                        }
                        promptPassword(title, hint, onSubmit = { entered ->
                            dialog = null
                            archivePasswords[key] = entered
                            // Re-run preparation with the entered password so password-protected
                            // archives still go through path/bomb safety checks before extraction.
                            prepareExtraction(archive, entered, onReady)
                        })
                    }
                    is PrepResult.Failed -> showAlert("无法解压", I18n.translate(prep.message))
                    is PrepResult.Ready -> when {
                        prep.report.hasFatal -> {
                            showAlert(
                                "已阻止不安全的解压",
                                I18n.translate("该压缩包包含可能危害系统安全的路径或异常结构，361Zip 已阻止本次解压。"),
                                formatSafetyIssues(prep.report.fatals)
                            )
                        }
                        prep.report.warnings.isNotEmpty() -> {
                            dialog = AppDialog.Confirm(
                                title = "安全提示",
                                message = formatSafetyIssues(prep.report.warnings) + I18n.translate("\n\n确定仍要继续吗？"),
                                confirmLabel = "仍要继续",
                                danger = false,
                                onConfirm = {
                                    dialog = null
                                    if (task == null) onReady(prep.password)
                                }
                            )
                        }
                        else -> onReady(prep.password)
                    }
                }
            } finally {
                if (seq == prepSeq) preparing = false
            }
        }
    }

    private fun doExtract(archive: Path, destination: Path, overwrite: Boolean, password: String?, openAfter: Boolean = settings.openAfterExtract) {
        if (task != null) return
        val key = archiveKey(archive)
        val destAbs = destination.toAbsolutePath().normalize()
        runTask(
            title = "正在解压",
            subtitle = archive.fileName?.toString() ?: "",
            block = { progress ->
                taskService.extract(archive, destAbs, overwrite, password, progress)
            },
            onSuccess = {
                val seconds = (lastTaskElapsedMs / 1000).coerceAtLeast(1)
                toast(
                    "解压完成，用时 ${seconds} 秒：${destAbs.fileName ?: destAbs}",
                    ToastKind.SUCCESS,
                    actionLabel = "打开文件夹",
                    onAction = { FilePickers.openInSystem(destAbs) }
                )
                if (openAfter) FilePickers.openInSystem(destAbs)
                val loc = location
                if (loc is Location.Fs && loc.dir == destAbs.parent) {
                    val targetDir = if (destAbs == loc.dir) loc.dir else destAbs
                    if (targetDir != loc.dir) navigateTo(Location.Fs(targetDir)) else loadCurrent()
                }
            },
            onPasswordError = {
                archivePasswords.remove(key)
                loadedById.remove(key)
                loadedWithPassword.remove(key)
                promptPassword("密码错误", "请重新输入“${archive.fileName}”的解压密码。", onSubmit = { entered ->
                    dialog = null
                    archivePasswords[key] = entered
                    doExtract(archive, destAbs, overwrite, entered, openAfter)
                })
            },
            onError = { message -> showAlert("解压失败", message) }
        )
    }

    private fun doSmartExtract(archive: Path, password: String?) {
        if (task != null) return
        val key = archiveKey(archive)
        var finalDest: Path? = null
        runTask(
            title = "正在一键智能解压",
            subtitle = archive.fileName?.toString() ?: "",
            block = { progress ->
                val pair = taskService.extractSmart(archive, password, progress)
                finalDest = pair.first
            },
            onSuccess = {
                val dest = finalDest
                if (dest != null) {
                    val seconds = (lastTaskElapsedMs / 1000).coerceAtLeast(1)
                    toast(
                        "智能解压完成，用时 ${seconds} 秒",
                        ToastKind.SUCCESS,
                        actionLabel = "打开文件夹",
                        onAction = { FilePickers.openInSystem(dest) }
                    )
                    if (settings.openAfterExtract) FilePickers.openInSystem(dest)
                    val parent = dest.parent
                    if (parent != null) {
                        val current = location
                        if (current is Location.Fs && current.dir == parent) {
                            pendingSelect = dest.toString()
                            loadCurrent()
                        } else {
                            // Navigate first, then request selection; navigateTo otherwise clears
                            // any ambient pendingSelect before loading the new folder.
                            navigateTo(Location.Fs(parent), selectAfter = dest.toString())
                        }
                    }
                }
            },
            onPasswordError = {
                archivePasswords.remove(key)
                loadedById.remove(key)
                loadedWithPassword.remove(key)
                promptPassword("密码错误", "请重新输入“${archive.fileName}”的解压密码。", onSubmit = { entered ->
                    dialog = null
                    archivePasswords[key] = entered
                    doSmartExtract(archive, entered)
                })
            },
            onError = { message -> showAlert("智能解压失败", message) }
        )
    }

    // ------------------------------------------------------------------ test / delete / info / preview

    fun testArchive(target: Path? = archiveTarget) {
        if (isBusy) return
        if (target == null) {
            toast("请先选择一个压缩包", ToastKind.WARNING)
            return
        }
        val key = archiveKey(target)
        val pw = archivePasswords[key]
        runTask(
            title = "正在测试压缩包",
            subtitle = target.fileName?.toString() ?: "",
            block = { progress -> taskService.test(target, pw, progress) },
            onSuccess = { toast("测试完成：压缩包完整无损", ToastKind.SUCCESS) },
            onPasswordError = {
                archivePasswords.remove(key)
                promptPassword("需要密码", "“${target.fileName}”已加密，请输入密码后测试。", onSubmit = { entered ->
                    dialog = null
                    archivePasswords[key] = entered
                    testArchive(target)
                })
            },
            onError = { message -> showAlert("测试失败", I18n.translate("压缩包可能已损坏或数据不完整。"), message) }
        )
    }

    fun deleteSelected() {
        if (isBusy) return
        val loc = location as? Location.Archive ?: return
        val ext = Formats.extensionOf(loc.archive.fileName?.toString() ?: "")
        if (ext != "zip" && ext != "7z") {
            toast("仅支持删除 ZIP / 7Z 压缩包内的条目，其他格式请解压后重新压缩。", ToastKind.WARNING)
            return
        }
        val targets = selectedItems.filter { it.entry != null }
        if (targets.isEmpty()) return
        val entries = targets.mapNotNull { it.entry }
        if (settings.confirmDelete) {
            val archiveName = loc.archive.fileName?.toString() ?: loc.archive.toString()
            val message = if (entries.size == 1) {
                val item = targets[0]
                buildString {
                    append(I18n.translate("确定要从 “$archiveName” 中删除 “${item.name}” 吗？"))
                    if (item.isDirectory) append(I18n.translate("\n该文件夹及其中的所有内容都会被删除。"))
                    append(I18n.translate("\n此操作不可撤销。"))
                }
            } else {
                val head = I18n.translate("确定要从 “$archiveName” 中删除以下 ${entries.size} 个项目吗？") + "\n\n"
                val list = entries.take(12).joinToString("\n") { "• ${it.path.substringAfterLast('/')}" }
                val more = if (entries.size > 12) "\n…" else ""
                val folderNote = if (entries.any { it.isDirectory }) {
                    "\n" + I18n.translate("所选项目中的文件夹及其中的所有内容都会被删除。")
                } else ""
                head + list + more + folderNote + I18n.translate("\n此操作不可撤销。")
            }
            dialog = AppDialog.Confirm(
                title = "删除压缩包内的项目",
                message = message,
                confirmLabel = "删除",
                danger = true,
                onConfirm = {
                    dialog = null
                    doDelete(loc.archive, entries)
                }
            )
        } else {
            doDelete(loc.archive, entries)
        }
    }

    private fun doDelete(archive: Path, entries: List<ArchiveEntry>) {
        if (entries.isEmpty()) return
        val key = archiveKey(archive)
        val pw = archivePasswords[key]
        val single = entries.size == 1
        val displayName = if (single) entries[0].path.substringAfterLast('/')
        else I18n.translate("${entries.size} 个项目")
        loadedById.remove(key)
        loadedWithPassword.remove(key)
        runTask(
            title = "正在删除条目",
            subtitle = displayName,
            block = { progress -> taskService.deleteEntries(archive, entries, pw, progress) },
            onSuccess = {
                if (single) toast("已删除 “${entries[0].path}”", ToastKind.SUCCESS)
                else toast("已删除 ${entries.size} 个项目", ToastKind.SUCCESS)
                selectOnly(null)
                pendingSelect = null
                loadCurrent()
            },
            onPasswordError = {
                archivePasswords.remove(key)
                promptPassword("密码错误", "修改加密压缩包需要正确密码，请重新输入。", onSubmit = { entered ->
                    dialog = null
                    archivePasswords[key] = entered
                    doDelete(archive, entries)
                })
            },
            onError = { message -> showAlert("删除失败", message) }
        )
    }

    fun showInfo() {
        val loc = location
        val sel = selectedItem
        when {
            loc is Location.Archive && sel?.entry != null -> {
                val e = sel.entry
                val rows = ArrayList<Pair<String, String>>()
                fun add(label: String, value: String) { rows += I18n.translate(label) to value }
                add("名称", sel.name)
                add("压缩包内路径", e.path)
                add("类型", if (e.isDirectory) I18n.translate("文件夹") else I18n.translate(Formats.typeLabel(sel.name, false)))
                if (!e.isDirectory) {
                    add("原始大小", Formats.formatSize(e.size))
                    e.packedSize?.let { add("压缩后大小", Formats.formatSize(it)) }
                }
                add("修改时间", Formats.formatDate(e.modifiedMillis))
                add("是否加密", I18n.translate(if (e.encrypted) "是" else "否"))
                e.crc?.let { add("CRC32", it) }
                e.method?.let { add("压缩方法", it) }
                if (e.attributes.isNotBlank()) add("属性", e.attributes)
                dialog = AppDialog.Info(sel.name, "压缩包条目信息", rows)
            }
            loc is Location.Archive -> {
                val listing = currentListing
                val archive = loc.archive
                val rows = ArrayList<Pair<String, String>>()
                fun add(label: String, value: String) { rows += I18n.translate(label) to value }
                add("文件名", archive.fileName?.toString() ?: "")
                add("完整路径", archive.toString())
                val formatLabel = listing?.formatLabel ?: Formats.formatLabelForArchive(archive)
                add("压缩格式", I18n.translate(formatLabel))
                add("文件大小", Formats.formatSize(runCatching { Files.size(archive) }.getOrDefault(0L)))
                listing?.let { l ->
                    add("包含内容", I18n.translate("${l.fileCount} 个文件，${l.folderCount} 个文件夹"))
                    add("解压后大小", Formats.formatSize(l.totalSize))
                    if (l.totalPacked > 0) {
                        add("压缩包数据", Formats.formatSize(l.totalPacked))
                        add("压缩率", Formats.compressRatio(l.totalSize, l.totalPacked))
                    }
                    if (l.encryptedCount > 0) add("加密条目", I18n.translate("${l.encryptedCount} 个"))
                }
                add("修改时间", Formats.formatDate(runCatching { Files.getLastModifiedTime(archive).toMillis() }.getOrNull()))
                dialog = AppDialog.Info(archive.fileName?.toString() ?: I18n.translate("压缩包信息"), "压缩包属性", rows)
            }
            sel != null -> {
                val rows = ArrayList<Pair<String, String>>()
                fun add(label: String, value: String) { rows += I18n.translate(label) to value }
                add("名称", sel.name)
                sel.fsPath?.let { add("完整路径", it.toString()) }
                add("类型", I18n.translate(sel.typeLabel))
                if (!sel.isDirectory) add("大小", Formats.formatSize(sel.size))
                add("修改时间", Formats.formatDate(sel.modified))
                dialog = AppDialog.Info(sel.name, "文件属性", rows)
            }
            else -> toast("请选择要查看信息的项目", ToastKind.INFO)
        }
    }

    fun previewSelected() {
        if (isBusy) return
        val loc = location as? Location.Archive ?: return
        val sel = selectedItem ?: return
        val entry = sel.entry ?: return
        if (sel.isDirectory) return
        previewEntry(loc.archive, entry)
    }

    fun previewEntry(archive: Path, entry: ArchiveEntry) {
        if (task != null || preparing) return
        val key = archiveKey(archive)
        if (entry.encrypted && archivePasswords[key].isNullOrEmpty()) {
            promptPassword("需要密码", "该文件已加密，请输入密码后预览。", onSubmit = { entered ->
                dialog = null
                archivePasswords[key] = entered
                dialog = AppDialog.Preview(archive, entry)
            })
            return
        }
        dialog = AppDialog.Preview(archive, entry)
    }

    fun previewPasswordFailed(archive: Path, entry: ArchiveEntry, wrong: Boolean = true) {
        val key = archiveKey(archive)
        archivePasswords.remove(key)
        loadedById.remove(key)
        loadedWithPassword.remove(key)
        promptPassword(
            if (wrong) "密码错误" else "需要密码",
            if (wrong) "请重新输入预览文件的密码。" else "该文件已加密，请输入密码后预览。",
            onSubmit = { entered ->
                dialog = null
                archivePasswords[key] = entered
                dialog = AppDialog.Preview(archive, entry)
            }
        )
    }

    suspend fun loadEntryBytes(archive: Path, entry: ArchiveEntry): PreviewResult = withContext(Dispatchers.IO) {
        try {
            PreviewResult.Success(previewService.extractEntryBytes(archive, entry, archivePasswords[archiveKey(archive)]))
        } catch (e: CancellationException) {
            throw e
        } catch (e: ArchiveException) {
            if (e.passwordRequired) PreviewResult.NeedPassword(e.message ?: "该文件已加密，请输入密码。")
            else PreviewResult.Failed(e.message ?: "读取文件失败")
        } catch (t: Throwable) {
            PreviewResult.Failed(t.message ?: "读取文件失败")
        }
    }

    /** Stops an in-flight preview read when retrying or leaving the preview dialog. */
    fun cancelPreviewRead() {
        previewService.cancelCurrent()
    }

    /**
     * Creates a tracked temp folder for "open with system app" previews. It lives under the app
     * data directory and is removed on the next launch if the user never deletes it.
     */
    fun createPreviewTempDir(): Path? = runCatching {
        val base = Platform.appDataDir.resolve("preview-tmp")
        Files.createDirectories(base)
        val dir = base.resolve(".361zip-preview-${UUID.randomUUID()}")
        Files.createDirectories(dir)
        StagingRegistry.register(dir)
        dir
    }.getOrNull()

    private fun safeExtractionName(raw: String): String {
        val base = raw.replace('\\', '/').substringAfterLast('/')
        val cleaned = if (Platform.isWindows) {
            base.replace(Regex("[<>:\"|?*\\u0000-\\u001F]"), "_").trim().trimEnd('.', ' ')
        } else {
            base.replace('\u0000', '_').trim()
        }
        return if (cleaned.isEmpty() || cleaned == "." || cleaned == "..") I18n.translate("文件") else cleaned
    }

    private fun uniqueFilePath(dir: Path, name: String): Path {
        val first = dir.resolve(name)
        if (!Files.exists(first)) return first
        val dot = name.lastIndexOf('.')
        val base = if (dot > 0) name.substring(0, dot) else name
        val ext = if (dot > 0) name.substring(dot) else ""
        var index = 1
        while (true) {
            val candidate = dir.resolve("$base ($index)$ext")
            if (!Files.exists(candidate)) return candidate
            index++
        }
    }

    fun extractEntryToFile(archive: Path, entry: ArchiveEntry, destinationDir: Path, onDone: (Path?) -> Unit) {
        val key = archiveKey(archive)
        val pw = archivePasswords[key]
        val name = safeExtractionName(entry.path)
        val targetDir = destinationDir.toAbsolutePath().normalize()
        scope.launch {
            var result: Path? = null
            var passwordError = false
            var errorText: String? = null
            withContext(Dispatchers.IO) {
                try {
                    Files.createDirectories(targetDir)
                    val out = uniqueFilePath(targetDir, name)
                    entryService.extractEntryToFile(archive, entry, out, pw)
                    result = out
                } catch (e: CancellationException) {
                    throw e
                } catch (e: ArchiveException) {
                    if (e.passwordRequired) passwordError = true
                    else errorText = e.message ?: "无法提取该文件"
                } catch (t: Throwable) {
                    errorText = t.message ?: "无法提取该文件"
                }
            }
            when {
                passwordError -> {
                    archivePasswords.remove(key)
                    promptPassword("需要密码", "该文件已加密，请输入密码。", onSubmit = { entered ->
                        dialog = null
                        archivePasswords[key] = entered
                        extractEntryToFile(archive, entry, targetDir, onDone)
                    })
                }
                errorText != null -> showAlert("提取失败", I18n.translateMessage(errorText ?: "无法提取该文件"))
                else -> onDone(result)
            }
        }
    }

    fun extractSelectedEntryDialog() {
        if (isBusy) return
        val loc = location as? Location.Archive ?: return
        val sel = selectedItem ?: return
        val entry = sel.entry ?: return
        val dir = FilePickers.pickDirectory(window, "选择保存位置", loc.archive.parent)
        if (dir == null) return
        extractEntryToFile(loc.archive, entry, dir) { out ->
            if (out != null) toast("已提取到：$out", ToastKind.SUCCESS)
        }
    }

    // ------------------------------------------------------------------ recents / quick access

    private fun addRecent(archive: Path) {
        val p = archive.toAbsolutePath().normalize().toString()
        val newSettings = settings.copy(recent = PathKeys.dedupeRecent(listOf(p) + settings.recent, 12))
        settings = newSettings
        store.save(newSettings)
    }

    fun openRecent(pathStr: String) {
        val p = runCatching { Paths.get(pathStr) }.getOrNull()
        if (p == null || !Files.isRegularFile(p)) {
            val updated = settings.copy(recent = settings.recent.filter { it != pathStr })
            settings = updated
            store.save(updated)
            toast("该文件已不存在，已从最近记录中移除", ToastKind.WARNING)
            return
        }
        navigateTo(Location.Archive(p))
    }

    fun removeRecent(pathStr: String) {
        val targetKey = PathKeys.normalize(pathStr)
        val updated = settings.copy(recent = settings.recent.filter { PathKeys.normalize(it) != targetKey })
        settings = updated
        store.save(updated)
    }

    fun revealRecent(pathStr: String) {
        val p = runCatching { Paths.get(pathStr) }.getOrNull() ?: return
        if (Files.exists(p)) FilePickers.openInSystem(p.parent ?: p)
        else toast("文件已不存在：$pathStr", ToastKind.WARNING)
    }

    fun openSettingsFolder() {
        val result = runCatching {
            Files.createDirectories(Platform.appDataDir)
            FilePickers.openInSystem(Platform.appDataDir)
        }
        if (result.isFailure) {
            toast("无法打开配置目录：${result.exceptionOrNull()?.message}", ToastKind.ERROR)
        } else if (!result.getOrDefault(false)) {
            toast("无法自动打开配置目录，请手动前往：${Platform.appDataDir}", ToastKind.WARNING)
        }
    }

    fun resetSettings() {
        val updated = AppSettings(
            language = settings.language,
            recent = settings.recent,
            windowWidth = settings.windowWidth,
            windowHeight = settings.windowHeight,
            windowX = settings.windowX,
            windowY = settings.windowY,
            windowMaximized = settings.windowMaximized,
            colSizeWidth = settings.colSizeWidth,
            colPackedWidth = settings.colPackedWidth,
            colTypeWidth = settings.colTypeWidth,
            colDateWidth = settings.colDateWidth
        )
        settings = updated
        themePreview = null
        store.save(updated)
        refreshEngine()
        toast("已恢复默认偏好设置，最近记录和窗口布局已保留", ToastKind.SUCCESS)
    }

    // ------------------------------------------------------------------ actions (UI triggers)

    fun addAction() {
        if (isBusy) return
        when (val loc = location) {
            is Location.Archive -> addToCurrentArchive()
            is Location.Fs -> {
                val picked = FilePickers.pickFiles(
                    parent = window,
                    title = "选择要压缩的文件或文件夹",
                    startDir = loc.dir,
                    multi = true,
                    directories = true,
                    files = true
                )
                if (picked.isNotEmpty()) openCompressDialog(picked)
            }
        }
    }

    fun openArchiveFileDialog() {
        if (task != null || preparing) return
        val start = when (val loc = location) {
            is Location.Fs -> loc.dir
            is Location.Archive -> loc.archive.parent
        }
        val file = FilePickers.pickFiles(
            parent = window,
            title = "打开压缩包",
            startDir = start,
            multi = false,
            directories = true,
            files = true
        ).firstOrNull() ?: return
        if (Files.isDirectory(file)) {
            navigateTo(Location.Fs(file))
        } else if (Formats.isArchiveName(file.fileName?.toString() ?: "")) {
            navigateTo(Location.Archive(file))
        } else {
            toast("请选择 ZIP、7Z、RAR 等压缩包文件", ToastKind.WARNING)
        }
    }

    fun extractSelectedArchiveDialog() {
        if (isBusy) return
        val target = archiveTarget
        if (target == null) {
            toast("请先选择一个压缩包", ToastKind.WARNING)
            return
        }
        openExtractDialog(target)
    }

    fun requestExit() {
        if (task != null) {
            if (dialog is AppDialog.Confirm) return
            dialog = AppDialog.Confirm(
                title = "任务进行中",
                message = I18n.translate("当前有任务正在进行，退出将取消任务并清理未完成的临时文件，目标位置会保持原样。"),
                confirmLabel = "取消任务并退出",
                danger = true,
                onConfirm = {
                    dialog = null
                    exitCallback = onExit
                    if (!cancelRequested) {
                        cancelRequested = true
                        cancelTaskNow()
                    }
                }
            )
        } else {
            onExit()
        }
    }

    fun quit() = requestExit()

    fun dispose() {
        loadJob?.cancel()
        prepJob?.cancel()
        toastJob?.cancel()
        listService.cancelCurrent()
        prepService.cancelCurrent()
        conflictService.cancelCurrent()
        taskService.cancelCurrent()
        entryService.cancelCurrent()
        previewService.cancelCurrent()
    }

    // ------------------------------------------------------------------ task runner

    private fun runTask(
        title: String,
        subtitle: String,
        block: (onProgress: (Int, String) -> Unit) -> Unit,
        onSuccess: () -> Unit,
        onPasswordError: (() -> Unit)? = null,
        onError: (String) -> Unit
    ) {
        if (task != null) return
        prepJob?.cancel()
        prepJob = null
        prepService.cancelCurrent()
        preparing = false
        cancelRequested = false
        exitCallback = null
        val runId = ++taskRunId
        val started = System.currentTimeMillis()
        task = TaskState(title = title, subtitle = subtitle, percent = 0, message = "正在准备…", startedAt = started, indeterminate = true)
        scope.launch {
            var sawDeterminate = false
            val error: Throwable? = withContext(Dispatchers.IO) {
                try {
                    block { p, msg ->
                        val normalized = p.coerceIn(0, 100)
                        if (normalized > 0) sawDeterminate = true
                        val indeterminateNow = !sawDeterminate || normalized >= 100
                        val label = msg.takeIf { it.isNotBlank() }
                        scope.launch(Dispatchers.Main) {
                            // Ignore callbacks queued after this task finished or a new task started.
                            if (runId != taskRunId) return@launch
                            val current = task ?: return@launch
                            task = current.copy(
                                percent = if (normalized > 0) normalized else current.percent,
                                message = label ?: current.message,
                                indeterminate = indeterminateNow
                            )
                        }
                    }
                    null
                } catch (t: Throwable) {
                    t
                }
            }
            lastTaskElapsedMs = System.currentTimeMillis() - started
            taskRunId++
            task = null
            val pendingExit = exitCallback
            exitCallback = null
            if (pendingExit != null) {
                runCatching { pendingExit() }
                return@launch
            }
            when {
                error == null -> {
                    DiagnosticLog.record(title, true, "${subtitle}; ${lastTaskElapsedMs}ms")
                    onSuccess()
                }
                error is CancellationException -> throw error
                error is ArchiveException && error.message == "操作已取消" -> {
                    DiagnosticLog.record(title, false, "cancelled")
                    toast("已取消操作，未完成的临时内容已清理", ToastKind.WARNING)
                }
                error is ArchiveException && error.passwordRequired && onPasswordError != null -> {
                    DiagnosticLog.record(title, false, "password required")
                    onPasswordError()
                }
                else -> {
                    val detail = (error as? ArchiveException)?.output.orEmpty()
                    val mapped = ErrorAdvice.humanize(error?.message, detail)
                    DiagnosticLog.record(title, false, mapped)
                    onError(mapped)
                }
            }
        }
    }

    fun requestCancelTask() {
        val current = task ?: return
        if (dialog is AppDialog.Confirm) return
        val taskTitle = I18n.translate(current.title)
        dialog = AppDialog.Confirm(
            title = "取消任务",
            message = I18n.translate("确定要取消 “$taskTitle” 吗？\n已生成的部分文件会被自动清理，目标位置保持原样。"),
            confirmLabel = "取消任务",
            cancelLabel = "继续任务",
            danger = true,
            onConfirm = {
                dialog = null
                if (!cancelRequested) {
                    cancelRequested = true
                    cancelTaskNow()
                }
            }
        )
    }

    private fun cancelTaskNow() {
        taskService.cancelCurrent()
    }
}