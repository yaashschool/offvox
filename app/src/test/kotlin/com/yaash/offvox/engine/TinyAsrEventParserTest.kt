package com.yaash.offvox.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TinyAsrEventParserTest {
    @Test
    fun parsesCommitPartialReplaceAndEou() {
        val json = """
            [
              {"type":"commit","words":[{"text":"Hello,","start":0.1,"end":0.4},{"text":"world.","start":0.5,"end":0.9}]},
              {"type":"partial","open":[{"text":"How"}],"tail":[{"text":"are"},{"text":"you"}]},
              {"type":"replace","words":[{"text":"Para","start":0.1,"end":0.3},{"text":"\n\n","start":0.3,"end":0.3,"join":true},{"text":"Next","start":0.4,"end":0.6}]},
              {"type":"eou","at":1.2,"p":0.95}
            ]
        """.trimIndent()

        val events = TinyAsrEventParser.parse(json)
        assertEquals(4, events.size)
        assertEquals("Hello, world.", (events[0] as SpeechEvent.Commit).text)
        assertEquals("How are you", (events[1] as SpeechEvent.Partial).text)
        assertEquals("Para\n\nNext", (events[2] as SpeechEvent.Replace).text)
        assertEquals(0.95, (events[3] as SpeechEvent.EndOfUtterance).probability, 0.001)
    }

    @Test
    fun handlesInvalidOrEmptyJsonGracefully() {
        assertTrue(TinyAsrEventParser.parse("").isEmpty())
        assertTrue(TinyAsrEventParser.parse("not-json").isEmpty())
    }
}
