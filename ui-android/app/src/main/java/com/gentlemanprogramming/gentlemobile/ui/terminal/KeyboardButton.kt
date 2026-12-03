package com.gentlemanprogramming.gentlemobile.ui.terminal

/** What the footer's keyboard button asks the IME to do. */
enum class KeyboardAction { SHOW, HIDE }

/** The button is a toggle on what the screen shows, never on what the app thinks
 *  it asked for: with the keyboard down it raises it, with the keyboard up it
 *  closes it. */
object KeyboardButton {
    fun action(imeVisible: Boolean): KeyboardAction =
        if (imeVisible) KeyboardAction.HIDE else KeyboardAction.SHOW
}
