# How multiplayer scales

Date: 2026-12-29. What changes when several heroes play one run, by how much, and who is counted. This is
what the code does now. `docs/01-gameplay.md` has the decisions behind it. Solo play never runs any of it.

A run holds up to five players, on any number of floors at once.

## At a glance

| Heroes | 1 | 2 | 3 | 4 | 5 |
|---|---|---|---|---|---|
| What each hero finds | 1x | 1x | 1x | 1x | 1x |
| Experience of a kill, for all together | 1x | 1.5x | 2x | 2.5x | 3x |
| Turns until the next enemy on floor 2 / 12 / 24 | 50 | 2.8 / 4.3 / 6.1 | the same | the same | the same |
| Boss toughness, only with `bosses = party` | 1x | 1.5x | 2x | 2.5x | 3x |
| Boss toughness, only with `bosses = double` | 1x | 2x | 3x | 4x | 5x |

Never scaled, by any rule: the health, damage, speed and number of ordinary enemies on a floor; what a hero finds; a shop's stock and its
prices; hunger, which every hero has alone.

## Who is counted

| Rule | Heroes counted | When |
|---|---|---|
| Who finds something on an enemy | On that floor, fallen and AFK too | At the kill |
| Experience | On that floor | At the kill |
| How soon enemies come back | The whole run | All the time |
| Boss toughness | On that floor | At each blow |
| Embers, what bosses leave, quest rewards | The whole run, fallen and AFK too | When they are handed out |

- **Fallen** and **AFK** heroes count for nothing in experience, respawns and boss toughness. An AFK hero gets no experience, and enemies ignore them.
- **Players who left** are not in the dungeon and never count. Their hero is kept for them.
- **Players in the lobby** do not count until they go down.
- **Late joiners** find their own things on floors that others have been on, but not what enemies dropped there before.
- Heroes past the fifth would add nothing, but there cannot be more.

## Loot

Code: `server/Loot` and the `Own...Mixin`s. The decision and every case are in `docs/01-gameplay.md`, "Everyone finds their own loot".

- Nothing grows with the party. Every hero finds as much as when playing alone, and sees only their own.
- On a floor the first hero finds what the game made, and the others something of the same kind and as good in the same places.
- An enemy is searched once for each hero on its floor. What a boss leaves is there for every hero of the run.
- One for all are keys, the Amulet, and whatever a player drops. Things of somebody's own that lie there move aside for it.

## Experience

Code: `SharedXpMixin`.

- The killer gets all of it, as alone. Every other hero on the floor who is up and not AFK gets half, rounded up.
- It is not split: a second hero takes nothing from the first. 5 experience is 5 and 3; 1 is 1 and 1.
- What the killer gets decides. An enemy too weak to teach the killer anything teaches the others nothing either.
- Only experience is shared. What a kill does for a ring, an artifact or a monk stays with the killer.
- Heroes on other floors get nothing.

## Enemies that come back

Code: `server/Respawns`.

- Alone, one comes back every 50 turns. With two or more heroes in the run it is **2.5 turns, and 0.15 more for each floor down**.
  It does not get faster with a third.

| Floor | 2 | 4 | 7 | 12 | 17 | 24 |
|---|---|---|---|---|---|---|
| Turns | 2.8 | 3.1 | 3.55 | 4.3 | 5.05 | 6.1 |

- A turn is one second, and 0.75 s in a fight on Normal.
- The floor's limit is the game's own: 3, and the last step towards the next boss (floor number modulo 5), and 0 to 2 more; a third more on a large floor.
  So cleared floors fill up again quickly, but never more than usual.
- What makes the game's own time shorter makes this one shorter by the same share: a dark floor, carrying the Amulet, a Dimensional Sundial's effect. Never under half a turn.
- They come asleep, unless the Amulet has been found, and never where any hero of the floor can see it.
- Not on floor 1, not on boss floors, and in the mines at their own pace.
- When the second hero leaves, falls or goes AFK, it is 50 turns again, and the other way round at once.

## Bosses

Code: `server/BossHealth`, `OwnBossLootMixin`, `OwnMasksMixin`, `OwnCrownMixin`, `TenguDoorMixin`, `KingDoorMixin`.

- **Usually bosses are as tough as alone.**
- With `bosses = party` a blow takes less: its damage is divided by 1 + 0.5 for each hero past the first ("+50%"), and with `bosses = double` by 1 + 1 for each ("+100%"). A part left over is a chance of one more point.
  The health shown stays the usual number, because the fights change at certain health.

| Heroes up on the floor | 1 | 2 | 3 | 4 | 5 |
|---|---|---|---|---|---|
| A blow of 30 takes | 30 | 20 | 15 | 12 | 10 |

- It holds for the boss alone, on boss floors: not for who the boss calls, and not for the part of the Dwarf King's fight in which his servants have to fall.
- It follows the heroes: when one falls, the next blow takes more again.
- What a boss does to heroes never grows.
- The doors to Tengu and the Dwarf King close once every hero on the floor who is up and not AFK is inside.
- Whoever is AFK outside when a boss's fight begins is put into it, beside a friend, as soon as they are back.
- Bosses leave their rewards for every hero of the run: a mask for each who has no subclass yet, a crown, and the Goo's blobs or the DM-300's shards.
  Each sees only their own. The key stays one.

## Quests

Code: `server/QuestRewards`, `RewardChoice`, `realtime/QuestLog`.

A quest is done once, by whoever does it, and then every hero of the run gets a reward. Two may choose the same thing.

| Quest | What each hero gets |
|---|---|
| Ghost | One of the two things on offer. The Ghost leaves when all have chosen |
| Wandmaker, corpse dust | One of the two wands. There is one dust, and handing it in counts for all |
| Wandmaker, embers or Rotberry seed | An ember or a seed of their own, to hand in for one of the two wands or to keep |
| Imp | One thing out of the vault, which stays open until everybody has been through it. The statue counts for all; what stands on the pedestals is there once |
| Blacksmith | Their own favour to spend, for the dark gold of all together, and a pickaxe of their own. The mine is done when the last one leaves it |

- Who has not chosen yet is told. Nobody is rewarded twice for one quest. That is saved with the run.
- What a quest asks for is each hero's own if a recipe uses it. That is the newborn elemental's embers (Summon Elemental) and the rot heart's
  Rotberry seed (Potion of Strength). Corpse dust and ceremonial candles are good for nothing else, so there is one set for the party.
- The Wandmaker stays while anybody has not had a wand. Who joined after the embers or seeds were left gets a wand without one.

## Falling and getting up

Code: `GameServer.fall`, `rise`, `Room.raise`.

| | What happens |
|---|---|
| A friend helps | Clear the room and step onto the fallen hero: they get up with 1 health and everything they had. No limit |
| Nobody on the floor can | After 10 s the hero is back at the stairs with half their health. **Three times** in a run |
| On a boss floor, or with none left | They lie there until a friend helps |
| Ankh | With a friend standing, its owner chooses: use it now, or wait. It is used once nobody on the floor has been able to help for 5 s |
| Everybody has fallen | The run is lost, and a new one starts after 10 s |
| Extra lives off | Nobody gets up at the stairs. A friend or an ankh still helps |

- Each hero has three returns, however many heroes there are.
- On Normal the hero comes back with weapon and armour, and the rest lies in a backpack where they fell, which only they can pick up. On Easy they keep it all.

## Difficulty

The difficulty does not depend on the number of heroes, and comes on top of everything here.

| | Easy | Normal |
|---|---|---|
| Time between an enemy's attacks | 3 s | 1 s |
| A turn in a fight | 1 s | 0.75 s |
| After a return to the stairs | Everything is kept | A backpack to fetch |

Extra lives are a choice of their own, on either difficulty: on (three for each hero) or off. It is made before a run begins and stays to its end.

## Rules a host can change

On the Host page: "Game Rules", where Extra Lives are as well. On a server: `server.txt`, for all of its games or, as in `2.bosses = party`, for one. They hold from the start of the server.
What is not as usual is said in the chat to everybody who joins, and `/rules` says it again.

| `server.txt` | Usual | Other |
|---|---|---|
| `respawns` | `fast` | `normal`: 50 turns, whatever the party |
| `bosses` | `normal` | `party` or `double` |
| `public` | `no` | `yes` |

The amounts of loot and experience cannot be changed.

## Public dungeon

`public = yes`. A dungeon that goes on, for people who come and go. Code: `server/Refill`, `GameServer.bosses`, `GameServer.anew`.

- **Enemies** come back in three quarters of the time above, also for one hero alone. Floor 1 has up to 8.
- **Items:** every 5 s up to 3 new things for each hero on the floor, until as much lies there for them as when the floor was made. 28 % potions,
  28 % scrolls, 15 % armour, 14 % stones, 8 % food, 7 % thrown weapons. Never Strength or Upgrade.
- **Chests:** 20 s after a hero opened one there is another of its kind somewhere for them, with 1 to 3 of these things in it, and its key lies on the floor.
- As everywhere, only the hero they came back for sees these things. Keys are for all.
- Items and chests come back only while somebody is on the floor, and not on boss floors or in quest areas.
- **Bosses** come back 30 s after they died at the earliest, once everybody has left the floor and no backpack lies there. Everybody is told. Who comes up from below
  to such a floor starts at its entrance.
- With **extra lives off** there are no returns here either, but the dungeon goes on.
- **Heroes who are lost for good** are replaced by a new one of the same class on floor 1, 10 s after nobody on their floor can help. The dungeon does not end.
  Only winning with the Amulet ends it.
- New players start on floor 1.
- Strength and upgrades stay as many as one hero finds. That makes a long public dungeon hard, as in the online version.
- A run that was played alone never becomes public.

## Winning

One hero with the Amulet can end the run for everybody. Each player gets a place in their own rankings, with their own hero and the statistics of the run, and the badges
for winning. All other badges, and the journal, belong to solo play.

## Time

- All floors with a hero on them run at the same time. Empty ones stand still.
- In a fight, everybody on a floor shares one beat.
- A player who has the dungeon to themselves pauses it by opening a window, if "Pause In Menus" is on. With a second player in the dungeon nothing pauses.

## Where this is not the online version

| | Online version | Here |
|---|---|---|
| Loot | Grows with the party, first come, first served | Everyone finds their own |
| Helping a friend up | Broken | Works |
| Easy | Loses more than Normal | Keeps everything |
| Bosses with the party | Never | A rule, off at first; the factor is ours |
| Quest rewards for each hero | Never | Always |
| Boss rewards for each hero | Never | Always |
| Bosses of a public dungeon | Come back while heroes are there | Only once the floor is empty, as the floor is made anew |
| Enemies on floor 1 of a public dungeon | None come back | Up to 8 |
| A player who leaves | Their hero can die after 60 s | Their hero is kept |

## Where the numbers are

| Number | Place | Check |
|---|---|---|
| Whose loot is whose | `Loot` | `rules`, `net` |
| 2.5 and 0.15 turns, public x0.75, 8 on floor 1 | `Respawns` | `scaling`, `public` |
| Boss 0.5, at most 5 | `BossHealth` | `scaling` |
| 5 s, 20 s, 3 things, 1 to 3 in a chest | `Refill` | `public` |
| 30 s for a boss, 10 s for a return, 10 s for a new run | `GameServer` | `public`, `fall` |
| Three returns | `Seat` | `fall` |
| Five players | `Lobby` | `net` |

The checks are parts of `./gradlew headlessCheck`.
