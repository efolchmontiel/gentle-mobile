package com.gentlemanprogramming.gentlemobile.ui.terminal

/**
 * The byte mapping for the real terminal's input (T46): Esc, Tab and the
 * arrows are VT escape sequences; Ctrl/Alt are sticky and modify the next
 * action — a key-row chip or a character typed on the phone's keyboard.
 */
object TerminalKeys {

    fun bytesFor(key: String, ctrl: Boolean, alt: Boolean): ByteArray = when (key) {
        "esc" -> byteArrayOf(0x1B)
        "tab" -> byteArrayOf(0x09)
        "enter" -> byteArrayOf(0x0D)
        "up" -> arrow('A', ctrl, alt)
        "down" -> arrow('B', ctrl, alt)
        "right" -> arrow('C', ctrl, alt)
        "left" -> arrow('D', ctrl, alt)
        else -> byteArrayOf()
    }

    private fun arrow(final: Char, ctrl: Boolean, alt: Boolean): ByteArray {
        val modifier = when {
            ctrl -> "1;5"
            alt -> "1;3"
            else -> ""
        }
        val seq = if (modifier.isEmpty()) {
            "\u001B[$final"
        } else {
            "\u001B[$modifier$final"
        }
        return seq.toByteArray(Charsets.UTF_8)
    }

    /** The control byte for a Ctrl-composed ASCII character, or null when
     *  the character has no Ctrl form (a digit, for example). */
    fun ctrlControlByte(cp: Int): Byte? = when (cp) {
        0x20 -> 0x00
        0x3F -> 0x7F
        in 0x40..0x5F -> (cp and 0x1F).toByte()
        in 0x61..0x7A -> (cp and 0x1F).toByte()
        else -> null
    }

    /** One typed character under the armed modifiers: Ctrl composes the
     *  control byte, Alt prefixes ESC, otherwise the character is verbatim. */
    fun typedCharBytes(cp: Int, ctrl: Boolean, alt: Boolean): ByteArray {
        val ch = String(Character.toChars(cp))
        return when {
            ctrl -> ctrlControlByte(cp)?.let { byteArrayOf(it) } ?: ch.toByteArray(Charsets.UTF_8)
            alt -> byteArrayOf(0x1B) + ch.toByteArray(Charsets.UTF_8)
            else -> ch.toByteArray(Charsets.UTF_8)
        }
    }

    /** The modifiers apply to the first character of appended text; the
     *  rest (a paste) travels verbatim. */
    fun typedWithModifiers(appended: String, ctrl: Boolean, alt: Boolean): ByteArray {
        if (appended.isEmpty()) return ByteArray(0)
        if (!ctrl && !alt) return appended.toByteArray(Charsets.UTF_8)
        val first = appended.codePointAt(0)
        val head = typedCharBytes(first, ctrl, alt)
        val tail = appended.substring(Character.charCount(first)).toByteArray(Charsets.UTF_8)
        return head + tail
    }

    /** Direct-mode keystrokes arrive as raw bytes from xterm, never through the
     *  field: the armed modifiers apply to the first character, and nothing
     *  changes when no modifier is armed. */
    fun directInput(bytes: ByteArray, ctrl: Boolean, alt: Boolean): ByteArray {
        if (bytes.isEmpty() || (!ctrl && !alt)) return bytes
        return typedWithModifiers(String(bytes, Charsets.UTF_8), ctrl, alt)
    }

    internal fun encode(text: String): ByteArray =
        text.replace("\n", "\r").toByteArray(Charsets.UTF_8)
}

/**
 * The composer owns the terminal's submission: the field is a draft that never
 * reaches the PTY while it changes, and only send writes it — the whole draft
 * plus one CR. The armed Ctrl/Alt modifiers keep their meaning: the next typed
 * character becomes a control action, sent on the spot, and a control character
 * is not text, so it never lands in the draft.
 */
class TerminalComposer {
    private var draft = ""

    var ctrlSticky = false
        private set
    var altSticky = false
        private set

    /** The text the field should display. A consumed Ctrl/Alt character is
     *  a control action, not text, so it never lands here. */
    val fieldText: String get() = draft

    /** Arming one modifier disarms the other. */
    fun toggleCtrl() {
        ctrlSticky = !ctrlSticky
        if (ctrlSticky) altSticky = false
    }

    fun toggleAlt() {
        altSticky = !altSticky
        if (altSticky) ctrlSticky = false
    }

    fun disarm() {
        ctrlSticky = false
        altSticky = false
    }

    /** One field-value change: the draft follows the field, and the only bytes
     *  it can emit are the control action of an armed modifier. */
    fun type(new: String): ByteArray {
        val armed = ctrlSticky || altSticky
        val appended = new.length > draft.length && new.startsWith(draft)
        if (!armed || !appended) {
            draft = new
            return ByteArray(0)
        }
        val bytes = TerminalKeys.typedWithModifiers(new.substring(draft.length), ctrlSticky, altSticky)
        disarm()
        return bytes
    }

    /** Send (the send button or the keyboard's send action): the whole draft
     *  followed by one CR, then the field is cleared. */
    fun submit(): ByteArray {
        disarm()
        val text = TerminalKeys.encode(draft)
        draft = ""
        return text + byteArrayOf(0x0D)
    }
}
