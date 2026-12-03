package com.gentlemanprogramming.gentlemobile.ui.terminal

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TerminalKeysTest {

    @Test
    fun esc_and_tab_are_the_control_bytes() {
        assertArrayEquals(byteArrayOf(0x1B), TerminalKeys.bytesFor("esc", false, false))
        assertArrayEquals(byteArrayOf(0x09), TerminalKeys.bytesFor("tab", false, false))
    }

    @Test
    fun arrows_are_vt_sequences() {
        assertArrayEquals("\u001B[A".toByteArray(), TerminalKeys.bytesFor("up", false, false))
        assertArrayEquals("\u001B[B".toByteArray(), TerminalKeys.bytesFor("down", false, false))
    }

    @Test
    fun ctrl_and_alt_add_the_modifier() {
        assertArrayEquals("\u001B[1;5A".toByteArray(), TerminalKeys.bytesFor("up", true, false))
        assertArrayEquals("\u001B[1;3B".toByteArray(), TerminalKeys.bytesFor("down", false, true))
    }

    @Test
    fun an_unknown_key_sends_nothing() {
        assertTrue(TerminalKeys.bytesFor("nope", false, false).isEmpty())
    }

    @Test
    fun the_draft_never_reaches_the_terminal_while_typing() {
        val composer = TerminalComposer()
        assertArrayEquals(ByteArray(0), composer.type("e"))
        assertArrayEquals(ByteArray(0), composer.type("ec"))
        assertArrayEquals(ByteArray(0), composer.type("ech"))
        assertEquals("ech", composer.fieldText)
    }

    @Test
    fun send_writes_the_whole_draft_and_one_cr() {
        val composer = TerminalComposer()
        composer.type("echo")
        assertArrayEquals("echo".toByteArray() + byteArrayOf(0x0D), composer.submit())
        assertTrue(composer.fieldText.isEmpty())
    }

    @Test
    fun a_draft_is_never_sent_twice() {
        val composer = TerminalComposer()
        composer.type("ls")
        composer.submit()
        assertArrayEquals(byteArrayOf(0x0D), composer.submit())
    }

    @Test
    fun typing_ls_then_enter_sends_exactly_one_command() {
        val composer = TerminalComposer()
        assertArrayEquals(ByteArray(0), composer.type("l"))
        assertArrayEquals(ByteArray(0), composer.type("ls"))
        assertArrayEquals("ls".toByteArray() + byteArrayOf(0x0D), composer.submit())
        assertTrue(composer.fieldText.isEmpty())
    }

    @Test
    fun a_deletion_with_a_modifier_armed_stays_a_draft_change() {
        val composer = TerminalComposer()
        composer.type("echo")
        composer.toggleCtrl()
        assertArrayEquals(ByteArray(0), composer.type("ech"))
        assertEquals("ech", composer.fieldText)
    }

    @Test
    fun sticky_ctrl_sends_the_control_byte_and_keeps_it_out_of_the_draft() {
        val composer = TerminalComposer()
        composer.toggleCtrl()
        assertTrue(composer.ctrlSticky)
        assertArrayEquals(byteArrayOf(0x03), composer.type("c"))
        assertFalse(composer.ctrlSticky)
        // A control character is not text: it never lands in the draft.
        assertTrue(composer.fieldText.isEmpty())
        assertArrayEquals(ByteArray(0), composer.type("d"))
        assertEquals("d", composer.fieldText)
    }

    @Test
    fun sticky_alt_prefixes_esc_and_disarms() {
        val composer = TerminalComposer()
        composer.toggleAlt()
        assertTrue(composer.altSticky)
        assertArrayEquals(byteArrayOf(0x1B) + "x".toByteArray(), composer.type("x"))
        assertFalse(composer.altSticky)
        assertTrue(composer.fieldText.isEmpty())
    }

    @Test
    fun ctrl_on_an_unmapped_character_sends_it_unchanged() {
        val composer = TerminalComposer()
        composer.toggleCtrl()
        assertArrayEquals("1".toByteArray(), composer.type("1"))
        assertFalse(composer.ctrlSticky)
        assertTrue(composer.fieldText.isEmpty())
    }

    @Test
    fun arming_one_modifier_disarms_the_other() {
        val composer = TerminalComposer()
        composer.toggleCtrl()
        composer.toggleAlt()
        assertTrue(composer.altSticky)
        assertFalse(composer.ctrlSticky)
        composer.toggleCtrl()
        assertTrue(composer.ctrlSticky)
        assertFalse(composer.altSticky)
    }

    @Test
    fun typed_control_letters_map_to_their_control_byte() {
        assertArrayEquals(byteArrayOf(0x01), TerminalKeys.typedCharBytes('a'.code, true, false))
        assertArrayEquals(byteArrayOf(0x1A), TerminalKeys.typedCharBytes('z'.code, true, false))
        assertArrayEquals(byteArrayOf(0x01), TerminalKeys.typedCharBytes('A'.code, true, false))
        assertArrayEquals(byteArrayOf(0x1B), TerminalKeys.typedCharBytes('['.code, true, false))
        assertArrayEquals(byteArrayOf(0x00), TerminalKeys.typedCharBytes(' '.code, true, false))
        assertArrayEquals(byteArrayOf(0x7F), TerminalKeys.typedCharBytes('?'.code, true, false))
    }

    @Test
    fun typed_alt_prefixes_esc() {
        assertArrayEquals(byteArrayOf(0x1B) + "c".toByteArray(), TerminalKeys.typedCharBytes('c'.code, false, true))
    }
}
