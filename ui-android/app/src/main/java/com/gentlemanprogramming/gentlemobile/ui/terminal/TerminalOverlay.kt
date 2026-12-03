package com.gentlemanprogramming.gentlemobile.ui.terminal

/** What the terminal covers its grid with while there is no live output. */
enum class TerminalSurface { ERROR, LOADING, CLOSED, NONE }

/** A workspace that is opening has no session yet: that window is loading, not a
 *  black rectangle. A start error outranks everything; an ended shell is closed. */
object TerminalOverlay {
    fun decide(error: String?, hasSession: Boolean, closed: Boolean): TerminalSurface = when {
        error != null -> TerminalSurface.ERROR
        !hasSession -> TerminalSurface.LOADING
        closed -> TerminalSurface.CLOSED
        else -> TerminalSurface.NONE
    }
}
