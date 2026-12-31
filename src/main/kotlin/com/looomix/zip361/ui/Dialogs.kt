package com.looomix.zip361.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.input.pointer.PointerIcon
import com.looomix.zip361.core.AppLanguage
import com.looomix.zip361.core.AppSettings
import com.looomix.zip361.core.I18n
import com.looomix.zip361.core.ArchiveFormat
import java.util.Locale
import com.looomix.zip361.core.CompressionLevel
import com.looomix.zip361.core.FilePickers
import com.looomix.zip361.core.Formats
import com.looomix.zip361.core.PathPreflight
import com.looomix.zip361.core.SevenZipEngine
import com.looomix.zip361.core.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.nio.charset.Charset
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths

private fun copyText(text: String) {
    runCatching { Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null) }
}

@Composable
private fun RegisterDialogEnter(state: AppState, handler: () -> Unit) {
    val latest by rememberUpdatedState(handler)
    DisposableEffect(state) {
        state.dialogEnterHandler = { latest() }
        onDispose { state.dialogEnterHandler = null }
    }
}

@Composable
private fun InlineError(message: String) {
    val colors = LocalAppColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .background(colors.danger.copy(alpha = 0.12f))
            .border(1.dp, colors.danger.copy(alpha = 0.35f), RoundedCornerShape(9.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = colors.danger, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(7.dp))
        Text(message, color = colors.danger, fontSize = 12.sp, lineHeight = 18.sp, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun DialogOverlay(onDismiss: (() -> Unit)?, content: @Composable () -> Unit) {
    val colors = LocalAppColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.scrim)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                onDismiss?.invoke()
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .padding(vertical = 18.dp, horizontal = 12.dp)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
        ) {
            content()
        }
    }
}

@Composable
private fun DialogFrame(
    title: String,
    subtitle: String? = null,
    rawTitle: Boolean = false,
    rawSubtitle: Boolean = false,
    icon: ImageVector = Icons.Rounded.Info,
    gradient: Pair<Color, Color> = LocalAppColors.current.primary to LocalAppColors.current.primaryDeep,
    width: Dp = 500.dp,
    onClose: (() -> Unit)? = null,
    footer: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalAppColors.current
    val shape = RoundedCornerShape(20.dp)
    DialogOverlay(onDismiss = onClose) {
        Column(
            modifier = Modifier
                .width(width)
                .shadow(28.dp, shape, ambientColor = Color(0x33061F15), spotColor = Color(0x44061F15))
                .clip(shape)
                .background(colors.surface)
                .border(1.dp, colors.border, shape)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 18.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.linearGradient(listOf(gradient.first, gradient.second))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(21.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    if (rawTitle) {
                        RawText(title, color = colors.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    } else {
                        Text(title, color = colors.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (!subtitle.isNullOrBlank()) {
                        Spacer(Modifier.height(2.dp))
                        if (rawSubtitle) {
                            RawText(subtitle, color = colors.textSecondary, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        } else {
                            Text(subtitle, color = colors.textSecondary, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                if (onClose != null) {
                    CircleIconButton(Icons.Rounded.Close, "关闭", onClose, size = 30.dp, iconSize = 16.dp, tint = colors.textMuted)
                }
            }
            DividerLine()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                content = content
            )
            if (footer != null) {
                DividerLine()
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                    content = footer
                )
            }
        }
    }
}

@Composable
fun AppDialogHost(state: AppState) {
    when (val d = state.dialog) {
        is AppDialog.Alert -> AlertContent(state, d)
        is AppDialog.Confirm -> ConfirmContent(state, d)
        is AppDialog.Password -> PasswordContent(state, d)
        is AppDialog.Compress -> CompressContent(state, d)
        is AppDialog.Extract -> ExtractContent(state, d)
        is AppDialog.Info -> InfoContent(state, d)
        is AppDialog.Preview -> PreviewContent(state, d)
        is AppDialog.Settings -> SettingsContent(state, d)
        AppDialog.About -> AboutContent(state)
        null -> Unit
    }
}

@Composable
private fun AlertContent(state: AppState, d: AppDialog.Alert) {
    val colors = LocalAppColors.current
    RegisterDialogEnter(state) { state.closeDialog() }
    DialogFrame(
        title = d.title,
        subtitle = "361Zip 提示",
        icon = Icons.Rounded.WarningAmber,
        gradient = Color(0xFFFFB84D) to Color(0xFFF97316),
        width = 480.dp,
        onClose = { state.closeDialog() },
        footer = {
            GradientButton("知道了", onClick = { state.closeDialog() }, icon = Icons.Rounded.Check)
        }
    ) {
        RawText(d.message, color = colors.textPrimary, fontSize = 13.5.sp, lineHeight = 21.sp)
        if (!d.details.isNullOrBlank()) {
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 220.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.surfaceAlt)
                    .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp)
            ) {
                RawText(d.details, color = colors.textSecondary, fontSize = 12.sp, lineHeight = 19.sp, fontFamily = FontFamily.Monospace)
            }
        }
    }
}

@Composable
private fun ConfirmContent(state: AppState, d: AppDialog.Confirm) {
    val colors = LocalAppColors.current
    val cancelFocus = remember(d) { FocusRequester() }
    LaunchedEffect(d) {
        if (d.danger) {
            delay(70)
            runCatching { cancelFocus.requestFocus() }
        }
    }
    // Dangerous confirmations default to the safe "cancel" action on Enter/Esc.
    RegisterDialogEnter(state) {
        if (d.danger) state.closeDialog() else d.onConfirm()
    }
    DialogFrame(
        title = d.title,
        subtitle = "请确认操作",
        icon = Icons.Rounded.WarningAmber,
        gradient = if (d.danger) Color(0xFFFF7B7B) to Color(0xFFE5484D) else Color(0xFFFFB84D) to Color(0xFFF97316),
        width = 470.dp,
        onClose = { state.closeDialog() },
        footer = {
            SoftButton(d.cancelLabel, onClick = { state.closeDialog() }, modifier = Modifier.focusRequester(cancelFocus))
            Spacer(Modifier.width(10.dp))
            GradientButton(
                text = d.confirmLabel,
                onClick = d.onConfirm,
                icon = if (d.danger) Icons.Rounded.Check else Icons.Rounded.Bolt,
                gradient = if (d.danger) listOf(Color(0xFFFF6B6B), Color(0xFFDC3545)) else null
            )
        }
    ) {
        RawText(d.message, color = colors.textPrimary, fontSize = 13.5.sp, lineHeight = 22.sp)
    }
}

@Composable
private fun PasswordContent(state: AppState, d: AppDialog.Password) {
    val colors = LocalAppColors.current
    var pw by remember(d) { mutableStateOf("") }
    var visible by remember(d) { mutableStateOf(false) }
    val focusRequester = remember(d) { FocusRequester() }
    LaunchedEffect(d) {
        delay(80)
        runCatching { focusRequester.requestFocus() }
    }
    RegisterDialogEnter(state) {
        if (pw.isNotEmpty()) d.onSubmit(pw)
    }
    DialogFrame(
        title = d.title,
        subtitle = "加密压缩包验证",
        icon = Icons.Rounded.Lock,
        gradient = Color(0xFF1FBF86) to Color(0xFF0B8058),
        width = 440.dp,
        onClose = { state.closeDialog() },
        footer = {
            SoftButton("取消", onClick = { state.closeDialog() })
            Spacer(Modifier.width(10.dp))
            GradientButton("确定", onClick = { d.onSubmit(pw) }, enabled = pw.isNotEmpty(), icon = Icons.Rounded.LockOpen)
        }
    ) {
        Text(d.hint, color = colors.textSecondary, fontSize = 13.sp, lineHeight = 20.sp)
        Spacer(Modifier.height(14.dp))
        AppTextField(
            value = pw,
            onValueChange = { pw = it },
            placeholder = "请输入密码",
            leadingIcon = Icons.Rounded.Lock,
            isPassword = !visible,
            trailingIcon = {
                CircleIconButton(
                    icon = Icons.Rounded.Visibility,
                    contentDescription = if (visible) "隐藏密码" else "显示密码",
                    onClick = { visible = !visible },
                    size = 26.dp,
                    iconSize = 15.dp,
                    tint = if (visible) colors.primary else colors.textMuted
                )
            },
            modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
            height = 42.dp
        )
        Spacer(Modifier.height(8.dp))
        Text("若输入无反应，请检查 Caps Lock 大写锁定和当前输入法。", color = colors.textMuted, fontSize = 11.sp)
    }
}

@Composable
private fun FieldLabel(text: String, modifier: Modifier = Modifier) {
    val colors = LocalAppColors.current
    Text(
        text = text,
        color = colors.textSecondary,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier.padding(bottom = 6.dp)
    )
}

@Composable
private fun FormatOption(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = modifier
            .height(54.dp)
            .clip(shape)
            .background(if (selected) colors.primarySoft else if (hovered) colors.hover else colors.inputBg)
            .border(if (selected) 1.6.dp else 1.dp, if (selected) colors.primary else colors.border, shape)
            .hoverable(interaction)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(if (selected) colors.primary else colors.surface)
                .border(1.6.dp, if (selected) colors.primary else colors.borderStrong, RoundedCornerShape(9.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (selected) Box(Modifier.size(8.dp).clip(RoundedCornerShape(4.dp)).background(Color.White))
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(title, color = if (selected) colors.primary else colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = colors.textMuted, fontSize = 10.5.sp)
        }
    }
}

@Composable
private fun CompressContent(state: AppState, d: AppDialog.Compress) {
    val colors = LocalAppColors.current
    var format by remember(d) { mutableStateOf(d.form.format) }
    var output by remember(d) { mutableStateOf(d.form.output) }
    var level by remember(d) { mutableStateOf(d.form.level) }
    var password by remember(d) { mutableStateOf(d.form.password) }
    var confirmPassword by remember(d) { mutableStateOf(d.form.confirmPassword) }
    var encryptNames by remember(d) { mutableStateOf(d.form.encryptNames) }
    var volume by remember(d) { mutableStateOf(d.form.volumeSizeMb) }
    var showPassword by remember(d) { mutableStateOf(false) }
    var formError by remember(d) { mutableStateOf<String?>(null) }

    fun swapExtension(current: String, newFormat: ArchiveFormat): String {
        val lower = current.lowercase(Locale.ROOT)
        return when {
            lower.endsWith(".zip") || lower.endsWith(".7z") -> current.substringBeforeLast('.') + "." + newFormat.ext
            current.isBlank() -> "archive." + newFormat.ext
            else -> "$current.${newFormat.ext}"
        }
    }

    val sourceNames = remember(d) { d.sources.joinToString("、") { it.fileName?.toString() ?: it.toString() } }
    val mixedDirs = remember(d) { d.sources.mapNotNull { it.toAbsolutePath().normalize().parent }.distinct().size > 1 }

    fun currentForm() = CompressForm(
        output = output,
        format = format,
        level = level,
        password = password,
        confirmPassword = confirmPassword,
        encryptNames = encryptNames,
        volumeSizeMb = volume
    )

    val submit: () -> Unit = {
        val form = currentForm()
        val error = state.compressValidationError(d.sources, form)
        if (error != null) {
            formError = error
        } else {
            formError = null
            state.startCompress(d.sources, form)
        }
    }

    LaunchedEffect(output, password, confirmPassword, volume, format) {
        if (formError != null) {
            formError = state.compressValidationError(d.sources, currentForm())
        }
    }
    RegisterDialogEnter(state) { submit() }

    DialogFrame(
        title = "新建压缩包",
        subtitle = "共 ${d.sources.size} 个项目，将被打包为一个压缩文件",
        icon = Icons.Rounded.Archive,
        gradient = Color(0xFF26C489) to Color(0xFF0A8F5F),
        width = 540.dp,
        onClose = { state.closeDialog() },
        footer = {
            SoftButton("取消", onClick = { state.closeDialog() })
            Spacer(Modifier.width(10.dp))
            GradientButton(
                text = "开始压缩",
                icon = Icons.Rounded.Archive,
                onClick = submit
            )
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(colors.surfaceAlt)
                .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                .padding(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FileTypeBadge(com.looomix.zip361.core.FileKind.ARCHIVE, 32.dp, Icons.Rounded.Archive)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("待压缩项目", color = colors.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                    RawText(sourceNames, color = colors.textSecondary, fontSize = 11.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        if (mixedDirs) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .background(colors.primarySoft.copy(alpha = 0.75f))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Info, contentDescription = null, tint = colors.primary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(7.dp))
                Text(
                    "所选项目来自不同文件夹或磁盘，将按各自名称打包到压缩包根目录。",
                    color = colors.textPrimary,
                    fontSize = 11.5.sp,
                    lineHeight = 17.sp,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        if (formError != null) {
            Spacer(Modifier.height(10.dp))
            InlineError(formError!!)
        }
        Spacer(Modifier.height(16.dp))
        FieldLabel("保存到")
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppTextField(
                value = output,
                onValueChange = { output = it },
                placeholder = "压缩包保存路径",
                leadingIcon = Icons.Rounded.FolderOpen,
                modifier = Modifier.weight(1f),
                height = 40.dp
            )
            Spacer(Modifier.width(8.dp))
            SoftButton("浏览…", onClick = {
                val initial = runCatching { Paths.get(output) }.getOrNull() ?: Paths.get(System.getProperty("user.home")).resolve("archive.${format.ext}")
                FilePickers.pickSave(state.window, "保存为压缩包", initial, format.ext)?.let { output = it.toString() }
            }, height = 40.dp)
        }
        Spacer(Modifier.height(16.dp))
        FieldLabel("压缩格式")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FormatOption(
                title = "ZIP",
                subtitle = "兼容性最好，随处可见",
                selected = format == ArchiveFormat.ZIP,
                onClick = {
                    if (format != ArchiveFormat.ZIP) {
                        format = ArchiveFormat.ZIP
                        output = swapExtension(output, ArchiveFormat.ZIP)
                        encryptNames = false
                        // The volume field is hidden for ZIP; clear any stale 7Z split size.
                        volume = ""
                    }
                },
                modifier = Modifier.weight(1f)
            )
            FormatOption(
                title = "7Z",
                subtitle = "压缩率更高，支持分卷",
                selected = format == ArchiveFormat.SEVEN_ZIP,
                onClick = {
                    if (format != ArchiveFormat.SEVEN_ZIP) {
                        format = ArchiveFormat.SEVEN_ZIP
                        output = swapExtension(output, ArchiveFormat.SEVEN_ZIP)
                    }
                },
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(16.dp))
        FieldLabel("压缩强度")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CompressionLevel.entries.forEach { lvl ->
                SoftButton(
                    text = lvl.label,
                    onClick = { level = lvl },
                    selected = level == lvl,
                    height = 34.dp,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(level.hint, color = colors.textMuted, fontSize = 11.sp)

        Spacer(Modifier.height(16.dp))
        FieldLabel("加密密码（可选，留空表示不加密）")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AppTextField(
                value = password,
                onValueChange = {
                    password = it
                    if (it.isEmpty()) encryptNames = false
                },
                placeholder = "输入密码",
                leadingIcon = Icons.Rounded.Lock,
                isPassword = !showPassword,
                modifier = Modifier.weight(1f),
                height = 40.dp
            )
            AppTextField(
                value = confirmPassword,
                onValueChange = { confirmPassword = it },
                placeholder = "确认密码",
                leadingIcon = Icons.Rounded.Lock,
                isPassword = !showPassword,
                trailingIcon = {
                    CircleIconButton(
                        icon = Icons.Rounded.Visibility,
                        contentDescription = "显示或隐藏密码",
                        onClick = { showPassword = !showPassword },
                        size = 26.dp,
                        iconSize = 15.dp,
                        tint = if (showPassword) colors.primary else colors.textMuted
                    )
                },
                modifier = Modifier.weight(1f),
                height = 40.dp
            )
        }
        Spacer(Modifier.height(4.dp))
        Text("请再次输入密码；密码区分大小写，并建议使用字母、数字和符号组合。", color = colors.textMuted, fontSize = 11.sp)
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppCheckbox(
                checked = encryptNames && format == ArchiveFormat.SEVEN_ZIP && password.isNotEmpty(),
                onCheckedChange = { encryptNames = it },
                label = "同时加密文件名（仅 7Z 支持）",
                enabled = format == ArchiveFormat.SEVEN_ZIP && password.isNotEmpty()
            )
            Spacer(Modifier.weight(1f))
            Text(
                if (format == ArchiveFormat.ZIP) "ZIP 使用 AES-256 加密" else "7Z 使用 AES-256 加密",
                color = colors.textMuted,
                fontSize = 11.sp
            )
        }
        if (format == ArchiveFormat.SEVEN_ZIP) {
            Spacer(Modifier.height(14.dp))
            FieldLabel("分卷大小（可选，单位 MB）")
            AppTextField(
                value = volume,
                onValueChange = { volume = it.filter { ch -> ch.isDigit() } },
                placeholder = "例如 100；留空表示不分卷",
                leadingIcon = Icons.Rounded.Storage,
                modifier = Modifier.fillMaxWidth(),
                height = 40.dp
            )
        }
    }
}

@Composable
private fun ExtractContent(state: AppState, d: AppDialog.Extract) {
    val colors = LocalAppColors.current
    var dest by remember(d) { mutableStateOf(d.destination.toString()) }
    var password by remember(d) { mutableStateOf(d.password) }
    var overwrite by remember(d) { mutableStateOf(d.overwrite) }
    var openAfter by remember(d) { mutableStateOf(d.openAfter) }
    var showPassword by remember(d) { mutableStateOf(false) }
    var formError by remember(d) { mutableStateOf<String?>(null) }
    var conflicts by remember(d) { mutableStateOf<Int?>(null) }

    DisposableEffect(d) {
        onDispose { state.cancelConflictCheck() }
    }

    fun validateDestination(): Pair<Path?, String?> {
        val raw = dest.trim()
        if (raw.isEmpty()) return null to "请选择有效的解压目标文件夹。"
        val path = runCatching { Paths.get(raw) }.getOrNull() ?: return null to "解压目标路径格式不正确，请重新填写。"
        val abs = path.toAbsolutePath().normalize()
        return abs to PathPreflight.directoryWritable(abs)
    }

    LaunchedEffect(dest, password, overwrite, d.archive) {
        state.cancelConflictCheck()
        if (!overwrite) {
            conflicts = 0
        } else {
            conflicts = null
            delay(180)
            val p = runCatching { Paths.get(dest.trim()).toAbsolutePath().normalize() }.getOrNull()
            conflicts = if (p == null) 0 else state.countConflicts(d.archive, p, password, overwrite)
        }
    }

    LaunchedEffect(dest) {
        if (formError != null) {
            formError = validateDestination().second
        }
    }

    val ready = !(overwrite && conflicts == null)
    val submit: () -> Unit = {
        val (path, error) = validateDestination()
        if (path == null || error != null) {
            formError = error ?: "请选择有效的解压目标文件夹。"
        } else {
            formError = null
            state.requestExtractFromDialog(d.archive, path, password, overwrite, conflicts ?: 0, openAfter)
        }
    }
    RegisterDialogEnter(state) { if (ready) submit() }

    DialogFrame(
        title = "解压到",
        subtitle = d.archive.fileName?.toString() ?: "",
        rawSubtitle = true,
        icon = Icons.Rounded.Download,
        gradient = Color(0xFF26C489) to Color(0xFF0A8F5F),
        width = 520.dp,
        onClose = { state.closeDialog() },
        footer = {
            SoftButton("取消", onClick = { state.closeDialog() })
            Spacer(Modifier.width(10.dp))
            GradientButton(
                text = "开始解压",
                icon = Icons.Rounded.Download,
                enabled = ready,
                onClick = submit
            )
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(colors.surfaceAlt)
                .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                .padding(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FileTypeBadge(com.looomix.zip361.core.FileKind.ARCHIVE, 32.dp, Icons.Rounded.Archive)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    RawText(d.archive.fileName?.toString() ?: "", color = colors.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val archiveSize = runCatching { Files.size(d.archive) }.getOrDefault(0L)
                    Text(
                        "压缩包大小 ${Formats.formatSize(archiveSize)}",
                        color = colors.textSecondary,
                        fontSize = 11.sp
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        FieldLabel("解压到文件夹")
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppTextField(
                value = dest,
                onValueChange = { dest = it },
                placeholder = "选择解压目标文件夹",
                leadingIcon = Icons.Rounded.FolderOpen,
                modifier = Modifier.weight(1f),
                height = 40.dp
            )
            Spacer(Modifier.width(8.dp))
            SoftButton("浏览…", onClick = {
                val start = runCatching { Paths.get(dest) }.getOrNull()
                FilePickers.pickDirectory(state.window, "选择解压目标文件夹", start)?.let { dest = it.toString() }
            }, height = 40.dp)
        }
        if (formError != null) {
            Spacer(Modifier.height(8.dp))
            InlineError(formError!!)
        }
        Spacer(Modifier.height(16.dp))
        FieldLabel("解压密码（如果压缩包未加密可留空）")
        AppTextField(
            value = password,
            onValueChange = { password = it },
            placeholder = "可选，输入解压密码",
            leadingIcon = Icons.Rounded.Lock,
            isPassword = !showPassword,
            trailingIcon = {
                CircleIconButton(
                    icon = Icons.Rounded.Visibility,
                    contentDescription = "显示或隐藏密码",
                    onClick = { showPassword = !showPassword },
                    size = 26.dp,
                    iconSize = 15.dp,
                    tint = if (showPassword) colors.primary else colors.textMuted
                )
            },
            modifier = Modifier.fillMaxWidth(),
            height = 40.dp
        )
        Spacer(Modifier.height(6.dp))
        Text("密码区分大小写；若输入异常，请检查 Caps Lock 与输入法。", color = colors.textMuted, fontSize = 11.sp)
        Spacer(Modifier.height(6.dp))
        AppCheckbox(checked = overwrite, onCheckedChange = { overwrite = it }, label = "覆盖目标文件夹中已存在的同名文件")
        Spacer(Modifier.height(4.dp))
        AppCheckbox(checked = openAfter, onCheckedChange = { openAfter = it }, label = "完成后打开目标文件夹")
        Spacer(Modifier.height(4.dp))
        val conflictHint = when {
            !overwrite -> "同名文件不会被覆盖，自动跳过，已有的其他文件保持不变。"
            conflicts == null -> "正在检查目标文件夹中的同名文件…"
            conflicts == -1 -> "暂时无法检查同名冲突（加密压缩包可能需要正确密码，或压缩包无法读取）；继续解压前会再次确认覆盖。"
            conflicts!! > 0 -> "目标文件夹中已有 ${conflicts} 个同名项目，开始解压前会再次确认覆盖。"
            else -> "目标文件夹中没有同名项目冲突。"
        }
        Text(
            conflictHint,
            color = if (overwrite && (conflicts ?: 0) != 0) colors.danger else colors.textMuted,
            fontSize = 11.sp,
            lineHeight = 17.sp
        )
    }
}

@Composable
private fun InfoContent(state: AppState, d: AppDialog.Info) {
    val colors = LocalAppColors.current
    RegisterDialogEnter(state) { state.closeDialog() }
    DialogFrame(
        title = d.title,
        subtitle = d.subtitle,
        rawTitle = true,
        icon = Icons.Rounded.Info,
        gradient = Color(0xFF1FBF86) to Color(0xFF0B8058),
        width = 540.dp,
        onClose = { state.closeDialog() },
        footer = {
            SoftButton("复制信息", icon = Icons.Rounded.ContentCopy, onClick = {
                copyText(d.rows.joinToString("\n") { "${it.first}: ${it.second}" })
                state.toast("信息已复制到剪贴板", ToastKind.SUCCESS)
            })
            Spacer(Modifier.width(10.dp))
            GradientButton("关闭", onClick = { state.closeDialog() })
        }
    ) {
        Column {
            d.rows.forEachIndexed { index, (label, value) ->
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.Top) {
                    RawText(label, color = colors.textSecondary, fontSize = 12.sp, modifier = Modifier.width(116.dp))
                    RawText(value, color = colors.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f), lineHeight = 18.sp)
                }
                if (index != d.rows.lastIndex) {
                    Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border.copy(alpha = 0.55f)))
                }
            }
        }
    }
}

private fun decodePreviewText(bytes: ByteArray): String {
    val utf = String(bytes, Charsets.UTF_8)
    val bad = utf.count { it == '\uFFFD' }
    return if (bad > 3) runCatching { String(bytes, Charset.forName("GB18030")) }.getOrDefault(utf) else utf
}

private val previewTextExts = setOf(
    "txt", "md", "markdown", "json", "xml", "yml", "yaml", "csv", "tsv", "log", "ini", "cfg", "conf",
    "properties", "kt", "kts", "java", "py", "go", "rs", "c", "cpp", "h", "hpp", "js", "jsx", "ts", "tsx",
    "html", "htm", "css", "scss", "sh", "bat", "cmd", "ps1", "gradle", "toml", "sql", "svg"
)
private val previewImageExts = setOf("png", "jpg", "jpeg", "gif", "bmp", "webp", "ico")

@Composable
private fun PreviewContent(state: AppState, d: AppDialog.Preview) {
    val colors = LocalAppColors.current
    var result by remember(d) { mutableStateOf<PreviewResult?>(null) }
    var loading by remember(d) { mutableStateOf(true) }
    var reload by remember(d) { mutableStateOf(0) }

    DisposableEffect(d) {
        onDispose { state.cancelPreviewRead() }
    }
    RegisterDialogEnter(state) { state.closeDialog() }

    LaunchedEffect(d, reload) {
        state.cancelPreviewRead()
        loading = true
        result = null
        result = state.loadEntryBytes(d.archive, d.entry)
        loading = false
    }

    val name = d.entry.path.substringAfterLast('/')
    DialogFrame(
        title = name,
        subtitle = I18n.translate("内置预览 · ${Formats.formatSize(d.entry.size)} · 来自 ${d.archive.fileName}"),
        rawTitle = true,
        rawSubtitle = true,
        icon = Icons.Rounded.Visibility,
        gradient = Color(0xFF2CC9A0) to Color(0xFF0B7D5E),
        width = 760.dp,
        onClose = { state.closeDialog() },
        footer = {
            SoftButton("提取到文件夹…", icon = Icons.Rounded.Download, enabled = !loading, onClick = {
                val dir = FilePickers.pickDirectory(state.window, "选择保存位置", d.archive.parent)
                if (dir != null) {
                    state.extractEntryToFile(d.archive, d.entry, dir) { out ->
                        if (out != null) state.toast("已提取到：$out", ToastKind.SUCCESS)
                    }
                }
            })
            Spacer(Modifier.width(10.dp))
            GradientButton("关闭", onClick = { state.closeDialog() })
        }
    ) {
        when {
            loading -> {
                Column(
                    modifier = Modifier.fillMaxWidth().height(300.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(color = colors.primary, strokeWidth = 3.dp, modifier = Modifier.size(30.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("正在读取文件内容…", color = colors.textSecondary, fontSize = 12.5.sp)
                }
            }
            result is PreviewResult.NeedPassword -> {
                val msg = (result as PreviewResult.NeedPassword).message
                val wrong = msg.contains("密码错误") || msg.contains("不正确")
                PreviewNotice(
                    icon = Icons.Rounded.Lock,
                    title = if (wrong) "密码错误" else "需要密码",
                    message = msg,
                    color = colors.primary,
                    primaryLabel = if (wrong) "重新输入" else "输入密码",
                    onPrimary = { state.previewPasswordFailed(d.archive, d.entry, wrong) }
                )
            }
            result is PreviewResult.Failed -> {
                val msg = (result as PreviewResult.Failed).message
                PreviewNotice(
                    icon = Icons.Rounded.ErrorOutline,
                    title = "无法预览该文件",
                    message = msg,
                    color = colors.danger,
                    primaryLabel = "重试",
                    onPrimary = { reload++ }
                )
            }
            result is PreviewResult.Success -> {
                val bytes = (result as PreviewResult.Success).bytes
                val ext = Formats.extensionOf(d.entry.path)
                when {
                    ext in previewImageExts -> {
                        val bmp = remember(bytes) {
                            runCatching { org.jetbrains.skia.Image.makeFromEncoded(bytes).toComposeImageBitmap() }.getOrNull()
                        }
                        if (bmp != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(430.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF0A1A12))
                                    .padding(10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = name,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "图片预览 · ${bmp.width} × ${bmp.height} 像素",
                                color = colors.textMuted,
                                fontSize = 11.sp
                            )
                        } else {
                            PreviewNotice(
                                icon = Icons.Rounded.ErrorOutline,
                                title = "图片解码失败",
                                message = "无法识别该图片内容，可能已损坏或格式不受支持。可尝试提取后用其他程序打开。",
                                color = colors.danger
                            )
                        }
                    }
                    ext in previewTextExts -> {
                        val fullText = remember(bytes) { decodePreviewText(bytes) }
                        val shown = if (fullText.length > 150_000) {
                            fullText.take(150_000) + I18n.translate("\n\n…… 内容过长，仅显示前 150000 个字符 …")
                        } else fullText
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(430.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surfaceAlt)
                                .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                                .verticalScroll(rememberScrollState())
                                .padding(14.dp)
                        ) {
                            SelectionContainer {
                                RawText(shown, color = colors.textPrimary, fontSize = 12.sp, lineHeight = 19.sp, fontFamily = FontFamily.Monospace)
                            }
                        }
                    }
                    else -> {
                        val previewType = if (ext.isBlank()) I18n.translate("此类型")
                        else I18n.translate("${ext.uppercase(Locale.ROOT)} 类型")
                        PreviewNotice(
                            icon = Icons.Rounded.InsertDriveFile,
                            title = "暂不支持内置预览 $previewType",
                            message = "该文件大小为 ${Formats.formatSize(d.entry.size)}。你可以把它提取到文件夹，或解压后用系统程序打开。",
                            color = colors.primary,
                            primaryLabel = "用系统程序打开",
                            onPrimary = {
                                val tmp = state.createPreviewTempDir() ?: return@PreviewNotice
                                state.extractEntryToFile(d.archive, d.entry, tmp) { out ->
                                    if (out != null) {
                                        if (!FilePickers.openInSystem(out)) state.toast("无法调用系统程序打开该文件", ToastKind.WARNING)
                                    }
                                }
                            }
                        )
                    }
                }
            }
            else -> Unit
        }
    }
}

@Composable
private fun PreviewNotice(
    icon: ImageVector,
    title: String,
    message: String,
    color: Color,
    primaryLabel: String? = null,
    onPrimary: (() -> Unit)? = null
) {
    val colors = LocalAppColors.current
    Column(
        modifier = Modifier.fillMaxWidth().height(300.dp).padding(horizontal = 30.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(60.dp).clip(RoundedCornerShape(18.dp)).background(color.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text(title, color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Text(message, color = colors.textSecondary, fontSize = 12.5.sp, lineHeight = 20.sp, textAlign = TextAlign.Center)
        if (primaryLabel != null && onPrimary != null) {
            Spacer(Modifier.height(16.dp))
            GradientButton(primaryLabel, onClick = onPrimary, icon = Icons.Rounded.Bolt)
        }
    }
}

@Composable
private fun SettingsContent(state: AppState, d: AppDialog.Settings) {
    val colors = LocalAppColors.current
    val scope = rememberCoroutineScope()
    var theme by remember(d) { mutableStateOf(d.initial.theme) }
    var language by remember(d) { mutableStateOf(d.initial.language) }
    var format by remember(d) { mutableStateOf(d.initial.defaultFormat) }
    var level by remember(d) { mutableStateOf(d.initial.defaultLevel) }
    var customEngine by remember(d) { mutableStateOf(d.initial.customEngine) }
    var openAfterExtract by remember(d) { mutableStateOf(d.initial.openAfterExtract) }
    var confirmDelete by remember(d) { mutableStateOf(d.initial.confirmDelete) }
    var engineError by remember(d) { mutableStateOf<String?>(null) }
    var validating by remember(d) { mutableStateOf(false) }
    var resetArmed by remember(d) { mutableStateOf(false) }

    fun doSave() {
        if (validating) return
        val custom = customEngine.trim()
        validating = true
        engineError = null
        scope.launch {
            val status = withContext(Dispatchers.IO) { SevenZipEngine.locate(custom) }
            validating = false
            if (custom.isNotEmpty() && status.source != "自定义") {
                engineError = "自定义 7z 路径无效或无法运行：$custom\n请检查文件是否存在以及是否有执行权限；当前设置尚未保存。"
            } else {
                state.saveSettings(
                    d.initial.copy(
                        theme = theme,
                        language = language,
                        defaultFormat = format,
                        defaultLevel = level,
                        customEngine = custom,
                        openAfterExtract = openAfterExtract,
                        confirmDelete = confirmDelete
                    )
                )
                state.closeDialog()
            }
        }
    }
    RegisterDialogEnter(state) { doSave() }

    DialogFrame(
        title = "设置",
        subtitle = "361Zip 偏好设置",
        icon = Icons.Rounded.Settings,
        gradient = Color(0xFF16A36B) to Color(0xFF075E40),
        width = 580.dp,
        onClose = { state.closeDialog() },
        footer = {
            SoftButton("配置目录", icon = Icons.Rounded.FolderOpen, onClick = { state.openSettingsFolder() })
            Spacer(Modifier.weight(1f))
            if (resetArmed) {
                GradientButton(
                    text = "再次点击确认恢复",
                    icon = Icons.Rounded.WarningAmber,
                    gradient = listOf(Color(0xFFFF7A7A), Color(0xFFDC3545)),
                    onClick = {
                        resetArmed = false
                        state.resetSettings()
                        state.closeDialog()
                    }
                )
                Spacer(Modifier.width(10.dp))
            } else {
                SoftButton("恢复默认", icon = Icons.Rounded.Refresh, onClick = { resetArmed = true })
                Spacer(Modifier.width(10.dp))
            }
            SoftButton("取消", onClick = { state.closeDialog() })
            Spacer(Modifier.width(10.dp))
            GradientButton(
                text = if (validating) "正在校验内核…" else "保存设置",
                icon = Icons.Rounded.Check,
                enabled = !validating,
                onClick = { doSave() }
            )
        }
    ) {
        SettingsSection("切换语言")
        Text(
            "选择界面显示语言，点击即可实时预览；点击“保存设置”后生效并记住选择。",
            color = colors.textMuted,
            fontSize = 11.sp
        )
        Spacer(Modifier.height(8.dp))
        AppLanguage.entries.chunked(5).forEachIndexed { rowIndex, rowLanguages ->
            if (rowIndex > 0) Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                rowLanguages.forEach { lang ->
                    SoftButton(
                        text = lang.nativeName,
                        onClick = {
                            language = lang
                            I18n.current = lang
                        },
                        selected = language == lang,
                        height = 34.dp,
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(5 - rowLanguages.size) { Spacer(Modifier.weight(1f)) }
            }
        }

        Spacer(Modifier.height(14.dp))
        SettingsSection("外观")
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                Text("界面主题", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Text("点击即可实时预览，取消后恢复原主题", color = colors.textMuted, fontSize = 11.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SoftButton("浅色", onClick = {
                    theme = ThemeMode.LIGHT
                    state.previewTheme(ThemeMode.LIGHT)
                }, selected = theme == ThemeMode.LIGHT, icon = Icons.Rounded.Palette, height = 34.dp, fontSize = 12.sp)
                SoftButton("深色", onClick = {
                    theme = ThemeMode.DARK
                    state.previewTheme(ThemeMode.DARK)
                }, selected = theme == ThemeMode.DARK, icon = Icons.Rounded.Palette, height = 34.dp, fontSize = 12.sp)
            }
        }

        Spacer(Modifier.height(14.dp))
        SettingsSection("压缩默认值")
        Text("默认压缩格式", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(7.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FormatOption("ZIP", "兼容各类系统与设备", format == ArchiveFormat.ZIP, { format = ArchiveFormat.ZIP }, Modifier.weight(1f))
            FormatOption("7Z", "更高压缩率，可加密文件名", format == ArchiveFormat.SEVEN_ZIP, { format = ArchiveFormat.SEVEN_ZIP }, Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        Text("默认压缩强度", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(7.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CompressionLevel.entries.forEach { lvl ->
                SoftButton(lvl.label, onClick = { level = lvl }, selected = level == lvl, height = 34.dp, fontSize = 12.sp, modifier = Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(level.hint, color = colors.textMuted, fontSize = 11.sp)

        Spacer(Modifier.height(14.dp))
        SettingsSection("操作习惯")
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Column(Modifier.weight(1f)) {
                Text("解压完成后打开目标文件夹", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Text("使用系统文件管理器查看解压结果", color = colors.textMuted, fontSize = 11.sp)
            }
            AppSwitch(checked = openAfterExtract, onCheckedChange = { openAfterExtract = it })
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Column(Modifier.weight(1f)) {
                Text("删除压缩包内条目前先确认", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Text("避免误删压缩包中的重要内容", color = colors.textMuted, fontSize = 11.sp)
            }
            AppSwitch(checked = confirmDelete, onCheckedChange = { confirmDelete = it })
        }

        Spacer(Modifier.height(14.dp))
        SettingsSection("7-Zip 内核")
        Text("自定义 7z 可执行文件（留空则自动使用内置内核）", color = colors.textSecondary, fontSize = 11.5.sp)
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppTextField(
                value = customEngine,
                onValueChange = {
                    customEngine = it
                    engineError = null
                },
                placeholder = "留空使用内置 7-Zip 26.06",
                leadingIcon = Icons.Rounded.Bolt,
                modifier = Modifier.weight(1f),
                height = 38.dp
            )
            Spacer(Modifier.width(8.dp))
            SoftButton("浏览…", onClick = {
                val start = customEngine.takeIf { it.isNotBlank() }?.let { runCatching { Paths.get(it).parent }.getOrNull() } ?: Paths.get(System.getProperty("user.home"))
                val picked = FilePickers.pickFile(state.window, "选择 7z 可执行文件", start)
                if (picked != null) {
                    customEngine = picked.toString()
                    engineError = null
                }
            }, height = 38.dp)
        }
        Spacer(Modifier.height(8.dp))
        val customTrim = customEngine.trim()
        val dirty = customTrim != d.initial.customEngine
        val currentEngine = state.engine
        val statusOk = !dirty && engineError == null && !validating && currentEngine?.available == true
        val dotColor = when {
            engineError != null -> colors.danger
            validating || dirty -> colors.warning
            currentEngine?.available == true -> colors.success
            else -> colors.warning
        }
        val statusTitle = when {
            validating -> I18n.translate("正在校验自定义 7z 内核…")
            engineError != null -> I18n.translate("自定义 7z 校验失败，请修正后重试")
            dirty -> I18n.translate(if (customTrim.isEmpty()) "将恢复使用内置 7-Zip 内核（保存后生效）"
            else "自定义路径已修改，保存后会立即校验")
            else -> currentEngine?.localizedMessage() ?: I18n.translate("正在检测 7-Zip 内核…")
        }
        val statusDetail = when {
            engineError != null -> customTrim
            dirty && customTrim.isNotEmpty() -> customTrim
            validating -> customTrim
            else -> currentEngine?.binary?.toString()
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(colors.surfaceAlt)
                .border(1.dp, if (engineError != null) colors.danger.copy(alpha = 0.45f) else colors.border, RoundedCornerShape(10.dp))
                .padding(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(7.dp).clip(RoundedCornerShape(4.dp)).background(dotColor))
                Spacer(Modifier.width(7.dp))
                Column(Modifier.weight(1f)) {
                    RawText(statusTitle, color = colors.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    if (!statusDetail.isNullOrBlank()) {
                        RawText(statusDetail, color = colors.textMuted, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (statusOk) {
                    Text("校验通过", color = colors.success, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        if (engineError != null) {
            Spacer(Modifier.height(8.dp))
            InlineError(engineError!!)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "361Zip 使用 7-Zip 作为压缩 / 解压内核。7-Zip 是 Igor Pavlov 的开源项目，遵循 LGPL-2.1+ 等许可。",
            color = colors.textMuted,
            fontSize = 11.sp,
            lineHeight = 17.sp
        )
    }
}

@Composable
private fun SettingsSection(title: String) {
    val colors = LocalAppColors.current
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 10.dp)) {
        Box(Modifier.width(3.dp).height(12.dp).clip(RoundedCornerShape(2.dp)).background(colors.primary))
        Spacer(Modifier.width(7.dp))
        Text(title, color = colors.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun AboutContent(state: AppState) {
    val colors = LocalAppColors.current
    RegisterDialogEnter(state) { state.closeDialog() }
    DialogFrame(
        title = "关于 361Zip",
        subtitle = "开源 · 免费 · 纯净的压缩软件",
        icon = Icons.Rounded.AutoAwesome,
        gradient = Color(0xFF2BC48A) to Color(0xFF0B8F62),
        width = 520.dp,
        onClose = { state.closeDialog() },
        footer = {
            SoftButton("复制邮箱", icon = Icons.Rounded.ContentCopy, onClick = {
                copyText(AUTHOR_EMAIL)
                state.toast("邮箱已复制：$AUTHOR_EMAIL", ToastKind.SUCCESS)
            })
            Spacer(Modifier.width(10.dp))
            SoftButton("GitHub 主页", icon = Icons.Rounded.OpenInNew, onClick = { FilePickers.browse(PROJECT_URL) })
            Spacer(Modifier.width(10.dp))
            GradientButton("关闭", onClick = { state.closeDialog() })
        }
    ) {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            AppLogo(92.dp)
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text("361", color = colors.textPrimary, fontSize = 25.sp, fontWeight = FontWeight.Black)
                Text("Zip", color = colors.primary, fontSize = 25.sp, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.height(3.dp))
            Text("版本 v$APP_VERSION · 极速、安全、纯净的开源压缩软件", color = colors.textSecondary, fontSize = 12.sp)
            Spacer(Modifier.height(12.dp))
            Text(
                "361Zip 是完全开源、无广告、无账号、无追踪的桌面压缩软件。所有压缩与解压都在你的电脑本地完成，文件不会离开本机。",
                color = colors.textSecondary,
                fontSize = 12.5.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(420.dp)
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AboutChip(Icons.Rounded.Shield, "本地离线处理")
                AboutChip(Icons.Rounded.Code, "开源免费")
                AboutChip(Icons.Rounded.Security, "无广告 / 无追踪")
            }
            Spacer(Modifier.height(16.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surfaceAlt)
                    .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 4.dp)
            ) {
                AboutInfoRow(Icons.Rounded.Link, "项目主页", PROJECT_URL, onClick = { FilePickers.browse(PROJECT_URL) })
                Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border.copy(alpha = 0.6f)))
                AboutInfoRow(Icons.Rounded.Email, "联系作者", AUTHOR_EMAIL, onClick = {
                    copyText(AUTHOR_EMAIL)
                    state.toast("邮箱已复制：$AUTHOR_EMAIL", ToastKind.SUCCESS)
                }, secondaryAction = {
                    SoftButton("发邮件", onClick = { FilePickers.browse("mailto:$AUTHOR_EMAIL") }, height = 28.dp, fontSize = 11.sp)
                })
                Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border.copy(alpha = 0.6f)))
                AboutInfoRow(Icons.Rounded.Security, "开源许可", "MIT License（本程序）· 7-Zip 26.06（LGPL-2.1+）")
                Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border.copy(alpha = 0.6f)))
                AboutInfoRow(Icons.Rounded.Archive, "第三方组件", "7-Zip · https://www.7-zip.org", onClick = { FilePickers.browse("https://www.7-zip.org") })
            }
            Spacer(Modifier.height(12.dp))
            Text("© 2026 looomix · 感谢使用 361Zip", color = colors.textMuted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun AboutChip(icon: ImageVector, text: String) {
    val colors = LocalAppColors.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(colors.primarySoft)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(5.dp))
        Text(text, color = colors.primary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun AboutInfoRow(
    icon: ImageVector,
    label: String,
    value: String,
    onClick: (() -> Unit)? = null,
    secondaryAction: (@Composable () -> Unit)? = null
) {
    val colors = LocalAppColors.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .then(if (onClick != null) Modifier.hoverable(interaction).pointerHoverIcon(PointerIcon.Hand).clickable(interactionSource = interaction, indication = null, onClick = onClick) else Modifier)
            .background(if (hovered && onClick != null) colors.hover else Color.Transparent)
            .padding(horizontal = 6.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, color = colors.textSecondary, fontSize = 12.sp, modifier = Modifier.width(72.dp))
        Text(
            value,
            color = if (onClick != null) colors.primary else colors.textPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (secondaryAction != null) {
            Spacer(Modifier.width(8.dp))
            secondaryAction()
        }
    }
}

@Composable
fun TaskDialog(state: AppState, task: TaskState) {
    val colors = LocalAppColors.current
    val shape = RoundedCornerShape(20.dp)
    var now by remember(task.startedAt) { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(task.startedAt) {
        while (true) {
            delay(500)
            now = System.currentTimeMillis()
        }
    }
    val elapsedSeconds = ((now - task.startedAt) / 1000).coerceAtLeast(0)
    val indeterminate = task.indeterminate || task.percent <= 0
    val infinite = rememberInfiniteTransition(label = "task-flow")
    val flow by infinite.animateFloat(
        initialValue = 0.12f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "flow-width"
    )
    DialogOverlay(onDismiss = null) {
        Column(
            modifier = Modifier
                .width(440.dp)
                .shadow(28.dp, shape, ambientColor = Color(0x33061F15), spotColor = Color(0x44061F15))
                .clip(shape)
                .background(colors.surface)
                .border(1.dp, colors.border, shape)
                .padding(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF26C489), Color(0xFF0A8F5F)))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Archive, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(task.title, color = colors.textPrimary, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(2.dp))
                    RawText(task.subtitle, color = colors.textSecondary, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.height(18.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(colors.primarySoft)
            ) {
                val fraction = if (indeterminate) flow else task.percent.coerceIn(2, 100) / 100f
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction = fraction.coerceIn(0.04f, 1f))
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            Brush.horizontalGradient(
                                if (indeterminate) listOf(Color(0x6634D399), Color(0xFF34D399), Color(0xFF0A8F5F), Color(0x660A8F5F))
                                else listOf(Color(0xFF34D399), Color(0xFF0A8F5F))
                            )
                        )
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    task.message.ifBlank { "正在处理…" },
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    if (indeterminate) "${elapsedSeconds}s" else "${task.percent}% · ${elapsedSeconds}s",
                    color = colors.primary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                Text("处理期间请勿关闭窗口 · 按 Esc 可取消任务", color = colors.textMuted, fontSize = 11.sp, modifier = Modifier.weight(1f))
                SoftButton("取消任务", onClick = { state.requestCancelTask() }, height = 34.dp, fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun ToastHost(state: AppState) {
    val toast = state.toast ?: return
    val colors = LocalAppColors.current
    val interaction = remember(toast) { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    LaunchedEffect(hovered) {
        state.setToastHovered(hovered)
    }
    val (icon, tint) = when (toast.kind) {
        ToastKind.SUCCESS -> Icons.Rounded.CheckCircle to Color(0xFF3DD598)
        ToastKind.ERROR -> Icons.Rounded.ErrorOutline to Color(0xFFFF7A7A)
        ToastKind.WARNING -> Icons.Rounded.WarningAmber to Color(0xFFFFC24A)
        ToastKind.INFO -> Icons.Rounded.Info to Color(0xFF5ED6B0)
    }
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Row(
            modifier = Modifier
                .padding(bottom = 52.dp, start = 24.dp, end = 24.dp)
                .widthIn(max = 680.dp)
                .shadow(18.dp, RoundedCornerShape(12.dp))
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF12261D))
                .hoverable(interaction)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(toast.text, color = Color(0xFFF0FBF5), fontSize = 12.5.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (toast.actionLabel != null && toast.onAction != null) {
                Spacer(Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color(0xFF2BC48A))
                        .clickable {
                            toast.onAction.invoke()
                            state.dismissToast()
                        }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(toast.actionLabel, color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.width(6.dp))
            CircleIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = "关闭提示",
                onClick = { state.dismissToast() },
                size = 24.dp,
                iconSize = 13.dp,
                tint = Color(0xFFB5D6C5),
                hoverBase = Color.White.copy(alpha = 0.12f)
            )
        }
    }
}