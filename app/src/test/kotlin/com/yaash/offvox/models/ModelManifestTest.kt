package com.yaash.offvox.models

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ModelManifestTest {
    @Test
    fun loadsManifestWithRequiredLaunchPacks() {
        val f = File("../config/models_manifest.json")
        val raw = if (f.exists()) f.readText() else File("config/models_manifest.json").readText()
        val manifest = ModelManifest.fromJson(raw)

        assertTrue(manifest.vad.required)
        assertEquals(64, manifest.vad.sha256Compressed.length)
        assertNotNull(manifest.findPackForLanguage("en"))
        assertNotNull(manifest.findPackForLanguage("hi"))
        assertNotNull(manifest.findPackForLanguage("ta"))
        assertEquals("en-es-it-pt", manifest.findPackForLanguage("en")?.id)
    }

    @Test
    fun everyDownloadComesFromOurOwnRelease() {
        val f = File("../config/models_manifest.json")
        val raw = if (f.exists()) f.readText() else File("config/models_manifest.json").readText()
        val manifest = ModelManifest.fromJson(raw)
        val release = "https://github.com/yaashschool/offvox/releases/download/models-v1/"

        val files = listOfNotNull(manifest.vad, manifest.para, manifest.lid).map { it.fileName to it.url } +
            manifest.packs.map { it.fileName to it.url }
        files.forEach { (name, url) -> assertEquals(release + name, url) }
    }
}
