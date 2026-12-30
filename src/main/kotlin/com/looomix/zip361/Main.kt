package com.looomix.zip361

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.looomix.zip361.core.I18n
import com.looomix.zip361.core.Location
import com.looomix.zip361.core.ThemeMode
import com.looomix.zip361.ui.App
import com.looomix.zip361.ui.AppState
import com.looomix.zip361.ui.AppTheme
import com.looomix.zip361.ui.appIconPainter
import kotlinx.coroutines.delay
import java.awt.Dimension
import java.awt.Frame
import java.awt.GraphicsEnvironment
import java.awt.KeyEventDispatcher
import java.awt.KeyboardFocusManager
import java.awt.datatransfer.DataFlavor
import java.awt.dnd.DnDConstants
import java.awt.dnd.DropTarget
import java.awt.dnd.DropTargetAdapter
import java.awt.dnd.DropTargetDragEvent
import java.awt.dnd.DropTargetDropEvent
import java.awt.dnd.DropTargetEvent
import java.awt.event.KeyEvent
import java.io.File
import java.nio.file.Paths

fun main(args: Array<String>) = application {
    val windowState = rememberWindowState(
        width = 1260.dp,
        height = 820.dp,
        position = WindowPosition(Alignment.Center)
    )
    val scope = rememberCoroutineScope()
    val stateHolder = remember { mutableStateOf<AppState?>(null) }
    Window(
        onCloseRequest = {
            val current = stateHolder.value
            if (current != null) current.requestExit() else exitApplication()
        },
        title = "361Zip",
        icon = appIconPainter,
        state = windowState
    ) {
        val state = remember {
            AppState(scope, window, ::exitApplication).also { stateHolder.value = it }
        }

        LaunchedEffect(window, state) {
            runCatching { window.minimumSize = Dimension(1080, 690) }
            runCatching { window.dropTarget = createDropTarget(window, state) }
            val saved = state.settings
            if (saved.windowX != null && saved.windowY != null) {
                delay(50)
                runCatching {
                    val bounds = GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds
                    val w = saved.windowWidth.coerceIn(1080, bounds.width.coerceAtLeast(1080))
                    val h = saved.windowHeight.coerceIn(690, bounds.height.coerceAtLeast(690))
                    val x = saved.windowX!!.coerceIn(bounds.x, maxOf(bounds.x, bounds.x + bounds.width - w))
                    val y = saved.windowY!!.coerceIn(bounds.y, maxOf(bounds.y, bounds.y + bounds.height - h))
                    window.setBounds(x, y, w, h)
                }
            }
            if (saved.windowMaximized) {
                runCatching { window.extendedState = window.extendedState or Frame.MAXIMIZED_BOTH }
            }
        }

        LaunchedEffect(args) {
            if (args.isNotEmpty()) {
                val paths = args.mapNotNull { runCatching { Paths.get(it) }.getOrNull() }
                if (paths.isNotEmpty()) state.handleOpenFiles(paths)
                else state.toast("启动参数中的路径无效", com.looomix.zip361.ui.ToastKind.WARNING)
            }
        }

        LaunchedEffect(window, state) {
            while (true) {
                delay(1500)
                runCatching {
                    val maximized = (window.extendedState and Frame.MAXIMIZED_BOTH) != 0
                    if (!maximized) {
                        val b = window.bounds
                        val s = state.settings
                        if (b.width >= 1080 && b.height >= 690 &&
                            (b.width != s.windowWidth || b.height != s.windowHeight ||
                                b.x != s.windowX || b.y != s.windowY)
                        ) {
                            state.saveWindowBounds(b.width, b.height, b.x, b.y, false)
                        }
                    }
                }
            }
        }

        DisposableEffect(window, state) {
            val dispatcher = KeyEventDispatcher { e ->
                state.ctrlHeld = e.isControlDown || e.isMetaDown
                state.shiftHeld = e.isShiftDown
                if (e.id != KeyEvent.KEY_PRESSED) return@KeyEventDispatcher false
                val ctrl = e.isControlDown || e.isMetaDown
                val alt = e.isAltDown

                // Esc: close dialog > cancel task (with confirmation) > clear filter.
                if (e.keyCode == KeyEvent.VK_ESCAPE) {
                    when {
                        state.dialog != null -> {
                            state.closeDialog()
                            true
                        }
                        state.task != null -> {
                            state.requestCancelTask()
                            true
                        }
                        state.preparing -> {
                            state.cancelPreparing()
                            true
                        }
                        state.textFocus.isAnyFocused -> false
                        state.filter.isNotEmpty() -> {
                            state.clearFilterAndBlur()
                            true
                        }
                        else -> false
                    }
                } else if (state.dialog != null) {
                    if (e.keyCode == KeyEvent.VK_ENTER) {
                        // Let a focused button handle Enter itself; only fall back to the dialog default action
                        // when focus is in a text field or nowhere in particular.
                        if (state.textFocus.isActionFocused) return@KeyEventDispatcher false
                        val handler = state.dialogEnterHandler
                        if (handler != null) {
                            handler()
                            true
                        } else false
                    } else false
                } else if (state.task != null) {
                    false
                } else if (state.textFocus.isAnyFocused) {
                    // Never let Delete/F5/Ctrl+O fire while the user is typing in a text field.
                    false
                } else {
                    when {
                        ctrl && e.keyCode == KeyEvent.VK_O -> {
                            state.openArchiveFileDialog()
                            true
                        }
                        ctrl && e.keyCode == KeyEvent.VK_F -> {
                            state.requestFilterFocus()
                            true
                        }
                        ctrl && e.keyCode == KeyEvent.VK_A -> {
                            state.selectAll()
                            true
                        }
                        e.keyCode == KeyEvent.VK_F5 -> {
                            state.refresh()
                            true
                        }
                        e.keyCode == KeyEvent.VK_DELETE -> {
                            if (state.canDelete) {
                                state.deleteSelected()
                                true
                            } else false
                        }
                        e.keyCode == KeyEvent.VK_ENTER -> {
                            if (state.selectedItem != null) {
                                state.openSelected()
                                true
                            } else false
                        }
                        e.keyCode == KeyEvent.VK_UP -> {
                            state.selectRelative(-1)
                            true
                        }
                        e.keyCode == KeyEvent.VK_DOWN -> {
                            state.selectRelative(1)
                            true
                        }
                        e.keyCode == KeyEvent.VK_HOME -> {
                            state.selectFirst()
                            true
                        }
                        e.keyCode == KeyEvent.VK_END -> {
                            state.selectLast()
                            true
                        }
                        e.keyCode == KeyEvent.VK_BACK_SPACE -> {
                            if (state.canGoUp) {
                                state.goUp()
                                true
                            } else false
                        }
                        alt && e.keyCode == KeyEvent.VK_LEFT -> {
                            if (state.canGoBack) {
                                state.goBack()
                                true
                            } else false
                        }
                        alt && e.keyCode == KeyEvent.VK_RIGHT -> {
                            if (state.canGoForward) {
                                state.goForward()
                                true
                            } else false
                        }
                        else -> {
                            val ch = e.keyChar
                            if (!ctrl && !alt && ch != KeyEvent.CHAR_UNDEFINED && ch.isLetterOrDigit()) {
                                state.typeAheadSelect(ch)
                                true
                            } else {
                                false
                            }
                        }
                    }
                }
            }
            KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(dispatcher)
            onDispose {
                KeyboardFocusManager.getCurrentKeyboardFocusManager().removeKeyEventDispatcher(dispatcher)
            }
        }

        LaunchedEffect(state.location, I18n.current) {
            val label = when (val loc = state.location) {
                is Location.Fs -> loc.dir.fileName?.toString() ?: loc.dir.toString()
                is Location.Archive -> loc.archive.fileName?.toString() ?: I18n.translate("压缩包")
            }
            runCatching { window.title = "361Zip - $label" }
        }

        DisposableEffect(window, state) {
            onDispose {
                runCatching {
                    val maximized = (window.extendedState and Frame.MAXIMIZED_BOTH) != 0
                    val bounds = window.bounds
                    val saved = state.settings
                    if (maximized) {
                        state.saveWindowBounds(
                            saved.windowWidth,
                            saved.windowHeight,
                            saved.windowX ?: bounds.x,
                            saved.windowY ?: bounds.y,
                            maximized = true
                        )
                    } else {
                        state.saveWindowBounds(bounds.width, bounds.height, bounds.x, bounds.y, maximized = false)
                    }
                }
            }
        }

        DisposableEffect(state) {
            onDispose { state.dispose() }
        }

        AppTheme(dark = (state.themePreview ?: state.settings.theme) == ThemeMode.DARK) {
            App(state)
        }
    }
}

private fun createDropTarget(window: java.awt.Window, state: AppState): DropTarget {
    val adapter = object : DropTargetAdapter() {
        fun canAccept(): Boolean = state.dialog == null && state.task == null && !state.preparing

        override fun dragEnter(dtde: DropTargetDragEvent) {
            if (canAccept()) {
                dtde.acceptDrag(DnDConstants.ACTION_COPY)
                state.dragActive = true
            } else {
                dtde.rejectDrag()
                state.dragActive = false
            }
        }

        override fun dragOver(dtde: DropTargetDragEvent) {
            if (canAccept()) {
                dtde.acceptDrag(DnDConstants.ACTION_COPY)
                state.dragActive = true
            } else {
                dtde.rejectDrag()
                state.dragActive = false
            }
        }

        override fun dragExit(dtde: DropTargetEvent) {
            state.dragActive = false
        }

        override fun drop(dtde: DropTargetDropEvent) {
            state.dragActive = false
            try {
                dtde.acceptDrop(DnDConstants.ACTION_COPY)
                val data = dtde.transferable.getTransferData(DataFlavor.javaFileListFlavor)
                @Suppress("UNCHECKED_CAST")
                val files = (data as? List<File>) ?: emptyList()
                if (files.isNotEmpty()) {
                    state.handleOpenFiles(files.map { it.toPath() })
                }
                dtde.dropComplete(true)
            } catch (_: Exception) {
                runCatching { dtde.dropComplete(false) }
            }
        }
    }
    return DropTarget(window, DnDConstants.ACTION_COPY, adapter, true)
}