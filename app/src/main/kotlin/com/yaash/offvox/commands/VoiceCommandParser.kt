package com.yaash.offvox.commands

import org.json.JSONObject

enum class VoiceCommand {
    UNDO,
    DELETE,
    NEWLINE,
    SEND,
    CLEAR_ALL
}

/**
 * Matches spoken utterances against decoupled JSON alias configs from
 * `config/voice_commands/<lang>.json`.
 */
class VoiceCommandParser(private val aliasToCommand: Map<String, VoiceCommand>) {

    fun parse(rawText: String): VoiceCommand? {
        val normalized = normalize(rawText)
        if (normalized.isEmpty()) return null
        return aliasToCommand[normalized]
    }

    companion object {
        internal fun normalize(text: String): String {
            return text
                .trim()
                .lowercase()
                .replace(Regex("[.,!?।。？！\"'()\\[\\]{}:;\\-]+$"), "")
                .replace(Regex("\\s+"), " ")
                .trim()
        }

        fun fromJson(jsonString: String): VoiceCommandParser {
            val root = JSONObject(jsonString)
            val commandsObj = root.optJSONObject("commands") ?: return VoiceCommandParser(emptyMap())
            val map = LinkedHashMap<String, VoiceCommand>()
            val mapping = listOf(
                "undo" to VoiceCommand.UNDO,
                "delete" to VoiceCommand.DELETE,
                "newline" to VoiceCommand.NEWLINE,
                "send" to VoiceCommand.SEND,
                "clear_all" to VoiceCommand.CLEAR_ALL
            )
            for ((key, cmd) in mapping) {
                val arr = commandsObj.optJSONArray(key) ?: continue
                for (i in 0 until arr.length()) {
                    val alias = normalize(arr.optString(i, ""))
                    if (alias.isNotEmpty()) {
                        map[alias] = cmd
                    }
                }
            }
            return VoiceCommandParser(map)
        }
    }
}
