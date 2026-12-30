# 6. Multiplayer: transport, sessions, host

Phase 4, parts 3 to 7. Piece 2 left the server able to run several live floors in one JVM and be
stepped by a test. This piece gives it players: a transport to carry bytes, sessions to bind a
connection to a room, and a host window a second player can join.

Done when two Windows players fight on one floor.

## Where each piece lives

| Code | Module | Why there |
| --- | --- | --- |
| `WsFrame`, `WsHandshake` | `net` | Pure byte and string logic, no sockets. Browser-safe by the build check, so the web client in part 4 can reuse it instead of forking it. |
| `WsConnection`, `WsServer` | `server.ws` | Owns a `Socket` and a thread. Not browser-safe, and only the host needs it. |
| `Session`, `Lobby`, `GameServer` | `server` | Binds connections to rooms and turns room state into messages. |
| `ServerMain`, `headless/` | `server` | The server as a program, and the patches that let the rules run with no window. |
| Multiplayer window, `HostProcess`, `NetGame` | `client` | What a player's window needs, whether it hosts or joins. |

`docs/04-protocol.md` stays the spec for the bytes *inside* a frame. This document covers the
frame layer and everything above it.

## The WebSocket layer

RFC 6455, hand-rolled, JDK only. There is no dependency to add and the host and the client are
both ours, so the only reason to reach for a library would be the web client later - and a
browser speaks the same protocol, which is exactly why the frame layer sits in `net` and not in
`server`.

`WsFrame` is framing: opcodes, the 7/16/64-bit length forms, the 4-byte masking key, and an
incremental `Parser` that tolerates a header or a payload arriving in pieces. It reports one
entry per *message*, with control frames passed through as they arrive, because RFC 6455
§5.5 lets a peer drop a ping between the fragments of a long message and a parser that
reorders or drops those would deadlock the game.

`WsHandshake` is the HTTP upgrade: parse the request head, check `Upgrade`, `Connection`,
`Sec-WebSocket-Version: 13` and the 16-byte `Sec-WebSocket-Key`, and answer with the SHA-1 of
key plus the fixed GUID, base64. It is a handful of lines and worth testing against the
worked example in §1.3 of the RFC rather than against our own encoder.

Both are protocol-strict: anything malformed raises `ProtocolException`, and the connection
turns that into a close frame. A peer that confuses us should be told, not ignored.

## Threading

The game's simulation state is static and not thread-safe - that is the whole reason the room
runtime exists (`docs/05-room-runtime.md`). So:

- one thread accepts and handshakes;
- one thread per connection reads and frames;
- **one** thread - the host's - steps the rooms and writes the replies.

A reader thread never touches room state. It decodes a message and hands it to the handler,
which puts it on a queue; the host's thread drains that queue at the top of each beat, inside
the same window where it already swaps the room's globals in. Writes go out from the host's
thread through `WsConnection.send`, which is synchronised so a late reader-thread ping cannot
interleave half a frame with a snapshot.

One thread per connection is fine for the handful of players a co-op dungeon has. A selector
would buy nothing here and cost a great deal of debugging.

## Session lifecycle

```
connect -> HTTP upgrade -> Hello -> Party (the lobby) | Refuse
                        -> Order ENTER -> Welcome | Refuse
                               -> Snapshot (again on every new floor)
        -> Delta / Event / Party ... forever
Move / Act / Attack / Target / UseItem / Choose / Chat / Ping  <- the player
```

`Hello` carries the protocol version, so a client built against a different `net` is refused
with a reason it can show rather than desynchronised. `Welcome` answers with the player's id
and the actor id its hero has on the floor, which is the number every later message and every
later delta refers to.

The lobby is small on purpose: it shows who is there and carries their chat until the player goes down.
While nobody is in the dungeon it is a waiting room (`GameServer.gathering`): the others say when they are ready, and the
first who came starts the game, or the next one if they leave. Everyone then goes down in the same beat
(`Lobby.together`), so a floor that has to be made is made for all of them. That goes for a saved run as well, and for a
server everybody had left. Everyone plays one run, and a newcomer starts beside whoever is
highest up. Each floor is a room; one with no players on it waits as it was left.

A player who leaves or loses the connection leaves their hero in a `Seat`, under their name. The run
waits when everyone has left, and joining under the same name goes on with the same hero. Only the player who
first took the name can: their installation sends a secret with every `Hello`, and the run keeps its SHA-256.
The secret goes to the host as it is, over a connection that is not encrypted, so it keeps out someone who knows
the password and a name, not someone who can listen in or runs a host of their own. While a name is
in use nobody else gets it, unless its connection has been silent for 5 seconds.

Whoever hosts is known to their server by the fingerprint of the same secret (`ServerMain.HOST`), and may remove players:
with a button in the lobby, or `/kick NAME` in the chat. On a dedicated server that goes for its operators, whom the console names
with `op NAME` and `Ops` keeps in `ops.txt`, by fingerprint as well: a name alone proves nothing. They have every
command of the console in the chat, with a slash in front, but `stop`, and `list` shows them no addresses.

A game is private unless it was given a name for the list. `Look` instead of `Hello` asks for that list: the server
answers for itself and for the other games on its computer (`Listing`), whose ports it was told at the start.

## What the host sends

- **Snapshot** - the whole floor, as the game's own `Bundle` save of the level and of the
  hero, gzipped into the `byte[]` fields the protocol already reserves. Only the host parses
  those; a joiner loads them into a fresh `Dungeon`.
- **Delta** - what moved, what took damage, who arrived and who left. An arrival carries the
  creature's own save; right after a snapshot the other heroes are sent this way. Rather than grow `Stands.Sink` to carry
  positions, the host *polls* each beat: after the step, still inside the globals window, it
  compares every actor's `pos` and `hp` against what it last sent and emits a `Change` per
  difference. That reuses the room runtime untouched and it is hard to get wrong, because the
  thing being compared is the state the client is trying to reproduce anyway.
- **Event** - a swing, a hit, a bolt, a sound, a line of text. Worth having for feel; the
  done-when does not depend on it, and HP deltas already prove the fight is landing.

- **Floor** - level edits: a door opened, a trap sprung, gas, fire. See `FloorNews`.

## The client

A joiner is a window like any other, with the rules off. It loads the snapshot into its own
`Dungeon`, keeps a map from actor id to the replica actor standing in for it, and applies
deltas by moving and re-healthing those actors. Input goes out through `HeroControl`, which is
already the single funnel every input mod calls (`api/HeroControl.java`) - so the multiplayer
bridge is one more implementation of an interface that exists, not a new path through the game.

The client's own hero is the one actor the client does not simulate: it moves on deltas like
anyone else, which keeps a second copy of the hero's rules from disagreeing with the host's.

Three things about a replica are easy to get wrong, and each has been a bug here:

- Reading a hero from a save puts its items in the *global* quickslots. `Saves.readActor` gives
  another player's hero a set to throw away.
- Effects missing from a save get new ids while it is read. `Saves.load` starts those far above the
  host's, so they cannot clash with a creature's.
- The title screen does not load the journal, so writing it after a network game would replace the
  player's own with an empty one. Saves, journal and badges are not written while one runs.

## Hosting is a second process

"Host game" starts this same installation again with `--headless spdcoop.server.ServerMain`, and
the host's window joins it over loopback. The rules call `GameScene` and sprites directly, so a
room inside the host's window would draw into it and fight it over the game's statics. The
no-window patches solve that, but they apply to a whole process. It also leaves one client path
instead of two.

- The server ends when its input pipe closes, so it cannot outlive the window that started it.
- It listens on this computer only, unless the player picks "Players: any computer".
- The password goes over in an environment variable, since other programs can read a command line.
- Traffic is not encrypted. The password keeps strangers out of a game on a home network; it is
  not protection on the open internet.

## Falling and getting up

A hero with no health left lies where they fell. They are out of the turn order, so they block nobody.

- A friend helps them up by stepping onto them on purpose, with a click or a key. It takes one turn, and
  they get up beside that cell, away from fire and gas, with a third of their health, everything they had
  and the hunger they had. It does not work while an enemy is in the room, even asleep, nor while a boss
  fight has the floor locked. These are the rules of Aiden's revive mod (pull request 4), in `Reviving`.
- They wait as long as a living friend is on their floor. When none is, a countdown of 10 seconds starts,
  and then they are back at the stairs with half their health, up to 3 times in a run. On Normal they keep
  their weapon and armour, and the rest waits in a backpack that only they can pick up. On Easy they keep
  everything.
- On a boss floor, or with no extra lives left, or with them off, only a friend can help.
- A body moves to the nearest floor when the ground under it falls in or becomes a wall.
- Who has an ankh is asked "Do you want to use your Ankh?" as long as a friend on the floor could help: Yes or Wait. Who waits
  lies there like anyone else, keeps the ankh if a friend helps, and is asked again after 30 seconds. Once nobody on the floor has been
  able to help for 5 seconds, the ankh is used. With nobody there from the start it works as in the original.
- A blessed ankh gets its owner up where they fell with everything, and a plain one asks what to keep. Without an answer for
  two minutes that is the weapon and the armour.
- When everybody has fallen and nobody can get up, the run is lost. Its save is deleted, and 10 seconds
  later a new dungeon starts with new heroes. An absent player's living hero keeps the run open.

## Waiting

Time goes on for everyone, so nobody rests or skips a turn. The Wait button makes a hero AFK, and only with no enemy near.
Hold Fast and Patient Strike reward a turn of waiting; here a hero has them after standing still for one turn (`Combat.standStill`).

## Saves

`RunSave` writes the whole run into one file: what the floors share, every floor, every hero. It does so
every minute, when somebody changes floor, gets up or leaves, and when the host closes. The new file is
written beside the old one and then takes its place. A damaged file, or one from another version, is
refused with a message and left alone.

A window that hosts keeps its run in `multiplayer.dat` beside the player's own saves, and asks whether to
continue it. A server run by hand uses `saves/multiplayer.dat`; `-Dspdcoop.save=<file>` changes that, and
`-Dspdcoop.new=true` starts over.

## The dedicated server

This answers the question left open earlier: the dedicated server keeps the loader and its
no-window patches, and each of its games is a `ServerMain`, the same as behind "Host game". `Dedicated` in
the loader reads `server.txt`, starts one process for each game on ports that follow each other, writes what is
typed to their input and shows the lines they mark for the console. When their input ends they save and stop.

`-Dspdcoop.console=true` makes a `ServerMain` listen to commands (`Console`); `Bans` is a file that the games of
one server share. A ban holds for an address and for a player's secret, whichever is met again. Everybody on the
server's own computer has one address, so there only the secret counts.
