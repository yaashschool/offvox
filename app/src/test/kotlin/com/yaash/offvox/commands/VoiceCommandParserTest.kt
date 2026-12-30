package com.yaash.offvox.commands

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File

class VoiceCommandParserTest {
    private fun loadConfig(lang: String): String {
        val f = File("../config/voice_commands/$lang.json")
        return if (f.exists()) f.readText() else File("config/voice_commands/$lang.json").readText()
    }

    @Test
    fun parsesEnglishCommandsWithPunctuationAndCase() {
        val parser = VoiceCommandParser.fromJson(loadConfig("en"))
        assertEquals(VoiceCommand.UNDO, parser.parse("Undo."))
        assertEquals(VoiceCommand.UNDO, parser.parse("  scratch that! "))
        assertEquals(VoiceCommand.DELETE, parser.parse("Delete word?"))
        assertEquals(VoiceCommand.NEWLINE, parser.parse("New line."))
        assertEquals(VoiceCommand.SEND, parser.parse("Send message!"))
        assertEquals(VoiceCommand.CLEAR_ALL, parser.parse("clear all"))
        assertNull(parser.parse("hello world"))
    }

    @Test
    fun parsesHindiCommands() {
        val parser = VoiceCommandParser.fromJson(loadConfig("hi"))
        assertEquals(VoiceCommand.UNDO, parser.parse("अंडू।"))
        assertEquals(VoiceCommand.DELETE, parser.parse("हटाओ"))
        assertEquals(VoiceCommand.NEWLINE, parser.parse("नई लाइन"))
        assertEquals(VoiceCommand.SEND, parser.parse("भेजो!"))
        assertNull(parser.parse("नमस्ते दोस्त"))
    }

    @Test
    fun parsesTamilCommands() {
        val parser = VoiceCommandParser.fromJson(loadConfig("ta"))
        assertEquals(VoiceCommand.UNDO, parser.parse("மீளமை."))
        assertEquals(VoiceCommand.DELETE, parser.parse("நீக்கு"))
        assertEquals(VoiceCommand.NEWLINE, parser.parse("புதிய வரி"))
        assertEquals(VoiceCommand.SEND, parser.parse("அனுப்பு!"))
        assertNull(parser.parse("வணக்கம் நண்பா"))
    }
}
