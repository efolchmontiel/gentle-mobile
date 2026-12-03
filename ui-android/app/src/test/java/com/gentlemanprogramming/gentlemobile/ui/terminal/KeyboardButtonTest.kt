package com.gentlemanprogramming.gentlemobile.ui.terminal

import org.junit.Assert.assertEquals
import org.junit.Test

/** The footer's keyboard button asks the IME for the opposite of what is on screen:
 *  with the keyboard down it raises it, with the keyboard up it closes it. */
class KeyboardButtonTest {

    @Test
    fun with_the_keyboard_down_the_button_raises_it() {
        assertEquals(KeyboardAction.SHOW, KeyboardButton.action(imeVisible = false))
    }

    @Test
    fun with_the_keyboard_up_the_button_closes_it() {
        assertEquals(KeyboardAction.HIDE, KeyboardButton.action(imeVisible = true))
    }
}
