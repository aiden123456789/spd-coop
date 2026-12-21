# 6. Multiplayer: transport, sessions, host

Phase 4 part 3. Piece 2 left the server able to run several live floors in one JVM and be
stepped by a test. This piece gives it players: a transport to carry bytes, sessions to bind a
connection to a room, and a host window a second player can join.

Done when two Windows players fight on one floor.

## Where each piece lives

| Code | Module | Why there |
| --- | --- | --- |
| `WsFrame`, `WsHandshake` | `net` | Pure byte and string logic, no sockets. Browser-safe by the build check, so the web client in part 4 can reuse it instead of forking it. |
| `WsConnection`, `WsServer` | `server.ws` | Owns a `Socket` and a thread. Not browser-safe, and only the host needs it. |
| `Session`, `Lobby`, `GameServer` | `server` | Binds connections to rooms and turns room state into messages. |
| join screen, replica, `HeroControl` bridge | `server` (host) and `client` | One window each. |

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
connect -> HTTP upgrade -> Hello -> Welcome | Refuse
                               -> Snapshot (once)
        -> Delta / Event / Party ... forever
Move / Attack / Target / UseItem / Choose / Chat / Ping  <- the player
```

`Hello` carries the protocol version, so a client built against a different `net` is refused
with a reason it can show rather than desynchronised. `Welcome` answers with the player's id
and the actor id its hero has on the floor, which is the number every later message and every
later delta refers to.

The lobby is small on purpose: join by name into a room that has space, or start a new one.
Party screens, chat rooms and password-protected public dungeons are phase 5.

## What the host sends

- **Snapshot** - the whole floor, as the game's own `Bundle` save of the level and of the
  hero, gzipped into the `byte[]` fields the protocol already reserves. Only the host parses
  those; a joiner loads them into a fresh `Dungeon`.
- **Delta** - what moved and what took damage. Rather than grow `Stands.Sink` to carry
  positions, the host *polls* each beat: after the step, still inside the globals window, it
  compares every actor's `pos` and `hp` against what it last sent and emits a `Change` per
  difference. That reuses the room runtime untouched and it is hard to get wrong, because the
  thing being compared is the state the client is trying to reproduce anyway.
- **Event** - a swing, a hit, a bolt, a sound, a line of text. Worth having for feel; the
  done-when does not depend on it, and HP deltas already prove the fight is landing.

Level edits - a door opened, a trap sprung, an item dropped - are deliberately out of scope
for part 3. They are phase 5 saves work.

## The client

A joiner is a window like any other, with the rules off. It loads the snapshot into its own
`Dungeon`, keeps a map from actor id to the replica actor standing in for it, and applies
deltas by moving and re-healthing those actors. Input goes out through `HeroControl`, which is
already the single funnel every input mod calls (`api/HeroControl.java`) - so the multiplayer
bridge is one more implementation of an interface that exists, not a new path through the game.

The client's own hero is the one actor the client does not simulate: it moves on deltas like
anyone else, which keeps a second copy of the hero's rules from disagreeing with the host's.

## Open: the dedicated server

`HeadlessSprites` and `HeadlessPlugin` blank the window out, and both are loader mixins - they
run because Fabric is present. A loader-less dedicated server has neither, so it needs its own
way to keep `PixelScene`, `ActionIndicator`, `StatusPane` and the rest from drawing into a
window that does not exist. Options, in the order they should be tried: run the same mixins
with a stub loader; blank those classes by reflection at boot the way `Stands` replaces
sprites; or find that the room runtime already never reaches them, because a room has no
`Game`. The third is cheap to check and may make the question disappear.