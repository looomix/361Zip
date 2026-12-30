package com.looomix.zip361.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.input.pointer.PointerIcon
import com.looomix.zip361.core.FileKind
import com.looomix.zip361.core.Formats
import com.looomix.zip361.core.I18n
import com.looomix.zip361.core.Location
import com.looomix.zip361.core.PathKeys
import com.looomix.zip361.core.Platform
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths

private data class QuickLink(val label: String, val path: Path, val icon: ImageVector, val gradient: Pair<Color, Color>)

@Composable
fun Sidebar(state: AppState) {
    val colors = LocalAppColors.current
    var showAllRecent by remember { mutableStateOf(false) }
    val home = remember { Paths.get(System.getProperty("user.home")).toAbsolutePath().normalize() }
    val quickLinks = remember(home) {
        val list = ArrayList<QuickLink>()
        list += QuickLink("主目录", home, Icons.Rounded.Home, Color(0xFF3FA2FF) to Color(0xFF1466E8))
        fun addIfExists(dirName: String, label: String, icon: ImageVector, grad: Pair<Color, Color>) {
            val p = home.resolve(dirName)
            if (Files.isDirectory(p)) list += QuickLink(label, p, icon, grad)
        }
        addIfExists("Desktop", "桌面", Icons.Rounded.FolderOpen, Color(0xFFFFC64D) to Color(0xFFFF981F))
        addIfExists("Documents", "文档", Icons.Rounded.Description, Color(0xFF4CB9FF) to Color(0xFF1D8FE8))
        addIfExists("Downloads", "下载", Icons.Rounded.Download, Color(0xFF2FD6A3) to Color(0xFF0EA87A))
        addIfExists("Pictures", "图片", Icons.Rounded.Image, Color(0xFFB688FF) to Color(0xFF7C4DFF))
        if (!Platform.isWindows) {
            val root = Paths.get("/")
            if (list.none { it.path == root }) list += QuickLink("文件系统", root, Icons.Rounded.Storage, Color(0xFF7F90FF) to Color(0xFF4B5FE8))
        }
        list
    }
    val roots = remember {
        val all = runCatching { java.io.File.listRoots().toList() }.getOrDefault(emptyList())
            .map { it.toPath().toAbsolutePath().normalize() }
        // Linux/macOS already has "/" in Quick Access ("文件系统"); avoid showing it twice.
        if (Platform.isWindows) all else all.filter { it != Paths.get("/") }
    }

    Row(Modifier.width(228.dp).fillMaxHeight()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(colors.sidebar)
                .padding(top = 6.dp)
        ) {
            Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                SectionTitle("快速访问")
                quickLinks.forEach { link ->
                    val selected = (state.location as? Location.Fs)?.dir == link.path
                    SideItem(
                        label = I18n.translate(link.label),
                        icon = link.icon,
                        gradient = link.gradient,
                        selected = selected,
                        onClick = { state.navigateTo(Location.Fs(link.path)) }
                    )
                }

                Spacer(Modifier.height(6.dp))
                SectionTitle("最近压缩包")
                if (state.settings.recent.isEmpty()) {
                    Text(
                        "压缩或打开过的压缩包会出现在这里",
                        color = colors.textMuted,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                } else {
                    val recent = state.settings.recent
                    val shown = if (showAllRecent) recent else recent.take(6)
                    shown.forEach { pathStr ->
                        val p = runCatching { Paths.get(pathStr) }.getOrNull()
                        val name = p?.fileName?.toString() ?: pathStr
                        val selected = (state.location as? Location.Archive)?.let { PathKeys.normalize(it.archive.toAbsolutePath().normalize().toString()) == PathKeys.normalize(pathStr) } == true
                        RecentItem(
                            name = name,
                            subtitle = p?.parent?.toString() ?: "",
                            fullPath = pathStr,
                            selected = selected,
                            onOpen = { state.openRecent(pathStr) },
                            onRemove = { state.removeRecent(pathStr) },
                            onReveal = { state.revealRecent(pathStr) }
                        )
                    }
                    if (recent.size > 6) {
                        val interaction = remember { MutableInteractionSource() }
                        val hovered by interaction.collectIsHoveredAsState()
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 2.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (hovered) colors.hover else Color.Transparent)
                                .hoverable(interaction)
                                .pointerHoverIcon(PointerIcon.Hand)
                                .clickable(interactionSource = interaction, indication = null) { showAllRecent = !showAllRecent }
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                if (showAllRecent) "收起最近记录" else "展开全部（${recent.size} 条）",
                                color = colors.primary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                if (roots.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    SectionTitle("设备与磁盘")
                    roots.forEach { root ->
                        val label = if (root.toString().length >= 2 && root.toString()[1] == ':') {
                            I18n.translate("本地磁盘 (${root.toString().take(2)})")
                        } else if (root.toString() == "/") I18n.translate("根目录 (/)") else root.toString()
                        val subtitle = runCatching {
                            val file = root.toFile()
                            val total = file.totalSpace
                            val free = file.usableSpace
                            if (total > 0) I18n.translate("可用 ${Formats.formatSize(free)} / ${Formats.formatSize(total)}") else null
                        }.getOrNull()
                        val selected = (state.location as? Location.Fs)?.dir == root
                        SideItem(
                            label = label,
                            subtitle = subtitle,
                            icon = Icons.Rounded.Storage,
                            gradient = Color(0xFF7F90FF) to Color(0xFF4B5FE8),
                            selected = selected,
                            onClick = { state.navigateTo(Location.Fs(root)) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
        Box(Modifier.width(1.dp).fillMaxHeight().background(colors.border))
    }
}

@Composable
private fun SideItem(
    label: String,
    icon: ImageVector,
    gradient: Pair<Color, Color>,
    selected: Boolean,
    onClick: () -> Unit,
    subtitle: String? = null
) {
    val colors = LocalAppColors.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val shape = RoundedCornerShape(9.dp)
    val bgModifier = when {
        selected -> Modifier.background(Brush.horizontalGradient(listOf(colors.primarySoft, colors.primarySoft.copy(alpha = 0.25f))), shape)
        hovered -> Modifier.background(colors.hover, shape)
        else -> Modifier
    }
    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 1.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .then(bgModifier)
                .hoverable(interaction)
                .pointerHoverIcon(PointerIcon.Hand)
                .clickable(interactionSource = interaction, indication = null, onClick = onClick)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selected) {
                Box(Modifier.width(3.dp).height(22.dp).clip(RoundedCornerShape(2.dp)).background(colors.primary))
                Spacer(Modifier.width(6.dp))
            }
            Box(
                modifier = Modifier
                    .size(25.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(Brush.linearGradient(listOf(gradient.first, gradient.second))),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
            }
            Spacer(Modifier.width(9.dp))
            AppTooltip(if (subtitle != null) "$label\n$subtitle" else label, Modifier.weight(1f), localized = false) {
                Column(Modifier.fillMaxWidth()) {
                    RawText(
                        label,
                        color = if (selected) colors.primary else colors.textPrimary,
                        fontSize = 12.5.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (subtitle != null) {
                        RawText(subtitle, color = colors.textMuted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentItem(
    name: String,
    subtitle: String,
    fullPath: String,
    selected: Boolean,
    onOpen: () -> Unit,
    onRemove: () -> Unit,
    onReveal: () -> Unit
) {
    val colors = LocalAppColors.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val shape = RoundedCornerShape(9.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 1.dp)
            .clip(shape)
            .background(
                when {
                    selected -> colors.primarySoft
                    hovered -> colors.hover
                    else -> Color.Transparent
                }
            )
            .hoverable(interaction)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(interactionSource = interaction, indication = null, onClick = onOpen)
            .padding(start = 8.dp, end = 4.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FileTypeBadge(FileKind.ARCHIVE, 24.dp, Icons.Rounded.Archive)
        Spacer(Modifier.width(8.dp))
        AppTooltip(fullPath, Modifier.weight(1f), localized = false) {
            Column(Modifier.fillMaxWidth()) {
                RawText(name, color = if (selected) colors.primary else colors.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (subtitle.isNotBlank()) {
                    RawText(subtitle, color = colors.textMuted, fontSize = 9.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        if (hovered) {
            AppTooltip("打开所在目录") {
                CircleIconButton(
                    icon = Icons.Rounded.FolderOpen,
                    contentDescription = "打开所在目录",
                    onClick = onReveal,
                    size = 26.dp,
                    iconSize = 13.dp,
                    tint = colors.textMuted
                )
            }
            AppTooltip("从最近记录中移除") {
                CircleIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "移除记录",
                    onClick = onRemove,
                    size = 26.dp,
                    iconSize = 13.dp,
                    tint = colors.textMuted
                )
            }
        } else {
            Spacer(Modifier.width(52.dp))
        }
    }
}
