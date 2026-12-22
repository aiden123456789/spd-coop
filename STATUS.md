# Status

Where the project stands: **Phase 4 (first connection) is in progress.** The protocol, the wire
codec, the room runtime, the WebSocket transport, sessions and the lobby are built and tested;
what is left of the piece is the host loop that wires them together and the client side, until
two Windows players fight on one floor.

- Version 0.3.0. Releases so far: 1 (0.2.0, solo real time, Windows), 2 (0.3.0, controller).
- The plan lives in `docs/03-java-mod-plan.md` §8; the per-phase log of what was checked and
  what was learned is `docs/progress.md`. This file is the summary and the to-do list.
- Last updated 2026-12-21, after the commit "Phase 4 (part 3): WebSocket transport, sessions
  and lobby, delta payloads".

## Plan and status of each phase

| Phase | Part | What it is | Done when | Status |
|---|---|---|---|---|
| 0 | — | Foundation: loader, api, headless testkit, repo rules, balance.json | The Windows game starts through the loader and plays as normal | Done 2026-12-20 |
| 1 | 1 real-time | Real-time core: clock, walking, attack modes, enemy timings | Floors 1 to 5 play in Auto and Manual | Done 2026-12-20 |
| 2 | 1 real-time | Real-time complete: per-second enemy counters, bosses, item timing | Bots finish runs with every class | Done 2026-12-20 — **Release 1 (0.2.0)** |
| 3 | 2 controller | Pad-only menus and windows, stick click as the Auto/Manual switch, highlight nav | A full run needs no mouse in all three modes | Done — **Release 2 (0.3.0)** |
| 4 | 3 multiplayer | First connection: protocol, codec, transport, rooms, lobby, replica | **Two Windows players fight on one floor** | **In progress** — parts 1–3 built, host loop and client left (below) |
| 5 | 3 multiplayer | Full multiplayer: many floors, rejoin, saves, command checks, public dungeon, playable monsters, lobby/chat/party screens | Five players split up, drop, rejoin and finish | Not started — **Release 3** planned here (multiplayer + dedicated server, Windows) |
| 6 | — | macOS and Linux: launch and runtime differences, controller drivers, packaging | All three systems share a room | Not started (no Mac to test on) |
| 7 | 4 web | TeaVM build, browser graphics and sound, touch layout | A phone, a browser and a desktop finish a floor together | Not started — **Release 4** planned here |

## Phase 4, part by part

- **Part 1 — net module** (commit `89af31c`): protocol 1 per `docs/04-protocol.md`, 20 message
  records, and the strict wire codec (`Codec`). Done.
- **Part 2 — server module** (commit `03a9da2`): the room runtime per `docs/05-room-runtime.md` —
  `Server`, `Room`, `Globals` (swapping the game's statics), `Stands` (drawing stand-ins), plus
  the two-room headless check. Done.
- **Part 3 — players and transport** (commit `110ad43`, design in `docs/06-multiplayer.md`):
  - `net/WsFrame` — RFC 6455 framing, incremental parser, 14 tests.
  - `net/WsHandshake` — the HTTP upgrade, tested against the RFC's worked example, 14 tests.
  - `net/Deltas` — move/hp payload helpers reusing the codec's own varint writer, 8 tests.
  - `server/ws/WsConnection`, `server/ws/WsServer` — one socket and reader thread per player;
    accept and handshake, 27 tests.
  - `server/Session`, `server/Lobby` — one player's id/name/socket/inbox; join by name into a
    slot of at most 4, drop closes an empty floor, 7 tests.
  - **Not built yet:** everything that connects the pieces above into a session that plays.

### What still needs to be done in phase 4 (the done-when: two players on one floor)

1. **`GameServer` — the host loop.** One thread accepts and handshakes (`WsServer`); one reader
   thread per connection decodes and enqueues; the host thread drains the inboxes at the top of
   each beat, inside the same window where `Room.step` swaps the globals in. The session
   lifecycle from `docs/06-multiplayer.md`: `Hello` → `Welcome` (with the player's id and the
   hero's actor id) or `Refuse`, then one `Snapshot`, then deltas forever. This is also the
   in-game host entrypoint the server module was kept out of player installs for.
2. **State broadcast.** Snapshot: the game's own `Bundle` save of level and hero, gzipped into
   the `byte[]` fields the protocol reserves. Delta: poll each actor's `pos` and `hp` after the
   step and emit a `Change` per difference (`Deltas` gives the payloads; the polling and send
   path does not exist yet). Event: swings, hits, bolts, sounds, text — worth having for feel,
   not required by the done-when.
3. **Host join screen** — the window a second player joins through.
4. **The client side** — a joiner window with the rules off: load the snapshot into its own
   `Dungeon`, keep an actor-id → replica-actor map, apply deltas by moving and re-healthing
   replicas, and send input through `api/HeroControl` (the single funnel every input mod
   already calls). The client's own hero is not simulated locally; it moves on deltas. There is
   no `client` module yet.
5. **Verify in a real window**: two players, one floor, fighting. `./gradlew verify` must stay
   green (unit tests, headless gate, repo rules).

Out of scope for phase 4 by design: level edits (door opened, trap sprung, item dropped) — they
are phase 5 saves work.

### Open question carried into phase 5: the dedicated server

`HeadlessSprites` and `HeadlessPlugin` blank the window out and both are loader mixins, so a
loader-less dedicated server has neither. Options in the order `docs/06-multiplayer.md` says to
try them: run the same mixins with a stub loader; blank the drawing classes by reflection at
boot the way `Stands` replaces sprites; or find that the room runtime already never reaches
them, because a room has no `Game`. The third is cheap to check and may make the question
disappear.

## After phase 4

- **Phase 5** (Release 3): many floors, rejoin, saves, command checks, public dungeon,
  playable monsters; lobby, chat and party screens; server config and console; one co-op rule
  at a time. Taking a hero off a floor that still has players belongs here, with saves and
  rejoin.
- **Phase 6**: macOS and Linux launch and runtime differences, controller drivers, packaging
  scripts, Docker file, install guide.
- **Phase 7** (Release 4): TeaVM build, browser graphics and sound, speed; touch layout,
  loading page, browser test scripts. The browser-safe check on `api` and `net` (enforced by
  `RepoRules`) is what keeps the web client from forking the protocol.

## Modules

| Module | What is in it | State |
|---|---|---|
| `loader/` | Finds and checks the game, teaches Fabric Loader to start it | Done (phase 0) |
| `api/` | Interfaces shared by the mods, incl. `HeroControl`; browser-safe | Done; grows with parts 3–4 |
| `dropamount/` | Dropping a stack asks how many. `DropAmount.drop` needs no window, for the server to call. Checked headless in `DropCheck` | Rules done; the window has not been seen on screen, and the protocol has no drop message yet |
| `base/` | Keeps modded saves apart from the original's | Done (phase 0) |
| `realtime/` | The 40-steps-a-second clock, walking, attack modes | Done (phases 1–2) |
| `controller/` | Pad-only menus and windows, stick math, target cycling | Done (phase 3) |
| `shopkeeper/` | Shopkeepers throw monsters out of the shop, and can be fought: stats and spells drawn from the region's own creatures. Checked headless in `ShopkeeperCheck` | Rules done; the menu button, sprites and spell effects have not been watched in a window |
| `net/` | Protocol, message records, wire codec, WebSocket frame layer and handshake, delta payloads; browser-safe. 45 tests | Part 3 done; client reuse comes in part 4 of the plan |
| `server/` | Room runtime, WebSocket transport (`ws/`), `Session`, `Lobby`. 34 tests | Phase 4 in progress; `GameServer` and the host entrypoint missing |
| `testkit/` | Headless game with bots; not shipped | Done; two-room check added in part 2 |
| `tools/` | Repo rules checker, Windows launch test, local-model scripts and task specs | Ongoing |

## Carried-over unchecked items

From `docs/progress.md`, still open:

- A full run played by hand has never been watched; everything is covered headless or by
  scripted window runs. Live combat has not been watched in the window either.
- Bosses are checked for errors and stuck turns, not tuned or played by hand.
- Real-time difficulty (picked beside Start on the hero screen and kept with each saved game; also
  in Settings, Input tab): Normal, the default, has enemies attack one for one
  with the hero; Easy gives the hero three swings to each enemy attack, about the pace before
  this change. The button has not been seen in a window.
- Enemy item use: off by default per the plan, and not built. The original's enemies do not use
  items, so "off" is the current behaviour.
- Phase 3: the gamepad tab in Settings shows, but its rows were not exercised by hand; option
  sliders stay mouse-only, so the dead zone row needs a mouse or keyboard.
- macOS and Linux have never run (phase 6).

## Gates

| Command | What it checks |
|---|---|
| `./gradlew verify` | Unit tests of every module, the headless play gate, and the no-game-files repo rules |
| `./gradlew headlessCheck` | Bots play the real rules with no window (deeper soak: `-Pdeep=10`) |
| `./gradlew runGame` | Starts the game with the mods |
| `./gradlew distWindows` | Builds the player download in `dist/` |
| `tools/try-windows.ps1 -Game <folder>` | Starts that download and checks the window |

Current counts: net 45 tests, server 34 tests, headless 52/52 bot runs across all 26 floors,
repo rules comparing 16 jars against 5942 game files — all green as of this commit.