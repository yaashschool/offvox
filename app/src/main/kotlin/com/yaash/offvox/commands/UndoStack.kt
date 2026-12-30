package com.yaash.offvox.commands

/**
 * Bounded stack tracking recent dictated inserts and deletions so the Undo
 * button and "undo" voice command reliably revert the last action.
 */
class UndoStack(private val maxEntries: Int = 50) {
    sealed interface Action {
        data class Inserted(val text: String) : Action
        data class Deleted(val text: String) : Action
    }

    private val stack = ArrayDeque<Action>()

    fun recordInsert(text: String) {
        if (text.isEmpty()) return
        push(Action.Inserted(text))
    }

    fun recordDelete(text: String) {
        if (text.isEmpty()) return
        push(Action.Deleted(text))
    }

    fun pop(): Action? = stack.removeLastOrNull()

    fun isEmpty(): Boolean = stack.isEmpty()

    fun size(): Int = stack.size

    fun clear() = stack.clear()

    private fun push(action: Action) {
        if (stack.size >= maxEntries) {
            stack.removeFirst()
        }
        stack.addLast(action)
    }
}
