# Session restore after a process kill

Objective: reopening the app after Android killed the process returns to the open terminal, never to a session the user deliberately closed.
Branch: `issue-27-session-restore` — one reviewable pull request, `Closes #27`.
Test runner: `cd ui-android && ./gradlew :app:testDebugUnitTest`; end-to-end per the issue's reproduction (force-stop, relaunch).

## Specs

Quoted verbatim from issue #27 (scope and acceptance).

- **S1** — "Persist, when a session opens, a 'last session' record: the saved-host identity plus what is open (`pane_id`, `workspace_id`, `cwd`, agent name). It belongs beside `saved_hosts_v1` in the same `SharedPreferences` file (`ui/theme/ThemeStore.kt:42-53` is the existing adapter)."
- **S2** — "On a cold start, if the record exists: connect to that host and reopen the session, instead of landing on the hosts list."
- **S3** — "Clear the record on every deliberate exit (back to the hosts list, disconnect, revoking the host, deleting it) so it never resurrects something the user closed."
- **S4** — "Fail closed, always: unreachable host, changed host key, refused biometric gate, agent gone from the snapshot — clear the record and land on the hosts list with the existing error strings, never a reconnect loop."
- **S5** — "A pure rule for the startup decision (`SessionRestore.decide(...)` style, like `TerminalOverlay.decide` / `XtermResize.decide`), unit-tested, so the branch is not buried in the 4,898-line `MainActivity`."

Acceptance, verbatim:

- "Open a session, kill the process, reopen the app: the terminal comes back for the same agent, with a fresh shell in the same `cwd` (the old PTY is gone with the process — the connection is an SSH exec channel, `core/src/pty.rs:169`, not a detached session)."
- "The same works after the app has been backgrounded long enough for Android to reclaim it."
- "Killing the app after going back to the hosts list does **not** reopen anything."
- "A host that no longer resolves, a changed host key, or a rejected biometric gate ends on the hosts list with a message, and the stale record is gone."
- "The startup decision is covered by a unit test; the end-to-end path is covered by the emulator procedure above."

Assumptions (ours, pending the maintainer's word in the PR):

- **A1** — the restore connect goes through the existing biometric gate (`gated {}`), so restore waits for user presence instead of firing unguarded (the issue's first open question, conservative reading).
- **A2** — the restore is silent beyond the normal connecting states; whether to announce the fresh shell is the maintainer's call (second open question), so no new strings until asked.
- **A3** — the reopened agent is matched by exact `pane_id` in the fresh snapshot; anything else is "agent gone" and fails closed.

## Tasks

- **T1** (S1, S5) — `LastSessionStore` (record beside `saved_hosts_v1`, tab-separated like `HostsStore`) + `SessionRestore` pure decision rules + unit tests. Route: inline. Status: **done** — commit `9621d0f`, RED observed (unresolved references), GREEN 10/10 `SessionRestoreTest`.
- **T2** (S1, S3) — write the record when a session opens (`openAgentSession`); clear it on disconnect, leaving to the hosts list, and host delete/revoke. Route: inline. Status: **done** — commit `c309e70` (with T3; one behaviour, one commit).
- **T3** (S2, S4) — cold start: decide from the record and saved hosts → guarded connect → match the agent in the snapshot → reopen; every failure clears the record and lands on the hosts list. Route: inline. Status: **done** — commit `c309e70`; full unit suite BUILD SUCCESSFUL.
- **T4** — device verification per the issue's reproduction; pull request. Status: pending.

Risk: T3 names high-risk item 2 — the new startup path must pass through the biometric gate; a mistake would bypass a guard. One independent verification at feature end.

## Log

- **L1** (2026-12-11) — Taking the issue was agreed with the user; the specification source is the issue body, quoted verbatim above. Claim comment posted on the issue.
- **L3** (2026-12-11) — Test-first exception for the wiring: the repository has no instrumented/UI test harness, so T2/T3's MainActivity wiring has no runnable RED; the decision logic and the record store carry the unit tests (S5), and the end-to-end path is T4's device procedure, as the issue's own acceptance states. Design note: the restore rides `connectTo(entry, restore)` — `disconnectLive()` at its head clears the record and any stale `pendingRestore`, which is what makes every failure path (refused gate included, which simply never runs the action) fail closed with no change to `BiometricGate`. The agent-gone case follows S4 literally (disconnect back to the hosts list); whether to instead stay on the connected host's screen is raised in the PR.
- **L5** (2026-12-11) — Recheck limited to the three blockers: all three FIXED (gate capability asked before the automatic connect; the chevron drops the attempt; both failure paths land a restore on the hosts list with the attempt consumed, and the pair-verdict block is confirmed unreachable from a restore). Direct regression acknowledged and deliberately kept pending the maintainer: a failed restore lands silently — the acceptance bullet asks for a message, the issue's own open question says no new strings; the false code comment claiming the machine's refusal shows on the list was removed. Low-rated residual noted, no correction (new finding): the no-key-file path lands on Failed with the pending attempt set — it needs the device key file gone while a record exists. Advisory: a failed-closed Challenge leaves the supervision machine in Connecting; verified no loop (`Supervision.kt:159-174`).
- **L4** (2026-12-11) — Independent verification found 3 blockers; one correction batch fixed all of them. B1: on a cold start the gate's capability was still unknown (`biometricDecision` null, only Settings computed it), so the automatic restore would run ungated — the restore effect now asks the device first. B2: the back chevron during a restore cleared the record but not the pending attempt, so the finished connect reopened and re-saved what the user backed out of — the chevron now drops both. B3: a failed restore landed on the Failed form (and a changed host key offered its Accept to a half-awake user, with the pending attempt leaking into later manual connects) — a restore attempt now fails closed to the hosts list on both paths, record already cleared, while manual attempts keep their Failed/Challenge screens. Also normalized the decide() match (the form saves untrimmed fields; the record is trimmed) with its RED→GREEN test, and adopted the verifier's regression probes (15/15). Remaining acceptance gap, deliberately left to the maintainer: a refused gate and a vanished agent land on the hosts list without a message (A2 said no new strings; the acceptance bullet asks for one) — raised in the PR. Advisories noted, not acted on: double prompt on restore (connect + reopen), restore also firing on Activity recreation (rotation), notification-tap race.
- **L2** (2026-12-11) — Architecture map (read-only): `UiState` at `MainActivity.kt:539-552`, screen state `:556`, `route` composable-local `:821` (neither persisted); `openAgentSession` `:1089` keys the live pane by `AgentDto.paneId/workspaceId/cwd`; `connect()` `:1926` → `UiState.Connected` `:2119`; the gate wraps connects via `gated {}` `:984`; deliberate exit `disconnectLive()` `:1345`; saved hosts persist tab-separated under `saved_hosts_v1` (`pair/HostsStore.kt:20-38`) over `SharedPreferencesStore` ("gentle-mobile", `ThemeStore.kt:42-55`); no JSON helpers exist in ui-android, so the record reuses the tab-separated style; `SessionsCache` is memory-only; `ConnectionService` holds no state and nothing restarts it.
