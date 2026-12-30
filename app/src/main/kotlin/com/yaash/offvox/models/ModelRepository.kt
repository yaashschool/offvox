package com.yaash.offvox.models

import android.content.Context
import java.io.File

/**
 * Manages installed TinyASR model packs and support files in app-private storage (`filesDir/models`).
 */
class ModelRepository(private val context: Context) {
    val modelsDir: File
        get() = File(context.filesDir, "models").also { if (!it.exists()) it.mkdirs() }

    val manifest: ModelManifest by lazy {
        val raw = context.assets.open("models_manifest.json").bufferedReader().use { it.readText() }
        ModelManifest.fromJson(raw)
    }

    fun getVadFile(): File = File(modelsDir, manifest.vad.installedName)

    fun isVadInstalled(): Boolean = getVadFile().let { it.exists() && it.length() > 100_000L }

    fun getParaFile(): File? {
        val spec = manifest.para ?: return null
        return File(modelsDir, spec.installedName)
    }

    fun isParaInstalled(): Boolean = getParaFile()?.let { it.exists() && it.length() > 10_000L } == true

    fun getPackFile(installedName: String): File = File(modelsDir, File(installedName).name)

    fun getPackFile(pack: LanguagePackSpec): File = getPackFile(pack.installedName)

    fun isPackInstalled(pack: LanguagePackSpec): Boolean {
        val f = getPackFile(pack)
        return f.exists() && f.length() > 1_000_000L
    }

    fun getInstalledPacks(): List<LanguagePackSpec> = manifest.packs.filter(::isPackInstalled)

    /**
     * Returns any extra custom `.tzf` files imported manually that are not listed in the manifest.
     */
    fun getCustomImportedPackFiles(): List<File> {
        val known = manifest.packs.map { it.installedName }.toSet()
        return modelsDir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".tzf", ignoreCase = true) && it.name !in known }
            ?.sortedBy { it.name }
            .orEmpty()
    }

    fun hasAnyModelInstalled(): Boolean {
        return isVadInstalled() && (getInstalledPacks().isNotEmpty() || getCustomImportedPackFiles().isNotEmpty())
    }

    /**
     * Resolves the best installed `.tzf` pack for the requested language / preferred pack ID.
     */
    fun resolvePackFile(preferredPackId: String, activeLanguage: String): Pair<File, LanguagePackSpec?>? {
        if (preferredPackId.isNotBlank()) {
            val pack = manifest.findPackById(preferredPackId)
            if (pack != null && isPackInstalled(pack)) {
                return getPackFile(pack) to pack
            }
            val customFile = getPackFile(preferredPackId)
            if (customFile.exists() && customFile.name.endsWith(".tzf", ignoreCase = true)) {
                return customFile to null
            }
        }
        val langMatch = manifest.packs.firstOrNull { pack ->
            isPackInstalled(pack) && pack.languages.any { it.equals(activeLanguage, ignoreCase = true) }
        }
        if (langMatch != null) {
            return getPackFile(langMatch) to langMatch
        }
        val firstInstalled = getInstalledPacks().firstOrNull()
        if (firstInstalled != null) {
            return getPackFile(firstInstalled) to firstInstalled
        }
        val firstCustom = getCustomImportedPackFiles().firstOrNull()
        return firstCustom?.let { it to null }
    }

    fun deletePack(pack: LanguagePackSpec): Boolean {
        val f = getPackFile(pack)
        return !f.exists() || f.delete()
    }

    fun deleteCustomFile(fileName: String): Boolean {
        val f = File(modelsDir, File(fileName).name)
        return !f.exists() || f.delete()
    }

    fun totalStorageBytes(): Long {
        return modelsDir.listFiles()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L
    }
}
