package com.gentlemanprogramming.gentlemobile.ui.settings

import com.gentlemanprogramming.gentlemobile.dictation.DictationEngineChoice
import com.gentlemanprogramming.gentlemobile.dictation.LocalDictationState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The tester's one button: which engine it drives, and when it shows stop. */
class VozTesterTest {

    // ---- which engine the button drives ----

    @Test
    fun the_phone_keyboard_engine_is_tested_with_the_phone_recognizer() {
        assertEquals(
            TestTarget.Phone,
            VozTester.target(DictationEngineChoice.PHONE_KEYBOARD, modelInstalled = true),
        )
        assertEquals(
            TestTarget.Phone,
            VozTester.target(DictationEngineChoice.PHONE_KEYBOARD, modelInstalled = false),
        )
    }

    @Test
    fun whisper_with_an_installed_model_is_tested_with_that_model() {
        assertEquals(
            TestTarget.LocalModel,
            VozTester.target(DictationEngineChoice.LOCAL_WHISPER, modelInstalled = true),
        )
    }

    @Test
    fun whisper_without_a_model_leaves_the_button_disabled() {
        assertEquals(
            TestTarget.LocalMissingModel,
            VozTester.target(DictationEngineChoice.LOCAL_WHISPER, modelInstalled = false),
        )
    }

    // ---- play or stop ----

    @Test
    fun the_phone_test_shows_stop_only_while_listening() {
        assertTrue(VozTester.running(TestTarget.Phone, phoneListening = true, localState = LocalDictationState.Idle))
        assertFalse(VozTester.running(TestTarget.Phone, phoneListening = false, localState = LocalDictationState.Idle))
    }

    @Test
    fun the_local_test_shows_stop_while_listening_and_while_transcribing() {
        assertTrue(
            VozTester.running(TestTarget.LocalModel, phoneListening = false, localState = LocalDictationState.Listening),
        )
        assertTrue(
            VozTester.running(TestTarget.LocalModel, phoneListening = false, localState = LocalDictationState.Transcribing),
        )
        assertFalse(
            VozTester.running(TestTarget.LocalModel, phoneListening = false, localState = LocalDictationState.Idle),
        )
        assertFalse(
            VozTester.running(
                TestTarget.LocalModel,
                phoneListening = false,
                localState = LocalDictationState.Error("boom"),
            ),
        )
    }

    @Test
    fun a_missing_model_never_runs() {
        assertFalse(
            VozTester.running(
                TestTarget.LocalMissingModel,
                phoneListening = true,
                localState = LocalDictationState.Listening,
            ),
        )
    }
}
