package com.looomix.zip361.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.TooltipArea
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.looomix.zip361.core.FileKind
import androidx.compose.ui.input.pointer.PointerIcon

class TextInputFocusTracker {
    private val focused = mutableSetOf<Any>()
    private val actionFocused = mutableSetOf<Any>()
    private val countState = androidx.compose.runtime.mutableStateOf(0)
    private val actionCountState = androidx.compose.runtime.mutableStateOf(0)
    val isAnyFocused: Boolean get() = countState.value > 0

    /** True while any button/toolbar action owns keyboard focus, so Enter should activate it. */
    val isActionFocused: Boolean get() = actionCountState.value > 0

    fun setFocused(id: Any, focusedNow: Boolean) {
        val changed = if (focusedNow) focused.add(id) else focused.remove(id)
        if (changed) countState.value = focused.size
    }

    fun setActionFocused(id: Any, focusedNow: Boolean) {
        val changed = if (focusedNow) actionFocused.add(id) else actionFocused.remove(id)
        if (changed) actionCountState.value = actionFocused.size
    }
}

val LocalTextInputFocusTracker = staticCompositionLocalOf<TextInputFocusTracker?> { null }

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppTooltip(
    text: String,
    modifier: Modifier = Modifier,
    localized: Boolean = true,
    content: @Composable () -> Unit
) {
    if (text.isBlank()) {
        content()
        return
    }
    val colors = LocalAppColors.current
    TooltipArea(
        modifier = modifier,
        delayMillis = 550,
        tooltip = {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.textPrimary.copy(alpha = 0.95f))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                if (localized) {
                    Text(text, color = colors.surface, fontSize = 12.sp, maxLines = 5, overflow = TextOverflow.Ellipsis)
                } else {
                    RawText(text, color = colors.surface, fontSize = 12.sp, maxLines = 5, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    ) {
        content()
    }
}

private fun KeyEvent.isActivationKey(): Boolean =
    type == KeyEventType.KeyDown && (key == Key.Enter || key == Key.NumPadEnter || key == Key.Spacebar)

val appIconPainter: Painter? by lazy {
    try {
        val stream = AppState::class.java.getResourceAsStream("/icon.png")
        if (stream == null) null else BitmapPainter(
            org.jetbrains.skia.Image.makeFromEncoded(stream.use { it.readBytes() }).toComposeImageBitmap()
        )
    } catch (_: Exception) {
        null
    }
}

fun iconForKind(kind: FileKind): ImageVector = when (kind) {
    FileKind.FOLDER -> Icons.Rounded.Folder
    FileKind.ARCHIVE -> Icons.Rounded.Archive
    FileKind.IMAGE -> Icons.Rounded.Image
    FileKind.VIDEO -> Icons.Rounded.Movie
    FileKind.AUDIO -> Icons.Rounded.MusicNote
    FileKind.DOCUMENT -> Icons.Rounded.Description
    FileKind.CODE -> Icons.Rounded.Code
    FileKind.EXECUTABLE -> Icons.Rounded.Settings
    FileKind.GENERIC -> Icons.Rounded.InsertDriveFile
}

@Composable
fun AppLogo(size: Dp, modifier: Modifier = Modifier) {
    val painter = appIconPainter
    if (painter != null) {
        Image(
            painter = painter,
            contentDescription = "361Zip Logo",
            modifier = modifier.size(size)
        )
    } else {
        Box(
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(size * 0.24f))
                .background(Brush.linearGradient(listOf(Color(0xFF34D399), Color(0xFF08744B)))),
            contentAlignment = Alignment.Center
        ) {
            Text("361", color = Color.White, fontWeight = FontWeight.Black, fontSize = (size.value * 0.34f).sp)
        }
    }
}

@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    height: Dp = 40.dp,
    gradient: List<Color>? = null,
    contentColor: Color = Color.White,
    fontSize: TextUnit = 13.sp,
    corner: Dp = 10.dp
) {
    val colors = LocalAppColors.current
    val baseGradient = gradient ?: listOf(colors.primary, colors.primaryDeep)
    val interaction = remember { MutableInteractionSource() }
    val tracker = LocalTextInputFocusTracker.current
    val actionId = remember { Any() }
    DisposableEffect(tracker, actionId) { onDispose { tracker?.setActionFocused(actionId, false) } }
    val hovered by interaction.collectIsHoveredAsState()
    val focused by interaction.collectIsFocusedAsState()
    val lighten by animateFloatAsState(if (hovered && enabled) 0.12f else 0f, tween(120), label = "btnLight")
    val shape = RoundedCornerShape(corner)
    val bgColors = baseGradient.map { androidx.compose.ui.graphics.lerp(it, Color.White, lighten) }
    Box(
        modifier = modifier
            .height(height)
            .alpha(if (enabled) 1f else 0.42f)
            .shadow(if (hovered && enabled) 10.dp else 3.dp, shape, ambientColor = baseGradient.last().copy(alpha = 0.35f), spotColor = baseGradient.last().copy(alpha = 0.45f))
            .clip(shape)
            .background(Brush.horizontalGradient(bgColors))
            .then(if (focused && enabled) Modifier.border(2.dp, Color.White.copy(alpha = 0.9f), shape) else Modifier)
            .then(
                if (enabled) Modifier
                    .hoverable(interaction)
                    .onFocusChanged { tracker?.setActionFocused(actionId, it.isFocused) }
                    .focusable(interactionSource = interaction)
                    .onKeyEvent { if (it.isActivationKey()) { onClick(); true } else false }
                    .pointerHoverIcon(PointerIcon.Hand)
                    .clickable(interactionSource = interaction, indication = null, onClick = onClick)
                else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(17.dp))
            }
            Text(text, color = contentColor, fontSize = fontSize, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
fun SoftButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    height: Dp = 38.dp,
    selected: Boolean = false,
    textColor: Color? = null,
    fontSize: TextUnit = 13.sp
) {
    val colors = LocalAppColors.current
    val interaction = remember { MutableInteractionSource() }
    val tracker = LocalTextInputFocusTracker.current
    val actionId = remember { Any() }
    DisposableEffect(tracker, actionId) { onDispose { tracker?.setActionFocused(actionId, false) } }
    val hovered by interaction.collectIsHoveredAsState()
    val focused by interaction.collectIsFocusedAsState()
    val bg = when {
        selected -> colors.primarySoft
        hovered && enabled -> colors.hover
        else -> colors.surface
    }
    val borderColor = when {
        focused && enabled -> colors.primary
        selected -> colors.primary.copy(alpha = 0.55f)
        hovered && enabled -> colors.primary.copy(alpha = 0.45f)
        else -> colors.border
    }
    val fg = textColor ?: if (selected) colors.primary else colors.textPrimary
    Row(
        modifier = modifier
            .height(height)
            .alpha(if (enabled) 1f else 0.42f)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(if (focused && enabled) 1.6.dp else 1.dp, borderColor, RoundedCornerShape(10.dp))
            .then(
                if (enabled) Modifier
                    .hoverable(interaction)
                    .onFocusChanged { tracker?.setActionFocused(actionId, it.isFocused) }
                    .focusable(interactionSource = interaction)
                    .onKeyEvent { if (it.isActivationKey()) { onClick(); true } else false }
                    .pointerHoverIcon(PointerIcon.Hand)
                    .clickable(interactionSource = interaction, indication = null, onClick = onClick)
                else Modifier
            )
            .padding(horizontal = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, color = fg, fontSize = fontSize, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun CircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color? = null,
    size: Dp = 32.dp,
    iconSize: Dp = 18.dp,
    hoverBase: Color? = null
) {
    val colors = LocalAppColors.current
    val interaction = remember { MutableInteractionSource() }
    val tracker = LocalTextInputFocusTracker.current
    val actionId = remember { Any() }
    DisposableEffect(tracker, actionId) { onDispose { tracker?.setActionFocused(actionId, false) } }
    val hovered by interaction.collectIsHoveredAsState()
    val focused by interaction.collectIsFocusedAsState()
    val fg = tint ?: colors.textSecondary
    val bg = when {
        focused && enabled -> colors.primarySoft
        hovered && enabled -> hoverBase ?: colors.hover
        else -> Color.Transparent
    }
    Box(
        modifier = modifier
            .size(size)
            .alpha(if (enabled) 1f else 0.32f)
            .clip(CircleShape)
            .background(bg)
            .then(if (focused && enabled) Modifier.border(1.5.dp, colors.primary, CircleShape) else Modifier)
            .then(
                if (enabled) Modifier
                    .hoverable(interaction)
                    .onFocusChanged { tracker?.setActionFocused(actionId, it.isFocused) }
                    .focusable(interactionSource = interaction)
                    .onKeyEvent { if (it.isActivationKey()) { onClick(); true } else false }
                    .pointerHoverIcon(PointerIcon.Hand)
                    .clickable(interactionSource = interaction, indication = null, onClick = onClick)
                else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = fg, modifier = Modifier.size(iconSize))
    }
}

@Composable
fun ToolbarAction(
    label: String,
    icon: ImageVector,
    gradient: Pair<Color, Color>,
    onClick: () -> Unit,
    enabled: Boolean = true,
    tooltip: String? = null
) {
    val colors = LocalAppColors.current
    val interaction = remember { MutableInteractionSource() }
    val tracker = LocalTextInputFocusTracker.current
    val actionId = remember { Any() }
    DisposableEffect(tracker, actionId) { onDispose { tracker?.setActionFocused(actionId, false) } }
    val hovered by interaction.collectIsHoveredAsState()
    val focused by interaction.collectIsFocusedAsState()
    val anim by animateFloatAsState(if (hovered && enabled) 1f else 0f, tween(130), label = "toolHover")
    val shape = RoundedCornerShape(12.dp)
    AppTooltip(tooltip ?: label) {
    Column(
        modifier = Modifier
            .width(74.dp)
            .height(74.dp)
            .alpha(if (enabled) 1f else 0.36f)
            .clip(shape)
            .background(if (hovered && enabled) colors.primarySoft.copy(alpha = 0.8f) else Color.Transparent)
            .then(if (focused && enabled) Modifier.border(1.5.dp, colors.primary, shape) else Modifier)
            .then(
                if (enabled) Modifier
                    .hoverable(interaction)
                    .onFocusChanged { tracker?.setActionFocused(actionId, it.isFocused) }
                    .focusable(interactionSource = interaction)
                    .onKeyEvent { if (it.isActivationKey()) { onClick(); true } else false }
                    .pointerHoverIcon(PointerIcon.Hand)
                    .clickable(interactionSource = interaction, indication = null, onClick = onClick)
                else Modifier
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        val tileShape = RoundedCornerShape(13.dp)
        Box(
            modifier = Modifier
                .size(44.dp)
                .shadow(if (hovered && enabled) 10.dp else 4.dp, tileShape, ambientColor = gradient.second.copy(alpha = 0.4f), spotColor = gradient.second.copy(alpha = 0.45f))
                .clip(tileShape)
                .background(Brush.linearGradient(listOf(
                    androidx.compose.ui.graphics.lerp(gradient.first, Color.White, anim * 0.14f),
                    androidx.compose.ui.graphics.lerp(gradient.second, Color.White, anim * 0.08f)
                ))),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(23.dp))
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = label,
            color = if (hovered && enabled) colors.primary else colors.textSecondary,
            fontSize = 11.5.sp,
            fontWeight = if (hovered && enabled) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1
        )
    }
    }
}

@Composable
fun FileTypeBadge(kind: FileKind, size: Dp = 28.dp, iconOverride: ImageVector? = null) {
    val (c1, c2) = kindGradient(kind)
    val shape = RoundedCornerShape(size * 0.27f)
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(Brush.linearGradient(listOf(c1, c2))),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = iconOverride ?: iconForKind(kind),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(size * 0.56f)
        )
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    val colors = LocalAppColors.current
    Row(modifier = modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(3.dp).height(11.dp).clip(RoundedCornerShape(2.dp)).background(colors.primary.copy(alpha = 0.75f)))
        Spacer(Modifier.width(7.dp))
        Text(text, color = colors.textMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp)
    }
}

@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = "",
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true,
    enabled: Boolean = true,
    isPassword: Boolean = false,
    height: Dp? = null,
    fontSize: TextUnit = 13.sp,
    readOnly: Boolean = false,
    onKeyEvent: ((KeyEvent) -> Boolean)? = null
) {
    val colors = LocalAppColors.current
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val tracker = LocalTextInputFocusTracker.current
    val fieldId = remember { Any() }
    DisposableEffect(tracker, fieldId) {
        onDispose { tracker?.setFocused(fieldId, false) }
    }
    val shape = RoundedCornerShape(10.dp)
    val borderColor = when {
        !enabled -> colors.border.copy(alpha = 0.6f)
        focused -> colors.primary
        else -> colors.border
    }
    val bg = if (enabled) colors.inputBg else colors.inputBg.copy(alpha = 0.55f)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .height(height ?: Dp.Unspecified)
            .onFocusChanged { tracker?.setFocused(fieldId, it.isFocused) }
            .then(if (onKeyEvent != null) Modifier.onPreviewKeyEvent { onKeyEvent(it) } else Modifier),
        enabled = enabled,
        readOnly = readOnly,
        singleLine = singleLine,
        textStyle = TextStyle(
            color = if (enabled) colors.textPrimary else colors.textMuted,
            fontSize = fontSize,
            fontWeight = FontWeight.Normal
        ),
        cursorBrush = SolidColor(colors.primary),
        visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
        interactionSource = interaction,
        decorationBox = { inner ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (height != null) Modifier.height(height) else Modifier)
                    .clip(shape)
                    .background(bg)
                    .border(if (focused) 1.6.dp else 1.dp, borderColor, shape)
                    .padding(horizontal = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (leadingIcon != null) {
                    Icon(leadingIcon, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(7.dp))
                }
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty() && placeholder.isNotEmpty()) {
                        Text(placeholder, color = colors.textMuted, fontSize = fontSize, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    inner()
                }
                if (trailingIcon != null) {
                    Spacer(Modifier.width(6.dp))
                    trailingIcon()
                }
            }
        }
    )
}

@Composable
fun AppCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = LocalAppColors.current
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.45f)
            .clip(RoundedCornerShape(8.dp))
            .then(if (enabled) Modifier.pointerHoverIcon(PointerIcon.Hand).clickable(interactionSource = interaction, indication = null) { onCheckedChange(!checked) } else Modifier)
            .padding(vertical = 5.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val shape = RoundedCornerShape(5.dp)
        Box(
            modifier = Modifier
                .size(17.dp)
                .clip(shape)
                .background(if (checked) colors.primary else colors.surface)
                .border(1.5.dp, if (checked) colors.primary else colors.borderStrong, shape),
            contentAlignment = Alignment.Center
        ) {
            if (checked) Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
        }
        Spacer(Modifier.width(8.dp))
        Text(label, color = colors.textPrimary, fontSize = 13.sp)
    }
}

@Composable
fun AppSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = LocalAppColors.current
    val interaction = remember { MutableInteractionSource() }
    val bg by animateColorAsState(if (checked) colors.primary else colors.borderStrong, tween(140), label = "switchBg")
    val knobOffset by animateFloatAsState(if (checked) 1f else 0f, tween(160), label = "switchKnob")
    Box(
        modifier = modifier
            .width(40.dp)
            .height(22.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(RoundedCornerShape(11.dp))
            .background(bg)
            .then(if (enabled) Modifier.pointerHoverIcon(PointerIcon.Hand).clickable(interactionSource = interaction, indication = null) { onCheckedChange(!checked) } else Modifier)
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .padding(start = if (knobOffset > 0.5f) 18.dp else 0.dp)
                .size(16.dp)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

@Composable
fun DividerLine(color: Color? = null, thickness: Dp = 1.dp, modifier: Modifier = Modifier) {
    val colors = LocalAppColors.current
    Box(modifier = modifier.fillMaxWidth().height(thickness).background(color ?: colors.border))
}

@Composable
fun VerticalSeparator(height: Dp = 42.dp) {
    val colors = LocalAppColors.current
    Box(Modifier.width(1.dp).height(height).background(colors.border.copy(alpha = 0.8f)))
}