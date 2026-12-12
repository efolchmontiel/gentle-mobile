package com.gentlemanprogramming.gentlemobile.ui.settings

import com.gentlemanprogramming.gentlemobile.dictation.DictationEngineChoice
import com.gentlemanprogramming.gentlemobile.dictation.LocalDictationState

/** Which engine the tester's one button drives, and whether it can run. */
sealed interface TestTarget {
    /** The phone's own recognizer — always available to try. */
    data object Phone : TestTarget

    /** The installed active model. */
    data object LocalModel : TestTarget

    /** Whisper is selected but no model is installed: the button is
     *  disabled and the existing note says why. */
    data object LocalMissingModel : TestTarget
}

/**
 * The transcription tester's decisions, pure so they are pinned by unit
 * tests: the one play/stop button tests whichever engine is selected
 * above it, which is what makes "either engine can be tested" need no
 * guessing about where to dictate.
 */
object VozTester {

    fun target(engine: DictationEngineChoice, modelInstalled: Boolean): TestTarget = when {
        engine == DictationEngineChoice.PHONE_KEYBOARD -> TestTarget.Phone
        modelInstalled -> TestTarget.LocalModel
        else -> TestTarget.LocalMissingModel
    }

    /** True while a run is in flight, so the button shows stop. */
    fun running(
        target: TestTarget,
        phoneListening: Boolean,
        localState: LocalDictationState,
    ): Boolean = when (target) {
        TestTarget.Phone -> phoneListening
        TestTarget.LocalModel ->
            localState is LocalDictationState.Listening || localState is LocalDictationState.Transcribing
        TestTarget.LocalMissingModel -> false
    }
}
