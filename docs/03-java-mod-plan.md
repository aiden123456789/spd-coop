# Plan: real-time, controller, multiplayer, web

Date: 2026-12-20. Current plan; replaces all earlier versions of this file. Co-op rules are
in `01-gameplay.md`. `02-technical-plan.md` (Rust client) is unused.

Words used throughout:

- **Original**: Shattered Pixel Dungeon v4.0.4, from its GitHub release.
- **Online version**: `pixel_dungeon_online`.
- **Tested**: run against the original's jar with the code in `probe/`.
- **Lead**: the cloud model running this session. **Local**: Qwen4 35B on this PC.

## 1. Decisions

| Topic | Decision |
|---|---|
| Parts, in order | 1 real time, 2 controller, 3 multiplayer with dedicated server, 4 web |
| First platform | GitHub Windows build. Then macOS and Linux. Web last |
| Phones and tablets | Through the web version. No native Android or iOS app |
| Balance | The online version's numbers, unchanged |
| Attack modes | **Auto** (default), **Manual** (click, tap or button, with cooldown), and Off |
| Turn-based co-op | Not now. A later version will be our own design |
| Original turn-based solo | Untouched, and the controller mod supports it |
| Repo contents | Our code only. No original code, art, sound, patched classes or web builds |

## 2. Foundation shared by all four parts

### 2.1 Layout

```
spd-coop/
  loader/      finds and checks the jar, starts the game through Fabric Loader
  base/        separate save folder
  api/         small interfaces shared by the mods
  realtime/    part 1
  controller/  part 2
  net/         messages, shared by client and server      part 3
  server/      dedicated server and in-game host          part 3
  client/      multiplayer screens and replica            part 3
  web/         browser build scripts and browser code     part 4
  testkit/     headless game, bots, graders
  data/        balance.json and audit results
  tools/       local-model bridge, task files
```

Gradle builds it, with code compiled for Java 17. `realtime` and `controller` must each
work alone. `net`, `client` and `realtime` avoid threads, raw sockets and reflection,
because a browser cannot run them. A build check enforces this from the first phase, which
is what keeps the web part possible at the end.

### 2.2 Loader

Facts checked in the official Windows zip:

- Its main jar is byte-for-byte the standalone GitHub jar.
- It bundles Java 17 as libraries only. There is **no `java.exe`**.

So the mod ships **its own small Java runtime**. The dedicated server needs one anyway.

**Patching uses Mixin through Fabric Loader**, the same approach as Minecraft Fabric mods.
Built in Phase 0.

1. The player unzips our mod and picks the game folder or jar once.
2. Our loader compares the jar's SHA-256 with a list of supported versions.
3. Our small "game provider" tells Fabric Loader how to start this game.
4. Fabric loads every mod jar in `mods/` and applies its mixins as classes load.
5. The original's own main class starts.

Nothing in the game folder changes, and no game class is copied into the repo. If a mixin
does not match, the game stops and names it.

| Mixin tool | Example |
|---|---|
| `@Inject` | Refresh a cooldown ring after equipping |
| `@Redirect`, `@WrapOperation` | A walking cost goes to our walking clock |
| `@Accessor`, `@Invoker` | Read a creature's private `time` |
| `@Overwrite` | Last resort, such as `Actor.process` |

Each part ships as its own mod jar, so players can add or remove parts.

**Saves.** Modded runs use their own save folder, so an official save can never be damaged.

### 2.3 Mod API

| Interface | Purpose |
|---|---|
| `Clock` | Current time, and "run this after N seconds" |
| `HeroControl` | Move, attack, set target, use item. The **only** way input reaches the rules |
| `Balance` | Reads `balance.json` |
| `Presentation` | "Show this swing, bolt or sound". Never decides a rule |

`HeroControl` is what makes the parts fit together. Mouse, touch and controller all call it.
In solo it acts directly; in multiplayer the same call becomes a message.

## 3. Part 1: real-time combat

### 3.1 The clock

**Original.** Creatures wait in a queue with a `time` value. `Actor.process()` runs on its
own thread and sleeps while an animation plays.

**Ours.** `Actor.process()` is replaced by a step function, called 40 times a second:

```
step():
  clock += 1/40
  while an actor has time <= clock:
      run the earliest one
      if it ran more than 200 times this step: log it, delay it 1 s
  run due timers (bolts landing, warnings, wind-ups)
```

It runs on the game's main thread. That removes the thread hand-offs, and the server and
browser can use the same code. If a frame is late, at most five steps are caught up at once.

One turn equals one second, so hunger, poison, gases and buffs carry over. Tested: 40 of 40
rooms ran 60 simulated seconds with idle heroes, at about 0.004 ms per step.

### 3.2 Three timers

| Timer | Set by | Blocks |
|---|---|---|
| **Weapon** | Melee and ranged attacks | The next attack. You can still walk |
| **Body** | Items, equipping, unlocking, searching | Everything |
| **Step** | Walking | The next step, 0.15 s at normal speed |

Enemies have the same three, with a 0.30 s step.

Main places to patch:

| Where | Change |
|---|---|
| `Actor.process` | The step function above |
| `Hero` walking cost (one place) | Step timer |
| `Mob` walking cost (three places) | Step timer |
| `Char` place swap (one place) | Step timer |
| `Hero.onAttackComplete` | Weapon timer instead of body timer |
| `Mob.doAttack`, `onAttackComplete` | Hit at once, set weapon timer, play the animation separately |
| Places where spells and thrown items wait for their animation | Land after a fixed flight time from the clock |
| About eight files using `hero.cooldown()` | Fixed one-second step |

The last one is a bug found by testing: a sentry next to an idle hero loops forever.

### 3.3 Attack modes

| | Auto (default) | Manual | Off |
|---|---|---|---|
| Stand next to an enemy | Keeps swinging | Nothing | Nothing |
| Click, tap or press attack | Sets the target and strikes when ready | One swing when ready | Nothing |
| Hold click or button | Same as auto | Keeps swinging | Nothing |
| Press during cooldown | Remembered | Remembered if within the last 0.25 s | Nothing |
| Weapon speed | Same | Same | None |

Manual has the same damage and speed as auto, so neither is stronger on paper. Manual
gives control over timing, for sneak attacks and hit-and-run.

**Target order:** the tapped enemy, then the current one, then the nearest, then the lowest
health.

**Auto never picks:** allies, neutral characters, sleeping or unaware enemies, hidden
mimics, invulnerable enemies, or a short list that punish being hit. Tapping overrides this
for anything that can be attacked. An invisible hero does not start attacking without a tap.

Clicking an enemy out of reach walks toward it. In manual mode that gives one swing on
arrival.

### 3.4 Balance

All numbers are read from `data/balance.json`, extracted from the online version. Confirmed
so far:

| Value | Online version |
|---|---|
| Hero swing | 1.0 s × weapon speed × 1.2 per missing strength point |
| Enemy attack | 3.0 s unless listed. **Not used:** ours is the original's attack delay × 1 s on Normal, the same rule as the hero, and × 3 s on Easy |
| Enemy wind-up on first contact | 1.0 s |
| Hero and enemy step | 0.15 s and 0.30 s at normal speed |
| Most item uses | 1.0 s body lock |
| Unlocking | 0.5 s |
| Sneak-attack window after an enemy loses sight | 2.0 s |
| Resting begins | After 2 s still |

Weapon speeds come from the original. Tested with auto-attack on five weapons, from 0.5 to
1.5 s per swing: all matched.

### 3.5 Enemies

- **Base attack** on the weapon timer.
- **Abilities** keep the original's logic on their own timers. The online version is the
  reference where it already did this.
- **Item use** is new content, done last and off by default. `balance.json` can give an enemy
  one item, a condition for using it, and drops it if killed first.
- **Warnings** that gave the player one turn to move last 1.0 s unless the online version
  says otherwise.

### 3.6 Screen changes

Cooldown ring on the attack button, a target marker, an attack-mode switch in the
toolbar and settings, and swings scaled to the weapon's speed. In solo, optionally pause
while the bag is open or while aiming.

## 4. Part 2: controller

### 4.1 What the original already has

It has real controller support, so this part **extends** it:

| Already there | Missing |
|---|---|
| Left stick walks in 8 directions | Switching between enemies without the cursor |
| Right stick moves a virtual cursor | Moving through menus by highlight, not cursor |
| Wheel menus for hotbar and bag | One-press hotbar use |
| Attack, loot, examine and wait buttons | Button pictures for each controller type |
| Rebinding and cursor speed | Adjustable dead zones |
| Xbox, PlayStation, Nintendo detection | Combat vibration |

I found no highlight-based menu movement in its interface code, and vibration is used only
for long presses and a settings test.

### 4.2 Default layout

Replaced since. The layout now, on an Xbox controller, all of it changeable in the settings: left stick or
D-pad walks, right stick moves the cursor, A selects, B goes back, X attacks, Y opens the inventory, LB and RB
go through the quickslots, search, wait and inventory, LT and RT through bags or enemies, Menu pauses, and a click
of the right stick switches Auto and Manual. View (or L5) opens the hero and their talents, a click of the left
stick (or R4) searches, and holding Y (or L4) opens the wheel of quick items, where X puts another item in a
slot. On a keyboard T opens that wheel and G the one for bags. What follows is the first plan.

Based on the original's, changed where real time needs speed. Everything can be rebound.

| Button | Turn-based original | Real-time auto | Real-time manual |
|---|---|---|---|
| Left stick | Walk | Walk | Walk |
| Right stick | Cursor | Cursor. Flick: next target | Same |
| A / Cross | Attack | Target and strike | Swing. Hold to repeat |
| B / Circle | Examine, or back in menus | Same | Same |
| X / Square | Hotbar wheel | Same | Same |
| Y / Triangle | Bag wheel | Same | Same |
| Right trigger | Click at cursor | Same | Same |
| Left trigger | Right-click | Hold: stop attacking | Hold: stay on target |
| Bumpers | Zoom | Previous / next target | Same |
| Left bumper held + face button | Hotbar slots 1 to 4 | Same | Same |
| D-pad | Ability, loot, resume, cycle | Same | Same |
| Left stick click | Wait or pick up | Same | Same |
| Right stick click | Click at cursor | Switch auto / manual | Same |
| Start / Select | Menu / journal | Same | Same |

In real time, zoom moves to holding Select with the bumpers.

### 4.3 How it works

- **Input.** The original turns buttons into key events and game actions. New actions are
  added to that list, so the rebinding screen shows them.
- **Walking.** The stick angle snaps to 8 directions, with a small overlap so it does not
  flicker between two.
- **Highlight menus.** On opening a window, collect its visible buttons and slots. The D-pad
  moves to the nearest one in that direction, and A presses it. The cursor still works, so a
  window that behaves badly is never unusable.
- **Aiming.** With an item that needs a target, the highlight jumps between valid enemies.
  Moving the right stick frees the cursor.
- **Wheels** do not pause multiplayer. In solo they can slow or pause the game.
- **Vibration.** Short for hits taken, longer for low health. Can be switched off.

**Standalone rule:** with real time not installed, this mod must not change turn-based
rules or timing. All combat input goes through `HeroControl`.

## 5. Part 3: multiplayer

### 5.1 Ways to play

| Mode | How |
|---|---|
| Dedicated server | `server.jar` with a config file and text console. No window |
| Host in game | The client starts the same server as a second, windowless process and joins it like anyone else |
| Join | Address, or a list of games on the local network |

Tested: four copies of the game ran at once in one program when each had its own class
loader and save folder. Each room gets one.

### 5.2 Server internals

```
per room, 40 times a second:
  read messages            -> HeroControl
  for each floor with players:
      load that floor into the original's globals
      step()               (the same function as Part 1)
      store the globals back
  for each player:
      send what changed and is visible to them
```

| Problem | Solution |
|---|---|
| The original assumes one hero, in about 1,460 places | Set "the hero" to whoever the running code concerns: the acting hero, the enemy's target, or the item's owner |
| Places that mean "every hero" | Individual patches, found by an audit |
| One current floor | Swap globals per floor. Tested with five floors: 0.117 ms per room step. 16 of 40 runs crashed, all from gaps in the test code |
| About 2,800 drawing and sound lines in the rules | Stand-in classes that record events |
| About 170 "pick a target or item" windows | A question sent to that player, with a timeout |

### 5.3 Messages

WebSocket from the start, since browsers can use it later. Compact binary, not JSON.

| From client | From server |
|---|---|
| Hello: versions, name, room password | Welcome, or a clear refusal |
| Move: direction and number | Floor snapshot, then changes only |
| Attack mode, target, press | Events: swing, hit, bolt, sound, text |
| Use item, choose answer | Question, result |
| Chat, ping | Party status, respawn timer |

- Snapshots use the original's save format: about 2.6 KB per floor, 0.7 KB per hero,
  compressed. Tested: 120 of 120 floors reloaded with the same map and counts.
- The server decides everything. The client predicts only its own walking.
- Auto-attack runs on the server, so lag never costs a swing. Manual presses start the
  swing on screen at once, and damage appears when confirmed.
- The server checks each command for range, cooldown, ownership and rate.

### 5.4 Client

The original's screens stay. Incoming data fills the game's own objects, the rules are
off, and about 18 direct calls from screens to rules become messages. New screens: join,
host, lobby, party bars, chat, respawn and spectate. Both earlier mods work unchanged.
All of these exist since 2026-12-22.

### 5.5 Co-op rules

Section 1 of `01-gameplay.md`, except turn-based rooms: private rooms of five, a public
dungeon, party loot, shared XP, respawns, playable monsters and AFK ghosts. Teammate revive
and the Easy-mode gear drop are fixed. Other oddities become server settings.

### 5.6 Dedicated server

Config for port, rooms, password, difficulty and limits. Console commands for list, kick,
ban, save and stop. Saves every minute and on shutdown. The operator supplies the game jar.
Packaged as a Windows zip first, then Linux and Docker.

Built for Windows on 2026-12-22: `server.txt`, one process for each game, `gradlew distWindowsServer`.

## 6. Part 4: web on all devices

Starts only when Parts 1 to 3 and the dedicated server are done.

- **Build.** TeaVM turns the patched jar plus the mods into browser code. The server builds
  it once from the operator's jar and serves it on the game's port.
- **Drawing.** WebGL, the closest match to the original's OpenGL.
- **Play.** Browsers join servers. Solo is a private room. They cannot host.

| Device | Controls |
|---|---|
| Computer | Mouse and keyboard, or controller |
| Phone and tablet | Touch, the online version's D-pad, an attack button and hotbar near the thumbs |
| iPhone | Same. Adding it to the Home Screen gives full screen |

**Untested, in order of risk:** building from the release jar; speed on phones; browser
controller support, which may need an `https://` address; the connection surviving an app
switch. If the jar build fails, the fallback is building from a source checkout on the
operator's machine.

## 7. Lead and local models working together

### 7.1 What the local model can do

Your server runs `qwen4-35b-a3b` at `127.0.0.1:3647`: one request at a time, 131,072 tokens
of context. This session can call it directly, so nothing needs switching. Both trial tasks
were graded by a program:

| Trial | Result | Time |
|---|---|---|
| Write the Part 1 target picker from written rules | 0 wrong in 200,000 random cases | 7 s |
| Read 12 enemy files and report 4 facts each | 48 of 48 correct | 18 s |

That is two small, clearly specified tasks. It shows the approach works, not that the model
can design systems or handle large changes.

### 7.2 Who does what

| Local | Lead |
|---|---|
| One class from a full specification | Interfaces, patches and anything shared |
| Auditing files in batches against fixed questions | Deciding what the answers mean |
| Extracting numbers into `balance.json` | Spot-checking against the online version |
| Test cases, config, text and simple screens | Writing the graders |
| First draft of one enemy's ability patch | Bosses, talents, timing and threading bugs |
| Describing screenshots | Judging feel, security, protocol |

Local works well here because reading hundreds of files costs no cloud usage.

### 7.3 The loop

1. Lead writes a task file: goal, exact inputs, output format, and **an automatic check**.
2. `tools/ask.py` sends it to the local model. One at a time.
3. The check runs: compile, tests, or comparison.
4. On failure, the error goes back to the local model **once**.
5. A second failure moves the task to the lead. No third try.
6. Lead reviews the code and adds it to the repo. Local never edits the repo or uses git.

Limits: up to about 20,000 tokens of input per task, the size tested. Split anything larger.
Audit answers are spot-checked at 10%, and a batch with an error is redone.

**Practical notes.** The local server must be running, and it uses most of the 16 GB of
graphics memory. Close it before playing heavy games. Cloud helper agents are used only if
you ask for them. Progress goes in `docs/progress.md`, so a new session can continue.

## 8. Phases

Each phase ends with something to run. **L** = local, **C** = lead.

### Phase 0: foundation
- C: Gradle project, loader, patch engine, `api`, repo rules check
- C: move the probe into `testkit` as a headless game with bots
- L: version list reader, config reader, loader error texts, unit tests
- L: extract `balance.json` from the online version. C checks it
- **Done when:** the Windows game starts through the loader and plays as normal

### Phase 1: real-time core (Part 1)
- C: step function, three timers, walking and attack patches, loop guard
- L: target picker (trial version passes), attack-mode state machine, cooldown ring
- L: audit all 71 enemy files plus items and buffs for turn assumptions
- **Done when:** floors 1 to 5 play in Auto and Manual. **You try it here**

### Phase 2: real-time complete (Part 1)
- L: draft enemy abilities in batches by region, each with a test
- C: bosses, talents, class and armor abilities, fixes from bot runs
- L: item timing table and tests
- C: enemy item use, off by default
- **Done when:** bots finish runs with every class. **Release 1: solo real time, Windows**

### Phase 3: controller (Part 2)
- C: highlight movement, aiming, `HeroControl` wiring
- L: layout tables, button-name mapping, dead-zone and 8-direction maths, settings screen
- **Done when:** a full run needs no mouse in all three modes. **Release 2: controller**

### Phase 4: first connection (Part 3)
- C: class-loader rooms, "the hero" switching, drawing stand-ins, protocol, replica
- L: message encoders with round-trip tests, stand-in classes, audit of `Dungeon.hero` uses
- **Done when:** two Windows players fight on one floor

### Phase 5: full multiplayer (Part 3)
- C: many floors, rejoin, saves, command checks, public dungeon, playable monsters
- L: lobby, chat and party screens, server config and console, one co-op rule at a time
- **Done when:** five players split up, drop, rejoin and finish. **Release 3: multiplayer and
  dedicated server, Windows**
- As of 2026-12-22 all of it is built but playable monsters, which are a batch of their own. Nobody has played
  the done-when yet

### Phase 6: macOS and Linux
- C: launch and runtime differences, controller drivers
- L: packaging scripts, Docker file, install guide
- **Done when:** all three systems share a room. I cannot test macOS here; that needs a Mac

### Phase 7: web (Part 4)
- C: TeaVM build, browser graphics and sound, speed
- L: touch layout, loading page, browser test scripts
- **Done when:** a phone, a browser and a desktop finish a floor together. **Release 4: web**

## 9. Risks

| Risk | Response |
|---|---|
| Timing bugs across hundreds of items and enemies | File audits, bots, a test each, the loop guard |
| Real time works but is not fun | You play it at the end of Phase 1, before more is built |
| **Web is last, and its build is untested** | The browser-safe code check from Phase 0, and the source-build fallback |
| Local output is wrong but looks right | Nothing is accepted without an automatic check |
| A game update breaks patches | Named versions only, with a clear message |

## 10. Licence

The original is GPLv3. Treat the mod as GPLv3: anyone you give it to can ask for the source.
Use your own name and icon, without "Pixel Dungeon" in the name. The original's author does
not want contact from projects that use generative AI, so do not ask for support there.
