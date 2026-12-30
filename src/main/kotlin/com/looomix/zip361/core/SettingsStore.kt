package com.looomix.zip361.core

import java.util.Locale
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.StandardCopyOption
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Properties

class SettingsStore(
    private val settingsFile: Path = Platform.appDataDir.resolve("settings.properties"),
    private val allowLegacyMigration: Boolean = true
) {

    /** Non-null when the last load had to recover from a damaged settings file. */
    var lastNotice: String? = null
        private set

    fun load(): AppSettings {
        lastNotice = null
        val fileExisted = Files.exists(settingsFile)
        if (fileExisted) {
            try {
                val props = Properties()
                Files.newInputStream(settingsFile).use { props.load(it) }
                val settings = parse(props)
                return settings
            } catch (e: Exception) {
                val backup = backupCorruptFile()
                lastNotice = if (backup != null) {
                    "设置文件已损坏，已备份为 ${backup.fileName} 并恢复默认设置。"
                } else {
                    "设置文件已损坏，已恢复默认设置。"
                }
                return AppSettings()
            }
        }

        // One-time migration from the 365Zip version or earlier preference storage.
        val migrated = if (allowLegacyMigration) loadLegacy() else null
        if (migrated != null) {
            runCatching { writeFile(migrated) }
            return migrated
        }
        return AppSettings()
    }

    fun save(settings: AppSettings): Boolean = writeFile(settings)

    private fun parse(props: Properties): AppSettings {
        val get = { key: String -> props.getProperty(key) }

        fun enumValue(name: String, default: String): String {
            val raw = get(name) ?: return default
            return raw.trim().ifEmpty { default }
        }

        val themeRaw = enumValue("theme", ThemeMode.LIGHT.name)
        val theme = ThemeMode.entries.firstOrNull { it.name == themeRaw }
            ?: throw IllegalArgumentException("invalid theme: $themeRaw")
        val formatRaw = enumValue("format", ArchiveFormat.ZIP.name)
        val format = ArchiveFormat.entries.firstOrNull { it.name == formatRaw }
            ?: throw IllegalArgumentException("invalid format: $formatRaw")
        val levelRaw = enumValue("level", CompressionLevel.NORMAL.name)
        val level = CompressionLevel.entries.firstOrNull { it.name == levelRaw }
            ?: throw IllegalArgumentException("invalid level: $levelRaw")

        fun boolValue(name: String, default: Boolean): Boolean {
            val raw = get(name) ?: return default
            return raw.trim().lowercase(Locale.ROOT).toBooleanStrictOrNull()
                ?: throw IllegalArgumentException("invalid boolean $name: $raw")
        }

        fun intValue(name: String, default: Int): Int {
            val raw = get(name) ?: return default
            return raw.trim().toIntOrNull()?.takeIf { it > 0 }
                ?: throw IllegalArgumentException("invalid int $name: $raw")
        }

        fun nullableInt(name: String): Int? {
            val raw = get(name)?.trim().orEmpty()
            if (raw.isEmpty()) return null
            return raw.toIntOrNull() ?: throw IllegalArgumentException("invalid int $name: $raw")
        }

        fun boundedInt(name: String, default: Int, min: Int, max: Int): Int =
            get(name)?.trim()?.toIntOrNull()?.coerceIn(min, max) ?: default

        val recentRaw = get("recent").orEmpty()
        val recent = PathKeys.dedupeRecent(recentRaw.split('\n'), 12)
        return AppSettings(
            theme = theme,
            language = AppLanguage.fromCode(get("language")) ?: AppLanguage.systemDefault(),
            defaultFormat = format,
            defaultLevel = level,
            customEngine = get("engine").orEmpty(),
            openAfterExtract = boolValue("openAfterExtract", false),
            confirmDelete = boolValue("confirmDelete", true),
            recent = recent,
            windowWidth = intValue("windowWidth", 1260),
            windowHeight = intValue("windowHeight", 820),
            windowX = nullableInt("windowX"),
            windowY = nullableInt("windowY"),
            windowMaximized = boolValue("windowMaximized", false),
            colSizeWidth = boundedInt("colSizeWidth", 96, 72, 260),
            colPackedWidth = boundedInt("colPackedWidth", 96, 72, 260),
            colTypeWidth = boundedInt("colTypeWidth", 126, 72, 260),
            colDateWidth = boundedInt("colDateWidth", 142, 72, 260)
        )
    }

    private fun backupCorruptFile(): Path? {
        return runCatching {
            val stamp = SimpleDateFormat("yyyyMMdd-HHmmss").format(Date())
            var backup = settingsFile.resolveSibling("settings.properties.corrupt-$stamp")
            var n = 1
            while (Files.exists(backup)) {
                backup = settingsFile.resolveSibling("settings.properties.corrupt-$stamp-${n++}")
            }
            Files.move(settingsFile, backup, StandardCopyOption.REPLACE_EXISTING)
            backup
        }.getOrNull()
    }

    private fun loadLegacy(): AppSettings? {
        // 1) Old java.util.prefs storage (365Zip v1.0.0).
        for (node in listOf("com/looomix/zip365", "com/looomix/zip361")) {
            val migrated = runCatching {
                val prefs = java.util.prefs.Preferences.userRoot().node(node)
                val keys = prefs.keys()
                if (keys.isEmpty()) return@runCatching null
                val props = Properties()
                for (k in keys) prefs.get(k, null)?.let { props.setProperty(k, it) }
                runCatching { parse(props) }.getOrNull()
            }.getOrNull()
            if (migrated != null) return migrated
        }
        // 2) Old fallback properties file next to the old app data folder.
        val home = Paths.get(System.getProperty("user.home"))
        val legacyFiles = buildList {
            if (Platform.isWindows) {
                val local = System.getenv("LOCALAPPDATA")?.takeIf { it.isNotBlank() }?.let { Paths.get(it) }
                    ?: home.resolve("AppData/Local")
                add(local.resolve("365Zip").resolve("settings.properties"))
                add(local.resolve("361Zip").resolve("settings.properties"))
            } else {
                add(home.resolve(".365zip").resolve("settings.properties"))
                add(home.resolve(".361zip").resolve("settings.properties"))
            }
        }
        for (legacy in legacyFiles) {
            if (legacy == settingsFile || !Files.isRegularFile(legacy)) continue
            val migrated = runCatching {
                val props = Properties()
                Files.newInputStream(legacy).use { props.load(it) }
                parse(props)
            }.getOrNull()
            if (migrated != null) return migrated
        }
        return null
    }

    private fun writeFile(settings: AppSettings): Boolean {
        val tmp = settingsFile.resolveSibling("settings.properties.tmp")
        return try {
            Files.createDirectories(settingsFile.parent)
            val props = Properties()
            props.setProperty("theme", settings.theme.name)
            props.setProperty("language", settings.language.code)
            props.setProperty("format", settings.defaultFormat.name)
            props.setProperty("level", settings.defaultLevel.name)
            props.setProperty("engine", settings.customEngine)
            props.setProperty("openAfterExtract", settings.openAfterExtract.toString())
            props.setProperty("confirmDelete", settings.confirmDelete.toString())
            props.setProperty("recent", settings.recent.joinToString("\n"))
            props.setProperty("windowWidth", settings.windowWidth.toString())
            props.setProperty("windowHeight", settings.windowHeight.toString())
            settings.windowX?.let { props.setProperty("windowX", it.toString()) }
            settings.windowY?.let { props.setProperty("windowY", it.toString()) }
            props.setProperty("windowMaximized", settings.windowMaximized.toString())
            props.setProperty("colSizeWidth", settings.colSizeWidth.toString())
            props.setProperty("colPackedWidth", settings.colPackedWidth.toString())
            props.setProperty("colTypeWidth", settings.colTypeWidth.toString())
            props.setProperty("colDateWidth", settings.colDateWidth.toString())
            Files.newOutputStream(tmp).use { out ->
                props.store(out, "361Zip settings")
            }
            try {
                Files.move(tmp, settingsFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
            } catch (_: Exception) {
                Files.move(tmp, settingsFile, StandardCopyOption.REPLACE_EXISTING)
            }
            true
        } catch (_: Exception) {
            runCatching { Files.deleteIfExists(tmp) }
            false
        }
    }
}