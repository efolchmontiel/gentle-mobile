package com.gentlemanprogramming.gentlemobile.ui.terminal

import org.junit.Assert.assertArrayEquals
import org.junit.Test

/** Direct-mode keystrokes arrive from xterm as bytes, not through the composer
 *  field, so the sticky modifiers have to be applied to that stream as well:
 *  a `c` under an armed Ctrl is 0x03, never a literal `c`. */
class DirectInputTest {

    @Test
    fun without_modifiers_the_bytes_travel_verbatim() {
        val bytes = "c".toByteArray(Charsets.UTF_8)
        assertArrayEquals(bytes, TerminalKeys.directInput(bytes, ctrl = false, alt = false))
    }

    @Test
    fun ctrl_turns_the_character_into_its_control_byte() {
        assertArrayEquals(
            byteArrayOf(0x03),
            TerminalKeys.directInput("c".toByteArray(Charsets.UTF_8), ctrl = true, alt = false),
        )
    }

    @Test
    fun ctrl_only_touches_the_first_character_of_a_paste() {
        assertArrayEquals(
            byteArrayOf(0x01) + "bc".toByteArray(Charsets.UTF_8),
            TerminalKeys.directInput("abc".toByteArray(Charsets.UTF_8), ctrl = true, alt = false),
        )
    }

    @Test
    fun alt_prefixes_one_escape() {
        assertArrayEquals(
            byteArrayOf(0x1B) + "x".toByteArray(Charsets.UTF_8),
            TerminalKeys.directInput("x".toByteArray(Charsets.UTF_8), ctrl = false, alt = true),
        )
    }

    @Test
    fun an_empty_keystroke_stays_empty() {
        assertArrayEquals(
            ByteArray(0),
            TerminalKeys.directInput(ByteArray(0), ctrl = true, alt = false),
        )
    }
}
