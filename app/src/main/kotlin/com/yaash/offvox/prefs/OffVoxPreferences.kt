package com.yaash.offvox.prefs

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONObject

class OffVoxPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var activeLanguage: String
        get() = prefs.getString(KEY_ACTIVE_LANGUAGE, "en") ?: "en"
        set(value) = prefs.edit().putString(KEY_ACTIVE_LANGUAGE, value.lowercase()).apply()

    var activePackId: String
        get() = prefs.getString(KEY_ACTIVE_PACK_ID, "") ?: ""
        set(value) = prefs.edit().putString(KEY_ACTIVE_PACK_ID, value).apply()

    var highContrastLight: Boolean
        get() = prefs.getBoolean(KEY_HIGH_CONTRAST_LIGHT, false)
        set(value) = prefs.edit().putBoolean(KEY_HIGH_CONTRAST_LIGHT, value).apply()

    var hapticsEnabled: Boolean
        get() = prefs.getBoolean(KEY_HAPTICS_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_HAPTICS_ENABLED, value).apply()

    var voiceCommandsEnabled: Boolean
        get() = prefs.getBoolean(KEY_VOICE_COMMANDS_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_VOICE_COMMANDS_ENABLED, value).apply()

    var paragraphModelEnabled: Boolean
        get() = prefs.getBoolean(KEY_PARA_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_PARA_ENABLED, value).apply()

    var lowCpuMode: Boolean
        get() = prefs.getBoolean(KEY_LOW_CPU, false)
        set(value) = prefs.edit().putBoolean(KEY_LOW_CPU, value).apply()

    var beamWidth: Int
        get() = prefs.getInt(KEY_BEAM_WIDTH, 4).coerceIn(1, 8)
        set(value) = prefs.edit().putInt(KEY_BEAM_WIDTH, value.coerceIn(1, 8)).apply()

    /**
     * Button scale percentage: 100 (normal), 120 (large), 140 (extra large).
     */
    var buttonScalePercent: Int
        get() = prefs.getInt(KEY_BUTTON_SCALE, 100).coerceIn(90, 150)
        set(value) = prefs.edit().putInt(KEY_BUTTON_SCALE, value.coerceIn(90, 150)).apply()

    fun getCustomReplacements(language: String): Map<String, String> {
        val raw = prefs.getString(KEY_CUSTOM_DICT_PREFIX + language.lowercase(), null) ?: return emptyMap()
        return runCatching {
            val json = JSONObject(raw)
            val result = LinkedHashMap<String, String>()
            val keys = json.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                result[k] = json.optString(k, "")
            }
            result
        }.getOrDefault(emptyMap())
    }

    fun setCustomReplacements(language: String, map: Map<String, String>) {
        val json = JSONObject()
        for ((k, v) in map) {
            val key = k.trim()
            if (key.isNotEmpty() && v.isNotEmpty()) {
                json.put(key, v)
            }
        }
        prefs.edit().putString(KEY_CUSTOM_DICT_PREFIX + language.lowercase(), json.toString()).apply()
    }

    fun registerListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun unregisterListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
    }

    companion object {
        private const val PREFS_NAME = "offvox_prefs"
        private const val KEY_ACTIVE_LANGUAGE = "active_language"
        private const val KEY_ACTIVE_PACK_ID = "active_pack_id"
        private const val KEY_HIGH_CONTRAST_LIGHT = "high_contrast_light"
        private const val KEY_HAPTICS_ENABLED = "haptics_enabled"
        private const val KEY_VOICE_COMMANDS_ENABLED = "voice_commands_enabled"
        private const val KEY_PARA_ENABLED = "paragraph_model_enabled"
        private const val KEY_LOW_CPU = "low_cpu_mode"
        private const val KEY_BEAM_WIDTH = "beam_width"
        private const val KEY_BUTTON_SCALE = "button_scale_percent"
        private const val KEY_CUSTOM_DICT_PREFIX = "custom_dict_"
    }
}
