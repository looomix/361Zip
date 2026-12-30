package com.looomix.zip361.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.input.pointer.PointerIcon
import com.looomix.zip361.core.Formats
import com.looomix.zip361.core.I18n
import com.looomix.zip361.core.Location
import com.looomix.zip361.core.RelativeTime
import com.looomix.zip361.core.SortField
import com.looomix.zip361.core.UiItem
import java.awt.Cursor
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.nio.file.Path
import kotlinx.coroutines.delay

private fun addressText(state: AppState): String {
    return when (val loc = state.location) {
        is Location.Fs -> loc.dir.toString()
        is Location.Archive -> {
            val base = loc.archive.toString()
            val inner = loc.innerDir.trimEnd('/')
            if (inner.isEmpty()) base else base + "  ›  " + inner.replace("/", "  ›  ")
        }
    }
}

private fun copyToClipboard(text: String) {
    runCatching { Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null) }
}

@Composable
private fun BreadcrumbPath(state: AppState, onEditRequest: () -> Unit) {
    val colors = LocalAppColors.current
    val loc = state.location
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (state.isArchiveView) Icons.Rounded.Archive else Icons.Rounded.Home,
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(7.dp))

        @Composable
        fun separator() {
            Text("›", color = colors.textMuted, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 3.dp))
        }

        @Composable
        fun crumb(label: String, current: Boolean, onClick: (() -> Unit)? = null) {
            RawText(
                text = label,
                color = if (current) colors.textPrimary else colors.textSecondary,
                fontSize = 12.5.sp,
                fontWeight = if (current) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .then(
                        if (onClick != null) Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onClick
                        ).padding(horizontal = 3.dp, vertical = 2.dp)
                        else Modifier.padding(horizontal = 3.dp, vertical = 2.dp)
                    )
            )
        }

        when (loc) {
            is Location.Fs -> {
                val root = loc.dir.root
                if (root != null) {
                    crumb(root.toString().trimEnd('\\'), loc.dir == root) { state.navigateToFs(root) }
                    separator()
                }
                var accumulated: Path? = root
                val nameCount = loc.dir.nameCount
                for (index in 0 until nameCount) {
                    val name = loc.dir.getName(index)
                    accumulated = accumulated?.resolve(name.toString())
                    val target = accumulated
                    val current = index == nameCount - 1
                    crumb(name.toString(), current) {
                        if (!current && target != null) state.navigateToFs(target)
                        else onEditRequest()
                    }
                    if (!current) separator()
                }
            }
            is Location.Archive -> {
                crumb(loc.archive.fileName?.toString() ?: loc.archive.toString(), loc.innerDir.isBlank()) {
                    if (loc.innerDir.isNotBlank()) state.navigateToArchiveInner(loc.archive, "")
                    else onEditRequest()
                }
                val parts = loc.innerDir.split('/').filter { it.isNotBlank() }
                var prefix = ""
                parts.forEachIndexed { index, part ->
                    separator()
                    prefix = if (prefix.isEmpty()) part else "$prefix/$part"
                    val targetPrefix = prefix
                    val current = index == parts.lastIndex
                    crumb(part, current) {
                        if (!current) state.navigateToArchiveInner(loc.archive, targetPrefix)
                        else onEditRequest()
                    }
                }
            }
        }
    }
}

@Composable
fun AddressRow(state: AppState) {
    val colors = LocalAppColors.current
    val focusManager = LocalFocusManager.current
    val filterFocus = remember { FocusRequester() }
    val addressFocus = remember { FocusRequester() }
    var editing by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    val editablePath = when (val loc = state.location) {
        is Location.Fs -> loc.dir.toString()
        is Location.Archive -> loc.archive.toString()
    }
    LaunchedEffect(state.location) {
        editing = false
    }
    LaunchedEffect(state.filterFocusTick) {
        if (state.filterFocusTick > 0) {
            delay(50)
            runCatching { filterFocus.requestFocus() }
        }
    }
    LaunchedEffect(state.filterBlurTick) {
        if (state.filterBlurTick > 0) {
            runCatching { focusManager.clearFocus() }
        }
    }
    LaunchedEffect(editing) {
        if (editing) {
            delay(50)
            runCatching { addressFocus.requestFocus() }
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .background(colors.surface)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircleIconButton(Icons.Rounded.ArrowBack, "后退 (Alt+←)", { state.goBack() }, enabled = state.canGoBack)
        Spacer(Modifier.width(2.dp))
        CircleIconButton(Icons.Rounded.ArrowForward, "前进 (Alt+→)", { state.goForward() }, enabled = state.canGoForward)
        Spacer(Modifier.width(2.dp))
        CircleIconButton(Icons.Rounded.ArrowUpward, "上一级 (Backspace)", { state.goUp() }, enabled = state.canGoUp)
        Spacer(Modifier.width(8.dp))

        val shape = RoundedCornerShape(10.dp)
        Row(
            modifier = Modifier
                .weight(1f)
                .height(36.dp)
                .clip(shape)
                .background(colors.inputBg)
                .border(1.dp, colors.border, shape)
                .padding(start = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (editing) {
                AppTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = "输入文件夹或压缩包路径，回车跳转…",
                    modifier = Modifier.weight(1f).focusRequester(addressFocus),
                    height = 30.dp,
                    fontSize = 12.5.sp,
                    onKeyEvent = { event ->
                        if (event.type == KeyEventType.KeyDown && event.key == Key.Enter) {
                            if (state.navigateToInput(draft)) editing = false
                            true
                        } else if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                            editing = false
                            true
                        } else false
                    }
                )
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(30.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            draft = editablePath
                            editing = true
                        }
                ) {
                    BreadcrumbPath(state, onEditRequest = {
                        draft = editablePath
                        editing = true
                    })
                }
                CircleIconButton(
                    icon = Icons.Rounded.ContentCopy,
                    contentDescription = "复制路径",
                    onClick = {
                        val text = when (val loc = state.location) {
                            is Location.Fs -> loc.dir.toString()
                            is Location.Archive -> if (loc.innerDir.isEmpty()) loc.archive.toString() else loc.archive.toString() + "/" + loc.innerDir
                        }
                        copyToClipboard(text)
                        state.toast("路径已复制到剪贴板", ToastKind.SUCCESS)
                    },
                    size = 28.dp,
                    iconSize = 14.dp,
                    tint = colors.textMuted
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        AppTextField(
            value = state.filter,
            onValueChange = { state.updateFilter(it) },
            placeholder = "筛选当前列表… (Ctrl+F)",
            leadingIcon = Icons.Rounded.Search,
            trailingIcon = {
                if (state.filter.isNotEmpty()) {
                    CircleIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = "清除筛选",
                        onClick = { state.clearFilterAndBlur() },
                        size = 22.dp,
                        iconSize = 12.dp,
                        tint = colors.textMuted
                    )
                }
            },
            modifier = Modifier.width(228.dp).focusRequester(filterFocus),
            height = 36.dp,
            fontSize = 12.5.sp,
            onKeyEvent = { event ->
                if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                    state.clearFilterAndBlur()
                    true
                } else false
            }
        )
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
}

@Composable
fun FileTableCard(state: AppState) {
    val colors = LocalAppColors.current
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.border, shape)
    ) {
        TableHeader(state)
        if (state.loading) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().height(2.dp),
                color = colors.primary,
                trackColor = Color.Transparent
            )
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                state.loading && state.items.isEmpty() -> LoadingState()
                state.errorMessage != null -> ErrorState(state)
                state.visibleItems.isEmpty() -> EmptyState(state)
                else -> FileList(state)
            }
        }
        StatusBar(state)
    }
}

@Composable
private fun TableHeader(state: AppState) {
    val colors = LocalAppColors.current
    val archiveView = state.isArchiveView
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(36.dp)
            .background(colors.surfaceAlt)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val s = state.settings
        HeaderCell("名称", SortField.NAME, state, Modifier.weight(1f), alignEnd = false)
        ResizableHeaderCell(state, "size", s.colSizeWidth) {
            HeaderCell("大小", SortField.SIZE, state, Modifier.fillMaxWidth(), alignEnd = true)
        }
        if (archiveView) {
            ResizableHeaderCell(state, "packed", s.colPackedWidth) {
                HeaderCell("压缩后", SortField.SIZE, state, Modifier.fillMaxWidth(), alignEnd = true, sortable = false)
            }
        }
        ResizableHeaderCell(state, "type", s.colTypeWidth) {
            HeaderCell("类型", SortField.TYPE, state, Modifier.fillMaxWidth(), alignEnd = false)
        }
        ResizableHeaderCell(state, "date", s.colDateWidth) {
            HeaderCell("修改时间", SortField.DATE, state, Modifier.fillMaxWidth(), alignEnd = false)
        }
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
}

@Composable
private fun ResizableHeaderCell(state: AppState, column: String, width: Int, content: @Composable () -> Unit) {
    Box(modifier = Modifier.width(width.dp).fillMaxHeight()) {
        content()
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(8.dp)
                .fillMaxHeight()
                .pointerHoverIcon(PointerIcon(Cursor(Cursor.E_RESIZE_CURSOR)))
                .pointerInput(column) {
                    fun currentWidth(): Int = when (column) {
                        "size" -> state.settings.colSizeWidth
                        "packed" -> state.settings.colPackedWidth
                        "type" -> state.settings.colTypeWidth
                        else -> state.settings.colDateWidth
                    }
                    fun persist() = state.updateColumnWidth(column, currentWidth(), true)
                    detectHorizontalDragGestures(
                        onDragEnd = { persist() },
                        onDragCancel = { persist() }
                    ) { change, dragAmount ->
                        change.consume()
                        state.updateColumnWidth(column, (currentWidth() + dragAmount / density).toInt())
                    }
                }
        )
    }
}

@Composable
private fun HeaderCell(
    label: String,
    field: SortField,
    state: AppState,
    modifier: Modifier,
    alignEnd: Boolean,
    sortable: Boolean = true
) {
    val colors = LocalAppColors.current
    val active = state.sort.field == field && sortable
    Row(
        modifier = modifier
            .fillMaxHeight()
            .then(if (sortable) Modifier.pointerHoverIcon(PointerIcon.Hand).clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { state.toggleSort(field) } else Modifier)
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (alignEnd) Arrangement.End else Arrangement.Start
    ) {
        Text(
            text = label,
            color = if (active) colors.primary else colors.textSecondary,
            fontSize = 11.5.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1
        )
        if (active) {
            Spacer(Modifier.width(3.dp))
            Text(if (state.sort.ascending) "▲" else "▼", color = colors.primary, fontSize = 8.sp)
        }
    }
}

@Composable
private fun FileList(state: AppState) {
    val archiveView = state.isArchiveView
    val listState = rememberLazyListState()
    val visible = state.visibleItems
    LaunchedEffect(state.location) { runCatching { listState.scrollToItem(0) } }
    LaunchedEffect(state.selectedKey, state.location) {
        val index = visible.indexOfFirst { it.key == state.selectedKey }
        if (index >= 0) {
            val info = listState.layoutInfo.visibleItemsInfo
            val visibleOnScreen = info.any { it.index == index }
            if (!visibleOnScreen) {
                runCatching { listState.scrollToItem(index) }
            }
        }
    }
    LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
        items(visible, key = { it.key }) { item ->
            FileRow(
                state = state,
                item = item,
                selected = item.key in state.selectedKeys || state.selectedKey == item.key,
                archiveView = archiveView,
                onSelect = { ctrl, shift -> state.handleRowClick(item.key, ctrl, shift) },
                onOpen = { state.openItem(item) }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)
@Composable
private fun FileRow(
    state: AppState,
    item: UiItem,
    selected: Boolean,
    archiveView: Boolean,
    onSelect: (Boolean, Boolean) -> Unit,
    onOpen: () -> Unit
) {
    val colors = LocalAppColors.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    var contextMenu by remember { mutableStateOf(false) }
    val bgModifier = when {
        selected -> Modifier.background(Brush.horizontalGradient(listOf(colors.selection, colors.selectionEnd)))
        hovered -> Modifier.background(colors.hover)
        else -> Modifier.background(Color.Transparent)
    }
    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(39.dp)
                .then(bgModifier)
                .hoverable(interaction)
                .pointerInput(item.key) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (event.type == PointerEventType.Press && event.button == PointerButton.Secondary) {
                                state.selectContextTarget(item.key)
                                contextMenu = true
                                event.changes.forEach { it.consume() }
                            }
                        }
                    }
                }
                .combinedClickable(
                    interactionSource = interaction,
                    indication = null,
                    onClick = { onSelect(state.ctrlHeld, state.shiftHeld) },
                    onDoubleClick = onOpen
                )
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selected) {
                Box(Modifier.width(3.dp).height(20.dp).clip(RoundedCornerShape(2.dp)).background(colors.primary))
                Spacer(Modifier.width(7.dp))
            } else {
                Spacer(Modifier.width(10.dp))
            }
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                FileTypeBadge(item.kind, 26.dp)
                Spacer(Modifier.width(9.dp))
                AppTooltip(item.name, Modifier.weight(1f), localized = false) {
                    RawText(
                        text = item.name,
                        color = colors.textPrimary,
                        fontSize = 12.5.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            Text(
                text = if (item.isDirectory) "—" else Formats.formatSize(item.size),
                color = colors.textSecondary,
                fontSize = 12.sp,
                textAlign = TextAlign.End,
                maxLines = 1,
                modifier = Modifier.width(state.settings.colSizeWidth.dp).padding(end = 2.dp)
            )
            if (archiveView) {
                Text(
                    text = if (item.isDirectory) "—" else item.packedSize?.let { Formats.formatSize(it) } ?: "—",
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    modifier = Modifier.width(state.settings.colPackedWidth.dp).padding(end = 2.dp)
                )
            }
            Text(
                text = item.typeLabel,
                color = colors.textMuted,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.width(state.settings.colTypeWidth.dp).padding(start = 2.dp, end = 6.dp)
            )
            AppTooltip(RelativeTime.full(item.modified), localized = false) {
                RawText(
                    text = RelativeTime.format(item.modified),
                    color = colors.textMuted,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    modifier = Modifier.width(state.settings.colDateWidth.dp).padding(start = 2.dp)
                )
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border.copy(alpha = 0.35f)))

        DropdownMenu(
            expanded = contextMenu,
            onDismissRequest = { contextMenu = false },
            modifier = Modifier.background(colors.surfaceElevated).border(1.dp, colors.border, RoundedCornerShape(10.dp))
        ) {
            @Composable
            fun menu(label: String, enabled: Boolean = true, action: () -> Unit) {
                DropdownMenuItem(
                    text = { Text(label, fontSize = 12.5.sp) },
                    enabled = enabled,
                    onClick = {
                        contextMenu = false
                        action()
                    }
                )
            }
            menu("打开") { onOpen() }
            if (!archiveView && item.isArchive) {
                menu("解压到…") { state.extractSelectedArchiveDialog() }
                menu("一键智能解压") { state.oneClickExtract() }
            }
            if (archiveView && !item.isDirectory) {
                menu("预览") { state.previewSelected() }
                menu("提取到文件夹…") { state.extractSelectedEntryDialog() }
            }
            if (!archiveView && item.fsPath != null) {
                menu("压缩所选项目…") { state.compressSelectedPaths() }
            }
            if (archiveView && item.entry != null) {
                menu("删除条目", state.canDelete) { state.deleteSelected() }
            }
            menu("复制路径") { state.copySelectedPath() }
            menu("属性 / 信息") { state.showInfo() }
        }
    }
}

@Composable
private fun LoadingState() {
    val colors = LocalAppColors.current
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(color = colors.primary, strokeWidth = 3.dp, modifier = Modifier.size(30.dp))
        Spacer(Modifier.height(12.dp))
        Text("正在读取内容…", color = colors.textSecondary, fontSize = 12.5.sp)
    }
}

@Composable
private fun ErrorState(state: AppState) {
    val colors = LocalAppColors.current
    Column(
        modifier = Modifier.fillMaxSize().padding(30.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(58.dp).clip(RoundedCornerShape(16.dp)).background(colors.danger.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = colors.danger, modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text("无法打开此位置", color = colors.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Text(
            state.errorMessage ?: "未知错误",
            color = colors.textSecondary,
            fontSize = 12.5.sp,
            textAlign = TextAlign.Center,
            lineHeight = 19.sp,
            modifier = Modifier.width(460.dp)
        )
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GradientButton("重试", onClick = { state.refresh() }, icon = Icons.Rounded.Refresh)
            SoftButton("返回上一级", onClick = { state.goUp() }, enabled = state.canGoUp)
            SoftButton("打开压缩包", onClick = { state.openArchiveFileDialog() }, icon = Icons.Rounded.FolderOpen)
        }
    }
}

@Composable
private fun EmptyState(state: AppState) {
    val colors = LocalAppColors.current
    val archiveView = state.isArchiveView
    val query = state.filter.trim()
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (query.isNotEmpty()) {
            Box(
                modifier = Modifier.size(66.dp).clip(RoundedCornerShape(20.dp)).background(colors.primarySoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.primary, modifier = Modifier.size(32.dp))
            }
            Spacer(Modifier.height(14.dp))
            RawText(
                I18n.translate("没有找到匹配 “{0}” 的项目").replace("{0}", query),
                color = colors.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(6.dp))
            Text("试试其他关键词，或清除筛选条件查看全部内容。", color = colors.textSecondary, fontSize = 12.5.sp)
            Spacer(Modifier.height(14.dp))
            SoftButton("清除筛选", onClick = { state.clearFilterAndBlur() }, icon = Icons.Rounded.Close)
            return@Column
        }
        AppLogo(104.dp, Modifier.alpha(0.96f))
        Spacer(Modifier.height(16.dp))
        Text(
            text = if (archiveView) "这个压缩包是空的" else "这里空空如也",
            color = colors.textPrimary,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(7.dp))
        Text(
            text = if (archiveView) "当前压缩包中没有可显示的文件或文件夹。" else "选择文件或文件夹开始压缩，或直接打开一个压缩包。\n也可以把文件拖拽到窗口中来。",
            color = colors.textSecondary,
            fontSize = 12.5.sp,
            lineHeight = 20.sp,
            textAlign = TextAlign.Center
        )
        if (!archiveView) {
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GradientButton("选择文件压缩", onClick = { state.addAction() }, icon = Icons.Rounded.Add, height = 42.dp)
                SoftButton("打开压缩包", onClick = { state.openArchiveFileDialog() }, icon = Icons.Rounded.FolderOpen, height = 42.dp)
            }
        }
    }
}

@Composable
private fun StatusBar(state: AppState) {
    val colors = LocalAppColors.current
    val listing = state.currentListing
    val selected = state.selectedItem
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(30.dp)
            .background(colors.surfaceAlt)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Build the status line from already-localized parts; file names stay verbatim.
        val parts = ArrayList<String>()
        parts += I18n.translate("共 ${state.items.size} 项")
        if (state.filter.isNotBlank()) parts += I18n.translate("筛选出 ${state.visibleItems.size} 项")
        val selectedCount = state.selectedItems.size
        if (selectedCount > 1) {
            parts += I18n.translate("已选 $selectedCount 项")
        } else if (selected != null) {
            parts += if (selected.isDirectory) I18n.translate("已选：${selected.name}")
            else I18n.translate("已选：${selected.name}（${Formats.formatSize(selected.size)}）")
        } else if (!state.isArchiveView) {
            state.archiveTarget?.let { parts += I18n.translate("将作用于：${it.fileName}") }
        }
        val statusText = parts.joinToString("  ·  ")
        AppTooltip(statusText, Modifier.weight(1f), localized = false) {
            RawText(
                text = statusText,
                color = colors.textSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (state.isArchiveView && listing != null) {
            val info = buildString {
                append(I18n.translate(listing.formatLabel))
                append(I18n.translate("  ·  解压后 "))
                append(Formats.formatSize(listing.totalSize))
                if (listing.totalPacked > 0) {
                    append(I18n.translate("  ·  压缩率 "))
                    append(Formats.compressRatio(listing.totalSize, listing.totalPacked))
                }
            }
            RawText(info, color = colors.textMuted, fontSize = 11.sp, maxLines = 1)
            Spacer(Modifier.width(12.dp))
        }
        Box(
            Modifier.size(6.dp).clip(RoundedCornerShape(3.dp))
                .background(if (state.engine?.available == true) colors.success else colors.warning)
        )
        Spacer(Modifier.width(5.dp))
        RawText(
            text = state.engine?.localizedMessage() ?: I18n.translate("正在检测 7-Zip 内核…"),
            color = colors.textSecondary,
            fontSize = 11.sp,
            maxLines = 1
        )
    }
}