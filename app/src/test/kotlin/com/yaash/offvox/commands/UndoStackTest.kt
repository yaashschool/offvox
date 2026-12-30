package com.yaash.offvox.commands

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UndoStackTest {
    @Test
    fun popsInLifoOrderAndRespectsBound() {
        val stack = UndoStack(maxEntries = 2)
        stack.recordInsert("first ")
        stack.recordDelete("oops")
        stack.recordInsert("second")

        assertEquals(2, stack.size())
        assertEquals(UndoStack.Action.Inserted("second"), stack.pop())
        assertEquals(UndoStack.Action.Deleted("oops"), stack.pop())
        assertNull(stack.pop())
        assertTrue(stack.isEmpty())
    }
}
