# 5. Room runtime: several live floors in one JVM

Phase 4. A *room* is one run of the real game rules on one floor, stepped on its own clock.
The server holds several rooms and steps them in turn. This note records the design and the
audit of the game's global state that the design depends on.

## Why swapping rather than isolating

Two ways were probed to keep rooms apart.

`probe/Isolate.java` loads N complete copies of the game through N `URLClassLoader`s, each
owning the `com.shatteredpixel.` and `com.watabou.` packages, with libGDX natives shared.
It works — the copies get distinct `Class` objects, so their statics are separate by
construction. The cost is that every game class is loaded once per room, and every room
carries its own copy of every class.

`probe/Floors.java` instead keeps one copy of the game and swaps the mutable globals in and
out around each room's step. It also works: five live floors, thirty seconds each, actors
moving, saves round-tripping. The cost is that the swap list has to be right, and a static
that is missed leaks between rooms instead of failing loudly.

The runtime uses swapping, because the set of globals the simulation actually reads is
small and auditable (below), and because a room's save has to be a `Bundle` of one level
either way. Isolation stays available as the fallback if a leak ever shows up.

## The swap set

Per room, save and restore around every step:

| Field | Why |
|---|---|
| `Actor.all` | the set of actors waiting to act |
| `Actor.chars` | the set of living characters |
| `Actor.ids` | id to actor, for `Actor.findById` |
| `Actor.now` | the clock the actor queue is ordered by |
| `Actor.current` | the actor acting now |
| `Dungeon.depth` | which floor this is |
| `Dungeon.level` | the floor itself |
| `Dungeon.hero` | whose hero the rules are running for |
| `Dungeon.branch` | the branch the floor is on |
| `PathFinder` map size | derived from `Dungeon.level`, must follow it |

`Actor.nextID` is deliberately *not* swapped. It only has to be unique within a room, and a
shared counter that grows across rooms is harmless; the game already persists it in saves
through `Actor.storeNextID` / `restoreNextID`, so a room restores its own on load.

## Audit of the game's mutable statics

Searched the reference decompile for non-final `static` fields in the simulation packages,
and for every use of `Dungeon.hero` (2185 uses over 329 files).

`Dungeon.hero` alone is not the problem it looks like. 442 of those uses are in `ui`,
`windows` and `scenes`, which do not run on a server at all. The rest are gameplay reads —
`actors`, `items`, `levels` — and swapping the global means each of them sees the right hero
for the room being stepped. No call site needs changing. What matters is that nothing
*defers* work out of the step: a callback that runs later, under a different room's globals,
would read the wrong hero. The stand-in sprites complete their callbacks at once for exactly
this reason.

The remaining mutable statics, and the decision for each:

| Field | Decision |
|---|---|
| `Actor.keepActorThreadAlive` | shared. The runtime drives `act()` itself and never starts the game's actor thread. |
| `Dungeon.passable` | shared, safely. `findPassable` rebuilds it from `Dungeon.level` on every call and clears it first, so it is derived state that follows the room. |
| `Dungeon.gold`, `energy`, `challenges`, `chapters`, `generatedLevels` | shared. Run-level progression for the whole party, not per floor. |
| `Dungeon.quickslot` | per room. It is one global `QuickSlot` and two heroes would share it. |
| `Dungeon.droppedItems` | one object for the whole run, since every room of a run takes the one `Dungeon.init` made. Keyed by depth: a floor picks up what fell from the one above on its next step. |
| `Dungeon.seed`, `version`, `initialVersion`, `daily`, `dailyReplay`, `customSeedText`, `lastPlayed` | per room, set once when the room is created. |

## Step loop

Each room steps at 40 Hz on the realtime mod's own engine, `RealTime.tick()`, so a swing, an
enemy's wind-up and a walked tile take exactly as long as in solo play. The engine keeps its
time in a `RealTime.Clock`. The window has one, and every room has its own, made current
together with the room's globals. A room's clock also names the hero each actor's turn is
about, which is what `Dungeon.hero` is set to for that turn.

Each hero in a room carries a `HeroInput`, its player's attack mode and held button. A solo
hero has none and follows the window's button and the saved setting.

## Standing

A room draws nothing. `probe/Probe.java`'s `NetSprite` and `NetGroup` stand in for the
window: they record what the rules asked to be shown and fire every completion callback at
once, so an effect never makes the rules wait. Those become the server's stand-ins, and the
recorded events are what the protocol's `Event` messages carry to the clients.