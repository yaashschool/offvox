package com.yaash.offvox.models

import org.json.JSONObject

data class SupportFileSpec(
    val id: String,
    val fileName: String,
    val installedName: String,
    val url: String,
    val compressedSizeBytes: Long,
    val sha256Compressed: String,
    val required: Boolean
)

data class LanguagePackSpec(
    val id: String,
    val displayName: String,
    val nativeName: String,
    val primaryLanguage: String,
    val languages: List<String>,
    val featured: Boolean,
    val fileName: String,
    val installedName: String,
    val url: String,
    val compressedSizeBytes: Long,
    val sha256Compressed: String
)

data class ModelManifest(
    val schemaVersion: Int,
    val source: String,
    val vad: SupportFileSpec,
    val para: SupportFileSpec?,
    val lid: SupportFileSpec?,
    val packs: List<LanguagePackSpec>
) {
    fun findPackById(id: String): LanguagePackSpec? = packs.firstOrNull { it.id == id }

    fun findPackForLanguage(language: String): LanguagePackSpec? {
        val code = language.lowercase()
        return packs.firstOrNull { code in it.languages.map(String::lowercase) }
    }

    companion object {
        fun fromJson(jsonString: String): ModelManifest {
            val root = JSONObject(jsonString)
            val shared = root.getJSONObject("shared")
            val vad = parseSupport(shared.getJSONObject("vad"))
            val para = shared.optJSONObject("para")?.let(::parseSupport)
            val lid = shared.optJSONObject("lid")?.let(::parseSupport)

            val packsArr = root.getJSONArray("packs")
            val packs = ArrayList<LanguagePackSpec>(packsArr.length())
            for (i in 0 until packsArr.length()) {
                val obj = packsArr.getJSONObject(i)
                val langsArr = obj.getJSONArray("languages")
                val langs = List(langsArr.length()) { idx -> langsArr.getString(idx) }
                packs.add(
                    LanguagePackSpec(
                        id = obj.getString("id"),
                        displayName = obj.getString("displayName"),
                        nativeName = obj.getString("nativeName"),
                        primaryLanguage = obj.getString("primaryLanguage"),
                        languages = langs,
                        featured = obj.optBoolean("featured", false),
                        fileName = obj.getString("fileName"),
                        installedName = obj.getString("installedName"),
                        url = obj.getString("url"),
                        compressedSizeBytes = obj.getLong("compressedSizeBytes"),
                        sha256Compressed = obj.getString("sha256Compressed")
                    )
                )
            }

            return ModelManifest(
                schemaVersion = root.optInt("schemaVersion", 1),
                source = root.optString("source", ""),
                vad = vad,
                para = para,
                lid = lid,
                packs = packs
            )
        }

        private fun parseSupport(obj: JSONObject): SupportFileSpec {
            return SupportFileSpec(
                id = obj.getString("id"),
                fileName = obj.getString("fileName"),
                installedName = obj.getString("installedName"),
                url = obj.getString("url"),
                compressedSizeBytes = obj.getLong("compressedSizeBytes"),
                sha256Compressed = obj.getString("sha256Compressed"),
                required = obj.optBoolean("required", false)
            )
        }
    }
}
