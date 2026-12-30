package com.yaash.offvox.commands

import android.content.Context

object ConfigAssetLoader {
    fun loadVoiceCommandParser(context: Context, language: String): VoiceCommandParser {
        val code = language.lowercase().substringBefore('-')
        val raw = readAssetOrNull(context, "voice_commands/$code.json")
            ?: readAssetOrNull(context, "voice_commands/en.json")
            ?: return VoiceCommandParser(emptyMap())
        return runCatching { VoiceCommandParser.fromJson(raw) }
            .getOrElse { VoiceCommandParser(emptyMap()) }
    }

    fun loadDictionaryReplacer(
        context: Context,
        language: String,
        customOverrides: Map<String, String>
    ): DictionaryReplacer {
        val code = language.lowercase().substringBefore('-')
        val raw = readAssetOrNull(context, "dictionaries/$code.json")
        return DictionaryReplacer.fromJson(raw, customOverrides)
    }

    private fun readAssetOrNull(context: Context, path: String): String? {
        return runCatching {
            context.assets.open(path).bufferedReader().use { it.readText() }
        }.getOrNull()
    }
}
