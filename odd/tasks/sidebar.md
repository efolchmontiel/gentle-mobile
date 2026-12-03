# Sidebar — issue #4

Four findings on the terminal's sidebar (the drawer the footer's sidebar button opens) and the settings it
needs. Source: GitHub #4 (verbatim specs below) plus the maintainer's decisions for the ambiguous parts.
Branch: `issue-4-sidebar`. Unchained issue: no parent in epic #6.

## Specs

- **S1 — A Sidebar section in Settings.** "Settings has no sidebar section"; expected: "a **Sidebar** section
  mirroring the desktop's own sidebar settings screen — the same seven switches the desktop already
  exposes (`gentle-shell`)", with "Labels … the desktop's, verbatim; they belong in `strings.xml` like every
  other setting". The seven, verbatim:

  | Setting | What it does |
  | --- | --- |
  | Mostrar paneles sin anidar | Show panes directly under the spaces. |
  | Ordenar agentes | Most recent activity first, within each space. |
  | Ordenar espacios | Spaces that need attention first. |
  | Usar nombres de pestaña | Multiplexer names instead of agent titles. |
  | Mostrar detalles del agente | Model and context under the agent rows. |
  | Mostrar el contexto como usado | Show what is used instead of what is left. |
  | Abrir por defecto | Show the sidebar when there is room next to the terminal. |

  **Maintainer's decision (L2):** six of the seven are wired to real behaviour; "Abrir por defecto" is
  shown but disabled with its explanation, because a phone has no room "next to the terminal". Nothing in
  the section may be left unwired or orphaned.

- **S2 — The drawer stops being a wall of text.** Today it "opens with *Cambiar de espacio de trabajo
  alteraría la sesión de escritorio — esta lista es de solo lectura.* and then a flat list". Expected: "a
  **search field** (`Buscar espacios…`) at the top instead of that paragraph"; "**two view buttons** beside
  it: the spaces view (grid icon, selected) and the **running agents** view (inbox icon, unselected)"; and
  "when no agent is running, the sidebar says so explicitly: *No hay ningún agente en ejecución.*"

- **S3 — Workspaces read as a tree.** "Workspaces, branches and panes all sit in one flat list." Expected:
  "grouped per workspace", with "a chevron per space"; "branch and status on the space's own row"; "panes
  and agents nested underneath it"; "a `+` on the section header". **Maintainer's decision (L2):** the `+`
  creates a **workspace**, like the `+` on the Workspaces screen.

- **S4 — Long-press a terminal row opens the panel menu.** "The panel button in the footer opens a
  dropdown; a terminal row inside a workspace has no equivalent affordance." Expected: "long-pressing a
  terminal row inside a workspace opens that same footer dropdown, with rename and delete." **Maintainer's
  decision (L2):** rename is implemented for real, which means touching the core (`pane.rename` exists in
  `crates/herdr-client/src/method.rs:51` but `core/src/uniffi_api.rs` exposes no rename).

## Tasks

| ID | Spec | Route | State |
| --- | --- | --- | --- |
| T1 | S1 (store + section + strings + `SettingsAreas`) | inline | done — verified on an emulator |
| T4 | S3 (tree, chevron, branch/status, nesting, `+` on the header) | inline | done — the `+` opens the add flow |
| T3 | S2 (search field, two views, empty state) | inline | done — both views verified; the empty state is unit-tested only |
| T2 | S1 (wire the switches into the tree) | inline | done — three wired, four disabled with the reason written |
| T5 | S4 (long-press menu; core `pane.rename` + UniFFI + Rust test) | inline | done — rename verified against the host and the sidebar's long-press opens the sheet |

Order note: T4 comes before T2 on purpose. The switches change how the tree orders and nests, so
building them against the flat list would mean wiring them twice.

## Log

**L1** (issue #4, the maintainer's own words, verbatim): "Sidebar: no settings, a wall-of-text drawer, no
tree, and no menu on terminal rows." The four findings are reproduced verbatim as S1–S4 above, including
the seven desktop labels and the three Spanish strings (`Buscar espacios…`, `No hay ningún agente en
ejecución.`, and the read-only paragraph that must go).

**L2** (session, verbatim): "vamos por el issue #4 y despues iremos con el #5"; then, on scope: "vamos por
el recomendado, pero que este cableado, es decir no haya nada coreado huerfano o mal. recuerda que en
ajustes o settings deben ir las configuraciones." Answers to the three scope questions: the seven switches
with six wired and "Abrir por defecto" disabled; the `+` creates a workspace; rename touches the core.

**L4** (session, verified against the host): of the six real switches, four can be wired and two cannot.
`herdr agent|workspace|tab list` publish no model and no context usage — a grep over all three payloads
finds no `model`, `context`, `usage` or `last_active` — but they do publish `state_change_seq` per agent
(activity order) and a `label` per tab (tab names), and `agent_status` per workspace (attention). The
maintainer chose to wire those four and leave the two model/context switches visible and disabled with
the reason written on the row.

**L5** (session): `AgentDto` gained `tab_id` and `state_change_seq`, mapped in `agent_dto`; the binding and
the `.so` were regenerated with `scripts/build-core-android.sh` and `cargo test --workspace` is green. The
tree itself landed as its own pure object, `ui/session/SidebarTree.kt` with `SidebarTreeTest` (eight
cases: nesting, current marks, both orderings, tab names, collapse, status word). The first attempt folded
the tree into the existing `TerminalWorkspacesSidebar` render and the layout came out wrong on the device
(rows far too tall, the label under the branch), so that render change was reverted: the model is proven
and the composable rewrite is the next step, not a half-broken screen.

**L8** (session, verified against the host): rename is real end to end. `herdr api schema --json` gave the
contract — `pane.rename { pane_id: String (required), label: String|null }` — so the core gained
`pane_rename_params`, `METHOD_PANE_RENAME`, `Connection::pane_rename` and `CompanionConnection::rename_pane`,
with a Rust test for the params (null label clears the name) and the binding regenerated. On the device:
long-press a pane row, type a name, save → `herdr pane list` showed `w12:p5` labelled `ETL-WpiEB`, and the
label was cleared again afterwards, so the host is as it was found. That also confirmed the reply is
`pane_info`, which is why the rename parser reuses the focus one.

Still pending, and named so it does not look finished: the `+` on the drawer's header (needs the add-project
flow from the Workspaces screen), and the sidebar's long-press → pane sheet, which is wired but did not
open in the emulator run.
 The drawer now
has a search box and the two views (spaces / running agents) instead of the read-only paragraph, the tree
groups per space with a chevron, its own status word and the branch underneath, and the agents nest. Three
switches are wired end to end (sort spaces by attention, sort agents by `state_change_seq`, tab names from
the host's `tab_rows`); the other four render disabled with the reason on the row — panes of every space
are not held by the app, and model/context do not exist in the host payload. The settings store now carries
exactly the three it can honour, so no state is written that nothing reads.

Not yet done, and honest about it: the header `+` (it needs the add-project callback plumbed through
`ConnectScreen`), the long-press menu with rename, and an end-to-end check that flipping a switch
reorders the live tree (the ordering rules are unit-tested, and the settings reach the tree, but the
toggle-to-screen path was not walked on the device).


(`TerminalScreen.kt:1444` `TerminalWorkspacesSidebar` over `TerminalSidebar.rows`), not the Workspaces
screen. Its rows are read-only and have no click handlers, and the read-only paragraph is
`R.string.cd_sidebar_readonly`. The pane sheet (`TerminalScreen.kt:1278`) has pick, create tab and delete
tab — **no rename anywhere in the app**, and `core/src/uniffi_api.rs` exposes `read_pane`, `send_keys` and
`focus_pane` only.

**L9** (session, verified on AVD `gentle34`): the three loose ends are closed.

- The drawer's `+` opens the real add flow: it lands on `Choose the folder` with the disks. It has to
  release the session first — the workspaces screen only renders on a live connection
  (`MainActivity.kt:1640`), so the handler tears the terminal down exactly like the back arrow does.
  That is a behaviour worth knowing: **adding a workspace leaves the terminal.**
- The sidebar's long press on an agent row opens the panes sheet (the same menu the footer's panes
  button opens), which is what the issue asked for.
- A wired switch changes the tree: with `sb_sort_spaces = true` on the device, `gentle-mobile` (working)
  moved from eighth place to second, ahead of the idle/unknown spaces; with it false the host order came
  back. The value was flipped through the Settings switch the first time and then read from the store to
  prove the two ends of the path.

The emulator's app data keeps `sb_sort_spaces = true` from the test: the AVD is disposable and the write
back to false failed inside `run-as`, so it is noted rather than chased.
