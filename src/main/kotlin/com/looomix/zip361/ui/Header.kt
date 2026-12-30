package com.looomix.zip361.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.input.pointer.PointerIcon
import com.looomix.zip361.core.FilePickers
import com.looomix.zip361.core.I18n
import com.looomix.zip361.core.ThemeMode

@Composable
fun BrandHeader(state: AppState) {
    val colors = LocalAppColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .background(Brush.horizontalGradient(listOf(colors.headerStart, colors.headerMid, colors.headerEnd)))
    ) {
        Canvas(Modifier.matchParentSize()) {
            drawCircle(Color.White.copy(alpha = 0.055f), radius = size.height * 2.1f, center = Offset(size.width * 0.12f, -size.height * 0.4f))
            drawCircle(Color.White.copy(alpha = 0.045f), radius = size.height * 1.5f, center = Offset(size.width * 0.78f, size.height * 0.9f))
            drawCircle(Color(0xFFFFC24A).copy(alpha = 0.07f), radius = size.height * 0.9f, center = Offset(size.width * 0.55f, size.height * 1.4f))
            drawLine(
                color = Color.White.copy(alpha = 0.06f),
                start = Offset(size.width * 0.42f, 0f),
                end = Offset(size.width * 0.52f, size.height),
                strokeWidth = 26f
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppLogo(44.dp)
            Spacer(Modifier.width(12.dp))
            Column {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("361", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp)
                    Text("Zip", color = Color(0xFFFFD166), fontSize = 24.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.2).sp)
                }
                Text(
                    "极速 · 安全 · 纯净的开源压缩软件",
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 11.5.sp,
                    lineHeight = 14.sp
                )
            }
            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White.copy(alpha = 0.13f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(5.dp))
                Text("开源免费 · 无广告 · 无追踪", color = Color.White.copy(alpha = 0.92f), fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
            }
            Spacer(Modifier.width(10.dp))
            HeaderLinkButton(
                icon = Icons.Rounded.Code,
                label = "GitHub",
                onClick = { FilePickers.browse(PROJECT_URL) }
            )
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.1f))
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Text("v$APP_VERSION", color = Color.White.copy(alpha = 0.86f), fontSize = 11.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun HeaderLinkButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(if (hovered) Color.White.copy(alpha = 0.26f) else Color.White.copy(alpha = 0.14f))
            .hoverable(interaction)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(5.dp))
        Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

private val LocalMenuDismiss = staticCompositionLocalOf<() -> Unit> { {} }

@Composable
fun MenuRow(state: AppState) {
    val colors = LocalAppColors.current
    var openMenu by remember { mutableStateOf<String?>(null) }
    val target = state.archiveTarget
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .background(colors.surface)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MenuRoot("文件", openMenu == "文件", { openMenu = if (openMenu == "文件") null else "文件" }, { openMenu = null }) {
                MenuItem("打开压缩包…", Icons.Rounded.FolderOpen, "Ctrl+O", enabled = !state.isBusy) { state.openArchiveFileDialog() }
                MenuItem("全选当前列表", Icons.Rounded.Add, "Ctrl+A", enabled = !state.isBusy) { state.selectAll() }
                MenuItem("刷新", Icons.Rounded.Refresh, "F5", enabled = !state.isBusy) { state.refresh() }
                MenuDivider()
                MenuItem("退出 361Zip", Icons.Rounded.Close) { state.quit() }
            }
            MenuRoot("压缩", openMenu == "压缩", { openMenu = if (openMenu == "压缩") null else "压缩" }, { openMenu = null }) {
                if (state.isArchiveView) {
                    MenuItem("添加文件到当前压缩包…", Icons.Rounded.Add, enabled = !state.isBusy) { state.addToCurrentArchive() }
                } else {
                    MenuItem("压缩文件 / 文件夹…", Icons.Rounded.Add, enabled = !state.isBusy) { state.addAction() }
                }
                MenuDivider()
                MenuItem("测试压缩包", Icons.Rounded.VerifiedUser, enabled = target != null && !state.isBusy) { state.testArchive() }
                MenuItem("删除所选条目", Icons.Rounded.DeleteOutline, enabled = state.canDelete, danger = true) { state.deleteSelected() }
            }
            MenuRoot("解压", openMenu == "解压", { openMenu = if (openMenu == "解压") null else "解压" }, { openMenu = null }) {
                MenuItem("一键智能解压", Icons.Rounded.Bolt, enabled = target != null && !state.isBusy) { state.oneClickExtract() }
                MenuItem("解压到…", Icons.Rounded.Download, enabled = target != null && !state.isBusy) { state.extractSelectedArchiveDialog() }
                MenuDivider()
                MenuItem("预览所选文件", Icons.Rounded.Visibility, enabled = state.canPreview) { state.previewSelected() }
                MenuItem("提取所选条目到文件夹…", Icons.Rounded.Download, enabled = state.canPreview) { state.extractSelectedEntryDialog() }
            }
            MenuRoot("工具", openMenu == "工具", { openMenu = if (openMenu == "工具") null else "工具" }, { openMenu = null }) {
                MenuItem("压缩包 / 文件信息", Icons.Rounded.Info, enabled = state.canInfo) { state.showInfo() }
                MenuItem("设置", Icons.Rounded.Settings, enabled = !state.isBusy) { state.showSettings() }
                MenuItem(
                    if (state.settings.theme == ThemeMode.DARK) "切换到浅色模式" else "切换到深色模式",
                    Icons.Rounded.Palette
                ) {
                    state.setTheme(if (state.settings.theme == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK)
                }
            }
            MenuRoot("帮助", openMenu == "帮助", { openMenu = if (openMenu == "帮助") null else "帮助" }, { openMenu = null }) {
                MenuItem("关于 361Zip", Icons.Rounded.AutoAwesome) { state.showAbout() }
                MenuItem("GitHub 项目主页", Icons.Rounded.OpenInNew) { FilePickers.browse(PROJECT_URL) }
                MenuItem("联系作者", Icons.Rounded.Email) { FilePickers.browse("mailto:$AUTHOR_EMAIL") }
            }
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).clip(RoundedCornerShape(3.dp)).background(if (state.engine?.available == true) colors.success else colors.warning))
                Spacer(Modifier.width(5.dp))
                val engineText = state.engine?.let { engine ->
                    if (engine.available) I18n.translate("7-Zip ${engine.version ?: ""} 内核已就绪")
                    else engine.localizedMessage()
                } ?: I18n.translate("正在检测 7-Zip 内核…")
                RawText(
                    engineText,
                    color = colors.textMuted,
                    fontSize = 11.sp
                )
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
    }
}

@Composable
private fun MenuRoot(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    val colors = LocalAppColors.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Box {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(if (expanded || hovered) colors.primarySoft else Color.Transparent)
                .hoverable(interaction)
                .pointerHoverIcon(PointerIcon.Hand)
                .clickable(interactionSource = interaction, indication = null, onClick = onToggle)
                .padding(horizontal = 11.dp, vertical = 5.dp)
        ) {
            Text(title, color = if (expanded || hovered) colors.primary else colors.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = onDismiss,
            offset = DpOffset(0.dp, 4.dp),
            modifier = Modifier
                .background(colors.surfaceElevated)
                .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                .padding(vertical = 5.dp)
        ) {
            CompositionLocalProvider(LocalMenuDismiss provides { onDismiss() }) {
                content()
            }
        }
    }
}

@Composable
private fun MenuItem(
    text: String,
    icon: ImageVector? = null,
    shortcut: String? = null,
    enabled: Boolean = true,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    val colors = LocalAppColors.current
    val dismiss = LocalMenuDismiss.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val fg = when {
        !enabled -> colors.textMuted.copy(alpha = 0.5f)
        danger -> colors.danger
        else -> colors.textPrimary
    }
    Row(
        modifier = Modifier
            .width(258.dp)
            .padding(horizontal = 6.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(if (hovered && enabled) colors.hover else Color.Transparent)
            .then(
                if (enabled) Modifier
                    .hoverable(interaction)
                    .pointerHoverIcon(PointerIcon.Hand)
                    .clickable(interactionSource = interaction, indication = null) {
                        dismiss()
                        onClick()
                    }
                else Modifier
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = if (enabled) (if (danger) colors.danger else colors.textSecondary) else colors.textMuted.copy(alpha = 0.5f), modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(9.dp))
        }
        Text(text, color = fg, fontSize = 12.5.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (shortcut != null) {
            Text(shortcut, color = colors.textMuted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun MenuDivider() {
    val colors = LocalAppColors.current
    Box(Modifier.padding(horizontal = 10.dp, vertical = 5.dp).fillMaxWidth().height(1.dp).background(colors.border))
}

@Composable
fun Toolbar(state: AppState) {
    val colors = LocalAppColors.current
    val target = state.archiveTarget
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(86.dp)
            .background(colors.surface)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ToolbarAction(
            label = "添加",
            icon = Icons.Rounded.Add,
            gradient = Color(0xFF2BC48A) to Color(0xFF0E9F6E),
            onClick = { state.addAction() },
            enabled = !state.isBusy,
            tooltip = if (state.isArchiveView) "添加文件到当前压缩包" else "压缩文件或文件夹…"
        )
        Spacer(Modifier.width(4.dp))
        ToolbarAction(
            label = "解压到",
            icon = Icons.Rounded.Download,
            gradient = Color(0xFF3FA2FF) to Color(0xFF1466E8),
            onClick = { state.extractSelectedArchiveDialog() },
            enabled = target != null && !state.isBusy,
            tooltip = target?.let { "解压 “${it.fileName}” 到…" } ?: "请先选择一个压缩包"
        )
        Spacer(Modifier.width(4.dp))
        ToolbarAction(
            label = "一键解压",
            icon = Icons.Rounded.Bolt,
            gradient = Color(0xFFFFA53D) to Color(0xFFFF6A00),
            onClick = { state.oneClickExtract() },
            enabled = target != null && !state.isBusy,
            tooltip = target?.let { "一键智能解压 “${it.fileName}”" } ?: "请先选择一个压缩包"
        )
        Spacer(Modifier.width(8.dp))
        VerticalSeparator(44.dp)
        Spacer(Modifier.width(8.dp))
        ToolbarAction(
            label = "预览",
            icon = Icons.Rounded.Visibility,
            gradient = Color(0xFFA67CFF) to Color(0xFF6E44E8),
            onClick = { state.previewSelected() },
            enabled = state.canPreview,
            tooltip = when {
                state.canPreview -> "预览所选文件"
                state.isArchiveView -> "请先选择一个文件"
                else -> "请先打开压缩包并选择文件"
            }
        )
        ToolbarAction(
            label = "测试",
            icon = Icons.Rounded.VerifiedUser,
            gradient = Color(0xFF22C7B8) to Color(0xFF0C9A9A),
            onClick = { state.testArchive() },
            enabled = target != null && !state.isBusy,
            tooltip = target?.let { "测试压缩包 “${it.fileName}” 是否完整" } ?: "请先选择一个压缩包"
        )
        ToolbarAction(
            label = "删除",
            icon = Icons.Rounded.DeleteOutline,
            gradient = Color(0xFFFF7373) to Color(0xFFDC3545),
            onClick = { state.deleteSelected() },
            enabled = state.canDelete,
            tooltip = "删除所选压缩包条目"
        )
        Spacer(Modifier.width(8.dp))
        VerticalSeparator(44.dp)
        Spacer(Modifier.width(8.dp))
        ToolbarAction(
            label = "信息",
            icon = Icons.Rounded.Info,
            gradient = Color(0xFF6B8AFD) to Color(0xFF3F5EFB),
            onClick = { state.showInfo() },
            enabled = state.canInfo,
            tooltip = "查看压缩包或文件信息"
        )
        Spacer(Modifier.weight(1f))

        Column(horizontalAlignment = Alignment.End) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("361Zip", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(5.dp))
                Text("桌面版", color = colors.textMuted, fontSize = 11.sp)
            }
            Spacer(Modifier.height(2.dp))
            val engineLine = state.engine?.let { engine ->
                if (engine.available) {
                    val version = engine.version ?: I18n.translate("未知版本")
                    I18n.translate("7-Zip $version · 本地离线处理")
                } else {
                    I18n.translate("7-Zip 内核未就绪")
                }
            } ?: I18n.translate("正在检测 7-Zip 内核…")
            RawText(
                engineLine,
                color = colors.textMuted,
                fontSize = 11.sp
            )
        }
        Spacer(Modifier.width(12.dp))
        CircleIconButton(
            icon = Icons.Rounded.Palette,
            contentDescription = "切换主题",
            onClick = {
                state.setTheme(if (state.settings.theme == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK)
            },
            tint = colors.textSecondary,
            size = 36.dp,
            iconSize = 19.dp
        )
        Spacer(Modifier.width(4.dp))
        CircleIconButton(
            icon = Icons.Rounded.Settings,
            contentDescription = "设置",
            onClick = { state.showSettings() },
            enabled = !state.isBusy,
            tint = colors.textSecondary,
            size = 36.dp,
            iconSize = 19.dp
        )
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
}