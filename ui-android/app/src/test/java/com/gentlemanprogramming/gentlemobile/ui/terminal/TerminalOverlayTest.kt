package com.gentlemanprogramming.gentlemobile.ui.terminal

import org.junit.Assert.assertEquals
import org.junit.Test

/** What the terminal covers its grid with, as a pure rule: a start error is never
 *  masked, and a workspace that has no session yet is loading, not a black rectangle. */
class TerminalOverlayTest {

    @Test
    fun a_start_error_wins_over_loading_and_closed() {
        assertEquals(
            TerminalSurface.ERROR,
            TerminalOverlay.decide(error = "boom", hasSession = false, closed = false),
        )
        assertEquals(
            TerminalSurface.ERROR,
            TerminalOverlay.decide(error = "boom", hasSession = true, closed = true),
        )
    }

    @Test
    fun a_workspace_without_a_session_is_loading() {
        assertEquals(
            TerminalSurface.LOADING,
            TerminalOverlay.decide(error = null, hasSession = false, closed = false),
        )
    }

    @Test
    fun an_ended_shell_is_closed_rather_than_loading() {
        assertEquals(
            TerminalSurface.CLOSED,
            TerminalOverlay.decide(error = null, hasSession = true, closed = true),
        )
    }

    @Test
    fun a_live_session_shows_no_overlay() {
        assertEquals(
            TerminalSurface.NONE,
            TerminalOverlay.decide(error = null, hasSession = true, closed = false),
        )
    }
}
