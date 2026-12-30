package com.yaash.offvox.commands

import org.json.JSONObject

/**
 * Applies preset starter word-replacements (`config/dictionaries/<lang>.json`)
 * plus user-defined custom overrides.
 */
class DictionaryReplacer(replacements: Map<String, String>) {
    private val entries: List<Pair<Regex, String>> = replacements
        .entries
        .filter { it.key.isNotBlank() && it.value.isNotEmpty() }
        .sortedByDescending { it.key.length }
        .map { (from, to) ->
            val escaped = Regex.escape(from.trim())
            val isAsciiWord = from.trim().all { it.code < 128 && (it.isLetterOrDigit() || it == ' ') }
            val pattern = if (isAsciiWord) {
                Regex("(?i)\\b$escaped\\b")
            } else {
                Regex(escaped)
            }
            pattern to to
        }

    fun apply(text: String): String {
        if (text.isEmpty() || entries.isEmpty()) return text
        var out = text
        for ((regex, replacement) in entries) {
            out = regex.replace(out, Regex.escapeReplacement(replacement))
        }
        // Clean up spaces introduced before punctuation replacements (e.g. "hello ." -> "hello.")
        return out.replace(Regex("\\s+([.,?!।])"), "$1")
    }

    companion object {
        fun fromJson(
            jsonString: String?,
            customOverrides: Map<String, String> = emptyMap()
        ): DictionaryReplacer {
            val merged = LinkedHashMap<String, String>()
            if (!jsonString.isNullOrBlank()) {
                runCatching {
                    val root = JSONObject(jsonString)
                    val obj = root.optJSONObject("replacements")
                    if (obj != null) {
                        val keys = obj.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            val v = obj.optString(k, "")
                            if (k.isNotBlank() && v.isNotEmpty()) {
                                merged[k] = v
                            }
                        }
                    }
                }
            }
            merged.putAll(customOverrides)
            return DictionaryReplacer(merged)
        }
    }
}
