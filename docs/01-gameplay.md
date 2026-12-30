# Co-op gameplay: what the fork does, and what we should do

Date: 2026-12-20. Sources: the fork at `pixel_dungeon_online` (`296f9d8`) and upstream
Shattered Pixel Dungeon v4.0.4 (`f04c9b0`). Paths are relative to the fork's `backend/app/`.

This replaces `docs/2026-12-20-multiplayer-gameplay-handoff.md` in the fork, which has
errors (listed at the end).

## 1. How the fork plays

### Time

This is the biggest departure from vanilla. A room uses one of two modes.

**Real-time (the default).** Everything runs on a 40 Hz clock. One vanilla turn is one real
second, and a base-speed step takes 0.15 s. The tactical layer of SPD (stop, think, spend a
consumable) mostly disappears, because thinking costs health.

**Turn-based (labelled experimental).** This is the valuable part. It is *not* round-robin
(`engine/turn/instance.py`):

- Each hero has their own next-action time. Acting costs that hero the normal SPD time.
- The world advances only when no hero who matters is due. Several heroes can be due at
  once and act in any order.
- A hero who sees no enemy and is idle is **parked**: they never hold up the clock.
- A hero who is due and can see an enemy holds up the clock until they act, or until the
  turn timer (60 s by default) makes them wait.
- Long walks continue one step per turn and stop when a new enemy appears.

Its main flaw is that there is **one clock for the whole room**:

- A fight on floor 3 freezes a teammate who is exploring floor 5.
- A parked hero's time still passes, so an idle player gets hungrier while others act.

### The party

| Rule | Fork behaviour | Where |
|---|---|---|
| Size | 5 connected in private rooms; no cap found for the public room | `api/connection_manager.py:81,703` |
| Floors | Each hero takes stairs alone. Any number of floors can be active; empty floors freeze | `engine/game/floors.py:66` |
| Vision | Fog and explored map are per hero | `engine/game/visited_cells.py` |
| XP | Killer gets full XP. Other living heroes on that floor get half, rounded up | `engine/game/mob_death.py`, `_award_kill_xp` |
| Gold | Per hero | `engine/game/npc_economy.py` |
| Floor loot | First to pick it up owns it. In this mod everyone finds their own, and a thrown weapon stays its thrower's | `engine/game/items.py` |
| Friendly fire | Direct attacks cannot hit allies. **Bombs can** | `engine/game/bombs.py`, `_explosion_victims` |
| Enemy targeting | Current aggro target, else the nearest visible hostile | `engine/game/ai_spd_common.py` |
| Boss entry | Party vote for Tengu and Dwarf King only | `tengu_arena.py`, `ai_dwarf_king.py` |
| Winning | One hero holding the Amulet ends the run for everyone | `engine/game/amulet_flow.py` |
| PvP | Optional "dungeon faction" lets players be monsters | `api/connection_manager.py:703` |

### Loot and difficulty scaling

- Potions and scrolls scale with the number of living heroes: 1x solo, then +0.5x per
  extra hero, up to 3x for five. This applies to floor generation and monster drops.
- Food, gear and gold do **not** scale, but every hero has their own hunger. (Ours does scale food: see below.)
- I found **no** scaling of enemy or boss health, damage or count with party size.
- Monsters respawn every 2.5 turns plus 0.15 per depth, up to the floor's limit. Vanilla
  is 50 turns, so this is roughly 15 to 20 times faster. It is an XP and loot farm.
- Only the public room also respawns items, chests and bosses.

### Death

| Case | Result |
|---|---|
| Blessed Ankh | Instant revive |
| Unblessed Ankh | Choose 2 items to keep |
| Easy or Normal, not a boss floor | Up to 3 respawns at the stairs with 50% HP. After each one the player is told how many are left |
| Hardcore | No respawns. Friends can help each other up, and once everyone has fallen the run is over. Chosen before a run begins, and kept to its end |
| Boss floor, or respawns used up | Final death |
| Gear | Dropped in a backpack that only its owner can recover |
| Disconnect | Hero becomes a ghost enemies ignore. After 60 s it **dies**, except in private rooms that reached depth 2, where it is kept |

## 2. Design problems to avoid

These are the co-op flaws in the fork, by reading the code.

1. **One subclass per party.** Tengu drops one mask and the Dwarf King one crown, however
   many heroes there are. In a party of five, four never get a subclass or armor ability
   from that kill.
2. **One reward per quest.** The Ghost, Wandmaker and Imp each pay one hero.
3. **Confused identification.** When one hero identifies a potion, the rules treat it as
   known to the party, but teammates still see it as unknown.
4. **Teammate revive appears broken.** The Reviving Potion clears `is_downed` but never
   sets `is_alive` (`engine/game/movement/melee.py:94-108`).
5. **Easy is harsher than Normal on respawn.** The comment says Easy keeps all gear. The
   code keeps weapon and armor only on Normal (`engine/game/players.py:706-709`).
6. **Loot depends on who is alive when a floor is first generated,** so late joiners
   dilute a floor that was rolled for fewer people.
7. **Bosses do not scale,** so five heroes flatten them.

## 3. Rules for the new game

**Decision (brandoncamp16, 2026-12-20): keep the fork's gameplay systems fully intact.** Section 1
is therefore the specification, including real-time and turn-based rooms, the public
dungeon, private rooms, playable monsters, party loot, shared XP, respawns and AFK ghosts.

**Update (same day):** turn-based rooms are postponed. brandoncamp16 may want their own turn-based
version later, so the fork's is not being carried over. Balance numbers are reused as they are.

The original jar supplies vanilla behaviour. The server mod supplies everything in
section 1 that differs from it.

Section 2 lists flaws. Until decided otherwise:

- **Fix** what is clearly broken: teammate revive (4) and Easy dropping more gear than
  Normal (5).
- **Fixed** 2026-12-25: every hero has a mask and a crown (1), and as many blobs and shards as alone.
- **Fixed** 2026-12-27: every hero has a reward of every quest (2).
- **Keep** what may be intended: split
  identification (3), loot rolled for living heroes (6), unscaled bosses (7). Each gets a
  server setting, defaulting to the fork's behaviour.

**Built 2026-12-24.** What all of it does now, with every number, is in `docs/07-multiplayer-scaling.md`. Playable monsters
become a mod of their own later (brandoncamp16, 2026-12-24).

### Everyone finds their own loot

Built 2026-12-29 in `server/.../Loot.java`. It takes the place of the earlier rule, by which finds grew in number with the party.

**Decision (aiden123456789, 2026-12-28):** the number of items does not depend on the number of players. Enemies and items are as many
as in solo play, and every player finds loot of their own, which the others do not see. Shared are only what a player drops, and keys.

- **A floor:** the first hero there finds what the game made. Everyone else finds things in the same places, of the same kind and as good:
  another potion for a potion, another weapon of the same tier and level for a weapon. What a floor has to have is the same for all:
  strength, upgrades, food, and the potion that opens a room. What has no kind, such as gold, is the same too.
- **An enemy** is searched once for each hero on its floor, by the game's own odds for that hero. So is high grass.
- **What a boss, a statue, a mimic, the sacrificial fire or a freed spirit leaves** is there for every hero of the run, also for those on other floors.
- **Shops** have goods for everyone.
- **Magic wells** can be used once by every hero, by drinking or by throwing something in (`Wells`). A well is dry only for who has used it.
  Sacrificial fires are as they were.
- **Keys** are the party's: there is one, and a door is open to all. A locked chest that somebody opens is open to all as well, and everyone
  has their own thing in it. In a vault where one chest of several can be opened, the party opens the same one.
- **What a player drops, throws or loses to a thief** is there for everyone, once. Loose things of somebody's own under it move aside.
- **Also shared:** the Amulet, and what the imp's vault is about. Dark gold belongs to whoever picks it up, and the blacksmith counts it all together.
- **Fire, frost and blasts** hit what lies there for everyone.
- **Who joins later** finds their own things on floors that others have been on, but not what enemies dropped there before.
- **Floors from older saves:** what already lies there is shared.
- **How it works:** the host has a map of heaps for each hero and puts the right one into `level.heaps` when the rules turn to that hero
  (`Room.about`). Each window is told only of its own (`Broadcaster.heaps`).

### The blacksmith's mine

The quest is the game's own: its crystals, gnolls, guardians and gold are as in solo play. For a party:

- He drops a pickaxe for every other hero when he hands over the first. Who still has none, and sees none in the mine, gets one at the way out.
- The quest is done when the last hero who can walk leaves the mine. Until then everyone may go up and down.
- He pays for the dark gold of all of them together, up to the game's 2000, and owes everyone that much. He takes everyone's pickaxe back, and each hero can buy their own from him as in the game: 250 favour, or nothing with 2500.

## 4. Errors in the old handoff doc

- "Mobs stay dead" in vanilla: wrong. Vanilla respawns them every 50 turns.
- Item, chest and boss respawns apply to the public room only.
- Teammates cannot resurrect a dead hero; that path appears broken.
- Party identification is only half shared.
- `sim_unit` is not the only difference between modes. Turn mode has about 2,000 lines of
  its own code.
- The global loop does not always broadcast: idle private rooms hibernate after 60 s.
- Several file paths are wrong, such as `engine/game/turn/` (it is `engine/turn/`).
