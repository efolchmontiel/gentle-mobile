# The transcription tester shows its text and stops guessing

Objective: the Voz tester shows what was transcribed in a real text area, tests whichever engine is selected, and starts/stops from one icon button.
Branch: `issue-2-transcription-tester` — one reviewable pull request, `Refs #2` (item 4).
Test runner: `cd ui-android && ./gradlew :app:testDebugUnitTest`; UI states on the emulator suite.

## Specs

Quoted verbatim from issue #2, item 4.

- **S1** — "a text field (textarea) showing the transcription;"
- **S2** — "either engine can be tested: the phone keyboard or an installed model;"
- **S3** — "a play / stop **icon button**, instead of relying on the user guessing they have to dictate with the keyboard."

Context, verbatim: "**Today:** under **Test transcription**, with **Phone dictation** there is no field showing what was transcribed. It is also not obvious that you have to dictate with the keyboard for it to work. There is no start/stop control: only the text `Escuchando — toca para detener`."

Assumptions (ours, stated in the PR):

- **A1** — one tester, not two rows: the play/stop button tests the engine selected in the section above (phone keyboard → the phone's recognizer; Whisper → the installed active model). That is how "either engine can be tested" composes with one button, and it removes the guessing the issue complains about.
- **A2** — the play and stop vectors are authored here as minimal shapes; the maintainer can swap them for his own assets at will (same situation as #3.5's icons, flagged in the PR).
- **A3** — the phone engine's live partials stream into the text area; the local engine fills it on the final result (it transcribes after recording, so there is nothing to stream).

## Tasks

- **T1** (S2, S3) — pure tester rules (`VozTester`: which engine the button drives, enabled/disabled with no installed model, play vs stop per state) + unit tests. Route: inline. Status: **done** — commit `378f3ef`, RED observed, GREEN 6/6.
- **T2** (S1, S3) — `ic_play`/`ic_stop` drawables; new strings EN/ES for the tester sub-line and result meta. Route: inline. Status: **done** — commit `203b821` (with T3; one behaviour). Meta reuses the existing result strings; only four new strings.
- **T3** (S1, S2, S3) — VozScreen tester card rework: text area, the icon button, selected-engine routing, partials, errors and the no-model note preserved. Route: inline. Status: **done** — commit `203b821`; full unit suite + assembleDebug GREEN.
- **T4** — emulator verification of the UI states; pull request. Status: **verified on the emulator**: the card renders (text area with its hint, pink play icon, "Tests the engine selected above."); tapping play asks for the microphone, listening engages (status-bar mic dot), and the emulator recognizer's real failure lands as the engine's own error note with the button back on play. The disabled no-model state is pinned by the unit tests; the emulator run could not flip the engine selector by blind tap and the state needs no runtime proof beyond them.

Risk: none — one screen's section, no persisted data, no guards, no contracts others consume; the dictation engines are reused untouched.

## Log

- **L3** (2026-12-12) — Test-first: RED observed for the pure rules (unresolved references), GREEN 6/6, then the UI rework with the suite and `assembleDebug` green. The wiring itself has no unit harness (same exception as every Compose screen here); its states were exercised on the emulator instead, including the permission flow and the recognizer's error path. No design board renders the tester, so none changes.
- **L1** (2026-12-12) — User authorized the next development after the gate issue (#31); the specification source is issue #2 item 4, quoted verbatim above.
- **L2** (2026-12-12) — Map: the plumbing already exists in `VozScreen.kt:98-207` — `LocalWhisperDictation` + listener (final + elapsed), `AndroidDictationEngine` + listener (partial available at :144, unused today), mic-permission launcher with `VozTestPath`, availability reason for the recognizer. Today's UI is two `TestRow`s with text labels and `ResultLine`s (:287-342). No design board renders the tester (grep over `design/gentle-mobile/*.html`).
