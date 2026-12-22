# Progress

## Phase 0: foundation. Done 2026-12-20

- Loader: Fabric Loader 0.20.1 with our own game provider, instead of the custom ASM patcher first planned.
- Packaged Windows build starts the official Windows 4.0.4 download to its welcome screen, using
  only its bundled Java. Game files were unchanged and saves go to a separate folder.
- Headless check: 26/26 floors, 100/100 two-hero fights, 20/20 real-time rooms, 4 weapon speeds.
- `balance.json` holds step, attack and wind-up times. Attack speeds are read from the online
  version's classes by `tools/extract_attack_speed.py`.

Not checked: playing a full run by hand, macOS, Linux.

### Things learned

- Fabric does not expose the game jar's manifest, so the loader publishes it as system properties.
- The bundled Java needs all of `java.se`; Mixin uses modules a trimmed one leaves out.
- The local model returned nothing for Tengu's timings. Checks on its work must also look for
  **missing** answers. `data/reference/online-enemy-timings.json` is therefore only a starting point.

## Phase 1: real-time core. Done 2026-12-20

- New mod `realtime/`: a 40-steps-a-second clock replaces the turn loop on the render thread.
  The original actor thread is never started while real time is on.
- Each creature keeps the original's own turn time. A creature waiting on an animation is
  skipped until it reports back, and released after 3 s.
- Hero: walks 0.15 s a tile and can walk during the weapon cooldown. The weapon cooldown is the
  original swing delay. Auto, Manual and Off modes. Presses during the cooldown are remembered
  for 0.25 s. Hold the attack key or button to keep swinging in Manual. Fork rest healing:
  1 HP per 3 s after standing still 2 s with no enemy within 5 tiles.
- Enemies: 1 s wind-up on contact, then the online version's per-class cooldown. They walk
  0.3 s a tile, and the hit lands at the start of the swing.
- Screen: an attack-mode button with a cooldown bar under the top-right menu. F6 cycles the mode.
  The clock pauses while a window is open (setting, on by default).
- Headless check, now through the real engine:
  - weapon speeds in Auto;
  - a rat bites 10 times in 30 s;
  - Manual is silent until pressed and keeps swinging while held;
  - Off never swings;
  - the hero walks 0.142 s a tile and a rat 0.3 s a tile;
  - bots on floors 1 to 4, 40/40 runs, no creature stuck.
- Real window, driven by `tools/drive-windows.ps1`: new game, the floor loads in real time,
  arrow keys walk, F6 switches Auto to Manual.

Who wrote what: the local model was blocked by its low-memory guard (2 GB free against a 6 GB
limit) for the four small logic classes, so the lead wrote them. Once memory was free, the local
model reviewed all Phase 1 code in 32 s. 3 of its 11 findings were real and are fixed:
- slowed enemies waited too long;
- back-dated rest healing after a floor change;
- a missing null check.
The other 8 were checked against the original and rejected.

Not checked yet:
- live combat watched in the window (covered headless only);
- floor 5: Goo's code casts to its own sprite class, which the test kit's stand-in cannot be,
  so boss floors need sprite stand-ins (Phase 2).

### Things learned

- The original only forwards keys bound to an action, so new keys need `KeyBindings.isKeyBound`.
- Clock steps add rounding error; the attack gate allows 0.0001 s so 0.5 s weapons do not drift
  a step per swing.
- PowerShell must be DPI-aware to capture and click the game window at its real size.

## Phase 2: real time complete. Release 1 (0.2.0, Windows). Done 2026-12-20

- Enemy ability counters that count turns follow seconds instead. The 17 fields are listed in
  `balance.json` (`enemy.turnCounters`): DM-200 vents, Golem teleports, Evil Eye beam, Succubus
  blink, Spinner webs, Elemental, Geomancer, Tengu, DM-300, Dwarf King, Yog and its fists,
  Crystal Spire, Demon Spawner, and Investigating's give-up count. Code: `TurnCounters` and
  `TurnScale`; the local model drafted `TurnScale`.
- Per-turn random rolls keep their rate per second: the chance a wandering enemy notices you,
  and a fleeing enemy escaping. The local model's audit of `Mob.java` found these.
- Goo and the Rotting Fist heal in water per second, not per turn (`enemy.turnHeals`).
- Using an item keeps the hero busy for its original turn cost in seconds, the same rule the
  online version uses. Checked with a potion: 1.02 s.
- Automatic swings count as a hero action for buffs that wait for one, such as Endure's release.
- Boss floors run: the headless loader patch stubs every creature sprite class, so boss code that
  casts to its own sprite works in tests. Players never get this patch.
- Checks:
  - bots of all six classes on all 26 floors, 312/312 over 12 seeds, no stuck creature;
  - the real window: new game, walking, F6.

Not done or not checked:
- Enemy item use: off by default per the plan, and not built. The original's enemies do not use
  items, so "off" is the current behaviour.
- Bosses are checked for errors and stuck turns, not yet tuned or played by hand.
- Live combat has not been watched in the window; it is covered by the headless checks.

## Phase 3: controller (Release 2)

Done when a full run needs no mouse in all three modes. Checked in the window: a
turn-based pad-only run from title to combat, real time with the stick click
switching Auto and Manual, and every menu and window navigated by pad.

- `MenuNav` frames the buttons of Title, HeroSelect and Start; `WindowNav` frames the
  buttons inside an open window and takes input first while one is open, because the
  original's key signal dispatches the most recently added listener first.
  `HighlightNav` steps the frame, wraps at the edges, and breaks ties by order.
- `NavFrame` draws the highlight as four colour blocks in one child group added once, so
  windows opened later draw over it. It hides while a window is open and comes back on
  the next directional press, so nothing peeks over an open window.
- Pad layout per the plan: left stick walks in every mode; D-pad for ability, loot,
  resume and cycle; bumpers jump between enemies while aiming and cycle targets in real
  time; left bumper held plus A/B/X/Y uses hotbar slots 1 to 4.
- Right stick click switches Auto and Manual in real time; turn-based keeps the
  original's click at the cursor. The original turns stick click into a tap at the
  controller pointer and hides the key event, so `KeyEventMixin` takes it out of the
  queue in real time; with real time off nothing changes.
- The mode badge (`AttackModeButton`) follows the setting from every change path:
  click, F6 and the pad.
- Settings rows for stick dead zone and vibration. The dead zone is an option slider,
  which is not a button, so it stays mouse-only; a documented limitation.
- Dev key mapping behind `SPDCOOP_KEYS_AS_PAD=1`: I/J/K/L d-pad, U A, O B, 7/8/9/0
  X/Y/L1/R1, P right stick click, W/A/S/D left stick.
- Checks: headless gate and repo rules; window runs of turn-based title-to-combat,
  real time entry, the stick click both ways with no stray click, and menus and
  windows framed and clean.

Not done or not checked:
- The gamepad tab in Settings shows, but its rows were not exercised by hand.
- Option sliders stay mouse-only, so the dead zone row needs a mouse or a keyboard.

## Quality of life, from play testing

- Every hero is unlocked, and there is no tutorial mode: the first doors of floors 1 and 2 are never
  hidden and the guidebook is optional. The arrow on the hero screen goes back, like Esc. (`base/`)
- Walking over items picks them up, and picking up takes no time. A search no longer holds the hero up.
- Auto only keeps hitting the enemy the player struck first. Moving away ends the fight.
- A sneak attack stays possible until the hero or the enemy moves, or the hero strikes (`Ambush`).
- Hunger counts the turns the hero's actions would take, not seconds. Standing still is free, so
  healing by waiting is free too.
- In a fight a step takes as long as an attack, for the hero and everything they see or are chased by, and waits for the
  last swing. A turn then lasts 0.75 s (`hero.combatTurn`), effects included. A fight means that an enemy
  is in the hero's line of sight, asleep or not, or after them from anywhere (`Pace`, `PaceCheck`). A red border blinks twice as it begins (`CombatBorder`); in a network game the
  host tells each window through the status byte. The border has not been seen in a window.
- Time holds while the hero's own shot is in the air, so an enemy that takes a step cannot make it miss,
  and a click on the cell an enemy just left means the enemy (`Shots`, `ShotCheck`).
- In a fight a white circle over the hero's head shows the beat (`TurnCircle`), theirs and the enemies'
  alike, and goes on while they stand still. In a network game the host tells each window when an enemy's turn
  begins. The counter and spinner in the corner are hidden in real time. The walking animation ends
  with the step, not the turn.
- In a fight everyone on a floor shares one beat (`Beat`, `Beats`): turns begin and end together, and a
  click between two beats waits for the next, at most 0.75 s. Up to a quarter of a turn late still counts
  as on the beat. Quick creatures act on halves of it, and odd speeds,
  such as a weapon that is too heavy, skip a beat now and then to keep their average. Items work at once, and their turn ends on a beat.
- Easy has no combat pace: it is quick all the time, and the hero outruns enemies. Normal always has it.
- Stepping on the stairs down takes the hero down, also with enemies in sight (`Stairs`, `QolCheck`). The original wants a
  second click then. The stairs up still do.
- Each quickslot shows its key in the lower left corner. Not seen in a window yet.
- Quickslot keys pressed while the hero is busy are used as soon as the hero is free (`QuickKeys`).
  The original ignores them. None of these four has been seen in a window. Rules: `TurnCheck`.
- Checks: `QolCheck`. The hero screen's arrow and the first-run menus are not covered headless.

## Controllers through SDL 3

- `SdlPads` reads every controller with SDL 3 (`Sdl3`, through JNA) each frame. Known gamepads report by the
  place of a button, any other joystick by number. The one used last counts. The build takes SDL from
  LWJGL's published packages and puts it in the controller mod; nothing of it is in the repo. Where SDL
  cannot start (macOS for now) the game's own library feeds the same button map.
- `PadMap` holds up to two inputs for each `PadAction`. The player changes it in Settings, Input,
  "Controller buttons" (`WndPadButtons`). Taking a button that is in use trades places. It is saved with
  the game's settings at once, one map for gamepads and one for each other model.
- `PadDriver` decides what an action does: the quickslot buttons put the cursor on a slot, Select uses it, and
  a second Select fires at the picked, last or nearest enemy. The triggers change bags, and go from enemy
  to enemy in the dungeon. In menus and windows moving goes from button to button.
- Button pictures (`GlyphArt`) are drawn from the kind of controller, which `PadNames.detect` takes from SDL's type,
  the maker and the name. A pretend Xbox controller that repeats a real one gives way to it. The player can
  choose another look. The inventory button shows its own (`PadHints`), and tooltips name the player's own buttons.
- This replaces the fixed layout of phase 3, with its hotbar chord on the left bumper.
- Dev keys changed: see `PadKeysMixin`.
- Checked without a window: the SDL layer against a stand-in library with four devices, and the driver on
  the game's own quickslots, bag, inventory and windows. Not checked: a real controller, real SDL.

## Phase 4: first connection. Done 2026-12-22

- One player hosts from the title screen's Multiplayer button, another joins by address, and both
  fight on one floor. The design is in `06-multiplayer.md`; what is missing is in `STATUS.md`.
- Checks:
  - two socket clients against a real server: refused, join, walk, nonsense, fight in different
    modes, death, leaving, silence. Each client's picture must equal the server's floor;
  - two real windows, by `tools/two-windows.ps1`: host, join, walk, fight, different attack modes,
    resize, leave by the menu, the host closing, no host at the address;
  - save files, journal and badges compared before and after: unchanged;
  - the packaged download starts, and its own Java runs the server;
  - the Multiplayer button and window by pad input; typing text still needs a keyboard;
  - one hero dying in a real window while the floor runs on.

Not checked: two computers, the firewall prompt.

### Things learned

- The real windows found four bugs the headless checks had passed: clashing creature ids, two
  heroes on one cell, another player's items in the quickslots, and the journal overwritten.
  The first three now have a headless check that fails on the old code.
- A floor has one array for what "the hero" sees, and every hero adopts it on their turn. A room now
  swaps in each hero's own (`ownEyes` check); before, whoever looked last decided what all could see.
- Comparing a client with the server straight after a beat is a race on a busy computer. The check
  reads on for up to a second without stepping the server, so a lost change still fails it.

## Next: Phase 5, full multiplayer
