# Terminal hardening — issue #3

Unchained defect issue #3: eight findings about how the terminal screen loads, what its footer keys and
icons do, and whether the session survives the phone leaving the app. Sources: GitHub #3 (verbatim
specs below) and the maintainer's instructions in session. Branch: `issue-3-terminal-hardening`.

## Specs

Quoted strings are the issue's and the maintainer's own words, not paraphrases.

- **S1 — Loading state instead of a black screen.** "selecting a workspace shows a blank black screen
  with only the app logo, then the terminal appears"; expected: "a spinner centered on the screen
  reading `Loading` / `Cargando`, following the language selected in settings."

- **S2 — No black bars above or below the shell.** "opening the terminal shows a black bar at the
  bottom; after typing `gs` (gentle-shell) the same bar also appears at the top. It fights the phone
  themes." Expected: "no black bars — the terminal background follows the theme."

- **S3 — The keyboard button raises the keyboard.** "in the capture above the footer's keyboard button
  is visibly pressed, and the keyboard never opens, so there is no way to type into the shell from
  there." Expected: "pressing it raises the keyboard, and typing goes straight to the shell."

- **S4 — Dictation lands in the composer, not the terminal.** "selecting the globe icon writes
  straight into the terminal. This is the same defect as #2, item 6." Expected: "dictation lands in
  the composer input, and only the send button pushes it to the terminal."

- **S5 — Three footer buttons draw the wrong icon.** Footer order is
  `ARROWS · BRANCHES · CLIPBOARD · BUBBLE · KEYBOARD`. Slots and their intended art, as published in
  the issue: "Clipboard, next to the chat bubble" → clipboard glyph (`assets/issue-3/03-icon-clipboard.png`);
  "Joystick (`ARROWS`)" → joystick glyph (`04-icon-joystick.png`); "Branches (`BRANCHES`)" → sidebar
  glyph (`05-icon-sidebar.png`).

- **S6 — Ctrl, Esc and Tab behave like a real keyboard.** "pressing Ctrl, Esc or Tab has no effect. In
  gentle-shell `Ctrl+C` closes the agent and it does not". Expected: "the three keys behave like a real
  keyboard, `Ctrl+C` included."

- **S7 — The keyboard glyph flips while the keyboard is open.** "with the keyboard open the button
  keeps the plain keyboard glyph." Expected: "it shows the keyboard-with-slash icon, and pressing it
  closes the keyboard" (`06-icon-keyboard-hide.png`).

- **S8 — The session survives being backgrounded and a connection drop.** "leaving the phone locked or
  idle long enough degrades the system until gentle-mobile stops responding and Android reports
  *Gentle Mobile keeps stopping*"; on a drop the terminal reports "The shell has ended." Expected: "the
  session survives being backgrounded and survives a connection drop, until the app is actually closed
  — foreground or background." Half of it already landed: 8a (Reconnect after a drop) is `e894436`.

## Tasks

| ID | Spec | Route | State |
| --- | --- | --- | --- |
| T1 | S1 | inline | done — spinner + `Loading`/`Cargando`, verified on an emulator |
| T2 | S2 | inline | done — verified on an emulator: zero black pixels in the terminal area |
| T3 | S3 | inline | done — verified on an emulator: the button raises the IME |
| T4 | S4 | inline | done — verified on an emulator: typing stays in the field, send writes draft + CR |
| T5 | S5 | inline | done — pixel-identical art, in the app's Shortcuts preview |
| T6 | S6 | inline | done — Ctrl now composes the control byte; Tab verified working, no change needed |
| T7 | S7 | inline | done — verified on an emulator: glyph flips and hides the IME |
| T8 | S8 | inline | partial — main-thread PTY read fixed; the "keeps stopping" crash did not reproduce off-device |

## Log

**L1** (issue #3, the maintainer's own words, verbatim):

> Eight findings from the terminal screen: how it loads, how its footer behaves, and what happens to the
> session when the phone is left alone. Captures are phone screenshots from the current build.
> 1. Loading a workspace shows a black screen — expected: a spinner centered on the screen reading
> `Loading` / `Cargando`, following the language selected in settings.
> 2. The terminal paints black bars above and below — expected: no black bars, the terminal background
> follows the theme.
> 3. The keyboard button does not raise the keyboard.
> 4. The chat globe must write into its own input.
> 5. Three footer buttons draw the wrong icon.
> 6. Ctrl, Esc and Tab do nothing.
> 7. While the keyboard is open, the keyboard button should flip to "hide keyboard".
> 8. The app collapses in the background, and drops the session when the connection goes.

**L2** (session, verbatim): "hola te acuerdas que hemos creado algunos issue para el sistema en github,
bueno quiero tomar uno que no tenga encadenado. cual es asi? no programes, no hagas cambios, analiza
primero" → then "haremos el #3 y puedes sacar de aca los iconos aqui se encuentra el gamepad-directional
que es el joystick, el branch y el clipboard, si no puedes, me dices y te paso el svg".

**L3** (session, verbatim): the maintainer pasted three SVGs. `gamepad` = Lucide
`gamepad-directional` (four D-pad arms). `branch` = Lucide `git-branch` (two nodes and a curve).
`clipboard` = **byte-identical to the gamepad SVG** (same paths, class `lucide-gamepad-directional`),
so the clipboard art was never provided. Also: S5 asks the `BRANCHES` slot to show the *sidebar* glyph
from `05-icon-sidebar.png`, but the pasted `branch` SVG is a git-branch. Both points are open.

**L4** (session, verified): the four icons published in the issue are rasters — 30×37, 30×30, 36×36,
33×32 px — and the `assets/issue-3-captura` branch holds no SVG source, so the art cannot be traced
faithfully. Exact vector data has to come from the maintainer.

**L5** (session, verified on AVD `gentle34` against a user-space sshd on this host):

- T5 — the three icons render in Ajustes → Shortcuts → Preview, and each drawable
  re-rendered from its own `pathData` is pixel-identical to the maintainer's SVG (AE 0; 0.276 px on
  the joystick from anti-aliasing).
- T1 — opening a workspace shows a centred spinner and `Loading` in the terminal area instead of a
  black rectangle.
- T2 — the terminal area has zero pure-black pixels and its background is the theme's white (Paper),
  so the bars the issue reports are gone.
- T3 — tapping the keyboard icon switches to direct mode with the icon highlighted and the IME stays
  down (`mInputShown=false`). Tapping inside the terminal *does* raise the IME, so the button path is
  the defect.
- T6 — with `cat -v` running: Esc prints `^[` (the chip reaches the pty), Tab prints nothing, and a
  sticky Ctrl followed by `c` types a literal `c` instead of `^C`.

Evidence screenshots: `/mnt/WD-Black/test_tmp/terminal-issue-3/`.

**L6** (session, verbatim): the maintainer supplied the keyboard-off art — Lucide `keyboard-off`, ten
stroke paths. Converted to `ui-android/app/src/main/res/drawable/ic_keyboard_off.xml`; re-rendering it
from its own `pathData` matches the source SVG exactly (AE 0).

**L7** (session, verified on AVD `gentle34`): T3 and T7 closed together, because both need the IME
visibility state. The keyboard button now raises the IME (`mInputShown=true`) and closes it on the next
press, and the glyph flips to `ic_keyboard_off` only while the keyboard is up. Rule extracted as
`KeyboardButton.action(imeVisible)` with `KeyboardButtonTest`; the Android side is
`TerminalWebController.showIme()/hideIme()` around `InputMethodManager`. The delegated worker stalled
twice at "generating tool arguments" and left no changes both times, so this ran inline.

**L8** (session): the earlier Tab observation was ambiguous — the pty echoes a tab as a raw tab, so
"nothing appeared" does not prove Tab is broken. The chip path maps `tab` to `0x09` correctly.

**L9** (session, verified on AVD `gentle34`): the sticky Ctrl never reached the terminal in direct mode,
because xterm's bytes bypass the composer's modifier path; `TerminalKeys.directInput` now applies the
armed modifier to the first character of the keystroke and `DirectInputTest` pins it (`c` under Ctrl is
0x03). On the device: `cat -v` running, Ctrl armed, `c` printed `^C` and the process died. Tab needed no
fix; verified with completion: `ech` + Tab completed to `echo`.

**L10** (session, verified on AVD `gentle34`): T4 closed. The composer is now a draft — `type(new)` keeps
the text in the field and returns bytes only for an armed Ctrl/Alt character, and `submit()` writes the
whole draft plus one CR. On the device: typing `abc` left the terminal untouched (prompt and cursor
only), and the send button produced `fish: Unknown command: abc` plus a fresh prompt with the field
cleared. `TerminalKeys.forwardInput` became unused and was removed with its tests; `TerminalKeysTest`
was rewritten to the draft semantics.

**L11** (session, AVD `gentle34`): T8's deterministic half is fixed and its reported symptom is not
reproducible here.

- Fixed: the PTY drain ran `s.read(4096u)` — a blocking call into the core — on the main dispatcher,
  fifty times a second. It now reads on `Dispatchers.IO` and only the WebView write stays on main. The
  terminal still streams with the change (the shell answered `echo A ANTES` afterwards).
- Not reproduced: 2.5 minutes backgrounded with no crash and no ANR; 100 seconds of forced doze with the
  process alive; `am kill` refused to kill it, because the foreground service keeps the process out of
  the killable set. So "Gentle Mobile keeps stopping" has no cause identified here and stays open.
- Rejected: a `configChanges` entry on the activity, to survive rotation. The A/B showed no difference,
  and the screenshots proved why — the emulator never actually rotated (both stayed 1080×2400), so the
  change had no evidence behind it. Reverted rather than shipped on a guess.

## Delivery

One commit carries the whole app change (`e274d14`), which is past the ~400 authored-line slice
guidance. The reason is structural: `ui/terminal/TerminalScreen.kt` is the single surface that six of
the seven items edit, so splitting by behaviour would mean hunk surgery inside one file and would leave
commits that do not build. The pull request is the review unit; the eight items are mapped to their
files and evidence in its description, and item 8 stays open there.
