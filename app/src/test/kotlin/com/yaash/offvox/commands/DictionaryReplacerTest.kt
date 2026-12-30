package com.yaash.offvox.commands

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class DictionaryReplacerTest {
    private fun loadDict(lang: String): String {
        val f = File("../config/dictionaries/$lang.json")
        return if (f.exists()) f.readText() else File("config/dictionaries/$lang.json").readText()
    }

    @Test
    fun appliesEnglishPresetAndCustomOverrides() {
        val replacer = DictionaryReplacer.fromJson(
            loadDict("en"),
            mapOf("open source" to "open-source")
        )
        val out = replacer.apply("I love off vox and tiny asr, it is open source!")
        assertEquals("I love OffVox and TinyASR, it is open-source!", out)
    }

    @Test
    fun appliesTamilAndHindiReplacements() {
        val hi = DictionaryReplacer.fromJson(loadDict("hi"))
        assertEquals("यह OffVox है।", hi.apply("यह ऑफ वॉक्स है पूर्ण विराम"))

        val ta = DictionaryReplacer.fromJson(loadDict("ta"))
        assertEquals("இது OffVox.", ta.apply("இது ஆஃப் வாக்ஸ் முற்றுப்புள்ளி"))
    }
}
