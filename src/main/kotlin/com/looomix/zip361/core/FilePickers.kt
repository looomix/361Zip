package com.looomix.zip361.core

import java.util.Locale
import java.awt.Component
import java.awt.Desktop
import java.net.URI
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import javax.swing.JFileChooser
import javax.swing.SwingUtilities

object FilePickers {

    private fun <T> onEdt(block: () -> T): T {
        if (SwingUtilities.isEventDispatchThread()) return block()
        var result: T? = null
        var error: Throwable? = null
        SwingUtilities.invokeAndWait {
            try {
                result = block()
            } catch (t: Throwable) {
                error = t
            }
        }
        error?.let { throw it }
        @Suppress("UNCHECKED_CAST")
        return result as T
    }

    fun pickFiles(
        parent: Component?,
        title: String,
        startDir: Path?,
        multi: Boolean = true,
        directories: Boolean = false,
        files: Boolean = true
    ): List<Path> = onEdt {
        val chooser = JFileChooser(startDir?.toFile() ?: Paths.get(System.getProperty("user.home")).toFile())
        chooser.dialogTitle = I18n.translate(title)
        chooser.isMultiSelectionEnabled = multi
        chooser.fileSelectionMode = when {
            directories && !files -> JFileChooser.DIRECTORIES_ONLY
            directories && files -> JFileChooser.FILES_AND_DIRECTORIES
            else -> JFileChooser.FILES_ONLY
        }
        chooser.isAcceptAllFileFilterUsed = true
        if (chooser.showOpenDialog(parent) == JFileChooser.APPROVE_OPTION) {
            val selected = if (multi) chooser.selectedFiles.toList() else listOfNotNull(chooser.selectedFile)
            selected.map { it.toPath() }
        } else emptyList()
    }

    fun pickSave(parent: Component?, title: String, initial: Path, extension: String): Path? = onEdt {
        val chooser = JFileChooser(initial.parent?.toFile() ?: Paths.get(System.getProperty("user.home")).toFile())
        chooser.dialogTitle = I18n.translate(title)
        chooser.selectedFile = initial.toFile()
        if (chooser.showSaveDialog(parent) == JFileChooser.APPROVE_OPTION) {
            var target = chooser.selectedFile.toPath()
            var name = target.fileName?.toString()?.trim().orEmpty()
            if (name.isBlank()) {
                name = initial.fileName?.toString()?.trim().orEmpty().ifBlank { "archive" }
                target = target.resolveSibling(name)
            }
            if (extension.isNotBlank() && !name.lowercase(Locale.ROOT).endsWith(".${extension.lowercase(Locale.ROOT)}")) {
                target = target.resolveSibling("$name.$extension")
            }
            target
        } else null
    }

    fun pickDirectory(parent: Component?, title: String, startDir: Path?): Path? = onEdt {
        val chooser = JFileChooser(startDir?.toFile() ?: Paths.get(System.getProperty("user.home")).toFile())
        chooser.dialogTitle = I18n.translate(title)
        chooser.fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
        chooser.isMultiSelectionEnabled = false
        if (chooser.showOpenDialog(parent) == JFileChooser.APPROVE_OPTION) chooser.selectedFile?.toPath() else null
    }

    fun pickFile(parent: Component?, title: String, startDir: Path?): Path? = pickFiles(parent, title, startDir, multi = false).firstOrNull()

    fun openInSystem(path: Path): Boolean {
        return runCatching {
            if (!Files.exists(path)) return false
            if (!Desktop.isDesktopSupported()) return false
            Desktop.getDesktop().open(path.toFile())
            true
        }.getOrDefault(false)
    }

    fun browse(url: String): Boolean {
        return runCatching {
            if (!Desktop.isDesktopSupported()) return false
            val uri = URI(url)
            val desktop = Desktop.getDesktop()
            if (uri.scheme == "mailto") {
                if (desktop.isSupported(Desktop.Action.MAIL)) desktop.mail(uri) else desktop.browse(URI("https://github.com/looomix/361Zip"))
            } else {
                desktop.browse(uri)
            }
            true
        }.getOrDefault(false)
    }
}