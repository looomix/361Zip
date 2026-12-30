package com.looomix.zip361.core

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.concurrent.ConcurrentHashMap

/**
 * Lightweight runtime localization. Chinese source text is used as the lookup key so
 * existing UI copy stays readable and new strings can safely fall back to Chinese.
 */
object I18n {
    var current: AppLanguage by mutableStateOf(AppLanguage.ZH_CN)

    private data class Rule(
        val regex: Regex,
        val groupToPlaceholder: List<Int>,
        val template: String
    )

    private class Pack(
        val exact: Map<String, String>,
        val rules: List<Rule>,
        val phrases: List<Pair<String, String>>
    )

    private val packs = ConcurrentHashMap<AppLanguage, Pack>()
    private val cache = ConcurrentHashMap<String, String>()

    fun translate(text: String): String {
        val lang = current
        if (lang == AppLanguage.ZH_CN || text.isEmpty()) return text
        val cacheKey = lang.code + "\u0000" + text
        cache[cacheKey]?.let { return it }
        val result = translateFor(text, lang) ?: if (lang != AppLanguage.EN) translateFor(text, AppLanguage.EN) else null
        val finalValue = result ?: text
        // Dynamic strings (paths, error messages, toasts) are also cached; keep the cache bounded
        // so a long-running session cannot grow memory without limit.
        if (cache.size >= 4096) cache.clear()
        cache[cacheKey] = finalValue
        return finalValue
    }

    /**
     * Translates only exact keys and placeholder templates, without the phrase-substitution
     * fallback. Use for arbitrary error text that may contain user file names, so a file
     * literally named like a UI key is not rewritten inside the diagnostic message.
     */
    fun translateMessage(text: String): String {
        val lang = current
        if (lang == AppLanguage.ZH_CN || text.isEmpty()) return text
        val result = translateFor(text, lang, allowPhrases = false)
            ?: if (lang != AppLanguage.EN) translateFor(text, AppLanguage.EN, allowPhrases = false) else null
        return result ?: text
    }

    /** Force a translation for a specific language instead of the active one. */
    fun translate(text: String, language: AppLanguage): String {
        if (language == AppLanguage.ZH_CN || text.isEmpty()) return text
        val result = translateFor(text, language)
            ?: if (language != AppLanguage.EN) translateFor(text, AppLanguage.EN) else null
        return result ?: text
    }

    private fun translateFor(text: String, language: AppLanguage, allowPhrases: Boolean = true): String? {
        if (language == AppLanguage.ZH_CN) return null
        val pack = pack(language)
        pack.exact[text]?.let { return it }
        for (rule in pack.rules) {
            val match = rule.regex.matchEntire(text) ?: continue
            val values = arrayOfNulls<String>(16)
            rule.groupToPlaceholder.forEachIndexed { groupIndex, placeholder ->
                val value = match.groupValues.getOrNull(groupIndex + 1).orEmpty()
                if (placeholder < values.size && values[placeholder] == null) values[placeholder] = value
            }
            return Regex("\\{(\\d+)}").replace(rule.template) { m ->
                val idx = m.groupValues[1].toIntOrNull() ?: -1
                if (idx in values.indices) values[idx].orEmpty() else m.value
            }
        }
        if (allowPhrases && text.any { it.code in 0x4E00..0x9FFF }) {
            var out = text
            var changed = false
            for ((key, value) in pack.phrases) {
                if (out.contains(key)) {
                    out = out.replace(key, value)
                    changed = true
                }
            }
            if (changed && out.none { it.code in 0x4E00..0x9FFF }) return out
        }
        return null
    }

    private fun pack(lang: AppLanguage): Pack = packs.computeIfAbsent(lang) { load(it) }

    private fun load(lang: AppLanguage): Pack {
        val exact = LinkedHashMap<String, String>()
        val stream = I18n::class.java.getResourceAsStream("/i18n/${lang.code}.tsv")
        if (stream != null) {
            stream.bufferedReader(Charsets.UTF_8).useLines { lines ->
                lines.forEach { line ->
                    if (line.isBlank() || line.startsWith("#")) return@forEach
                    val tab = line.indexOf('\t')
                    if (tab <= 0) return@forEach
                    val key = unescape(line.substring(0, tab))
                    val value = unescape(line.substring(tab + 1))
                    if (key.isNotEmpty()) exact[key] = value
                }
            }
        }
        val rules = exact.entries
            .filter { it.key.contains('{') }
            .map { (key, value) -> buildRule(key, value) }
            .sortedByDescending { it.regex.pattern.length }
        val phrases = exact.entries
            .filter { !it.key.contains('{') && it.key.length >= 2 }
            .sortedByDescending { it.key.length }
            .map { it.key to it.value }
        return Pack(exact, rules, phrases)
    }

    private fun buildRule(key: String, value: String): Rule {
        val literal = StringBuilder()
        val regex = StringBuilder("^")
        val placeholders = ArrayList<Int>()
        var i = 0
        while (i < key.length) {
            if (key[i] == '{') {
                val end = key.indexOf('}', i + 1)
                if (end > i + 1) {
                    val idx = key.substring(i + 1, end).toIntOrNull()
                    if (idx != null) {
                        regex.append("(.+?)")
                        placeholders.add(idx)
                        i = end + 1
                        continue
                    }
                }
            }
            val ch = key[i]
            if (ch == '.' || ch == '\\' || ch == '^' || ch == '$' || ch == '*' || ch == '+' || ch == '?' || ch == '(' || ch == ')' || ch == '[' || ch == ']' || ch == '{' || ch == '}' || ch == '|') regex.append('\\')
            regex.append(ch)
            literal.append(ch)
            i++
        }
        regex.append('$')
        return Rule(Regex(regex.toString()), placeholders, value)
    }

    private fun unescape(s: String): String {
        val out = StringBuilder(s.length)
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c == '\\' && i + 1 < s.length) {
                when (val n = s[i + 1]) {
                    'n' -> { out.append('\n'); i += 2; continue }
                    'r' -> { out.append('\r'); i += 2; continue }
                    't' -> { out.append('\t'); i += 2; continue }
                    '\\' -> { out.append('\\'); i += 2; continue }
                    else -> { out.append(n); i += 2; continue }
                }
            }
            out.append(c)
            i++
        }
        return out.toString()
    }
}

