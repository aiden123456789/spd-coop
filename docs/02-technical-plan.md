# Technical plan: Java server mod + Rust client

> **Alternative, not current.** The direction is now `03-java-mod-plan.md`.

Date: 2026-12-20. This replaces the earlier TeaVM plan. "Tested" means I ran it against
the official v4.0.4 jar; the code is in `probe/`. "Not tested" means it is design only.

## 1. Design

```
 Rust client (new code)                      Java server
 ┌───────────────────────────┐   actions   ┌───────────────────────────────┐
 │ Browser: WebGPU / WebGL2  │ ──────────► │ Server mod (new code)         │
 │ Desktop: Vulkan           │             │  rooms, network, co-op rules  │
 │ UI, input, sound, effects │ ◄────────── │ Original Shattered jar        │
 └───────────────────────────┘   events    │  (never modified on disk)     │
        ▲ art, sound, text                 └───────────────────────────────┘
        └──────── asset pack exported from the same jar ───────┘
```

- **Server:** loads the original jar as a library and changes it in memory, like a
  Minecraft mod loader.
- **Client:** knows no game rules. It draws what the server reports and sends inputs.
- **Solo:** the desktop client starts a private local server, as Minecraft does.

## 2. Feasibility

**Feasible.** Using the unmodified jar (SHA-256 `1e98d7d7...0a8d7f`, matching GitHub):

| Question | Result |
|---|---|
| Is the jar readable and moddable? | Yes. 2,771 game classes, original names, debug info, no obfuscation |
| Do its rules run without a window? | Yes. All 26 floors generate, about 12 ms each |
| Can two heroes share a floor? | Yes. 300 fights, 941,492 actions at 3.8 µs each. 292 finished; 8 crashed |
| Can the turn queue run in real time? | Yes. 40 of 40 rooms: five heroes on one floor, 60 simulated seconds at 40 Hz. Median 0.004 ms per tick, 99% under 0.17 ms |
| Can a Rust client get the art? | Yes. 157 PNG, 98 sound and music files, 221 text files, 3 fonts |
| What about animation timing, which is Java code? | Exported as JSON: 109 of 110 sprite classes, 504 animations |

How to read this:

- It took one replacement class and eight classes patched in memory.
- The crashes that named a location were gaps in my stand-in sprites. Three gave no
  location and were not traced.
- The fork measured 2 to 8 ms per tick, but the runs are not directly comparable. Mine
  had idle heroes in real time, one floor and no networking.
- Heroes only rested and attacked. Items, talents, bosses and menus were not exercised.

### What is hard

| Work | Size | Difficulty |
|---|---|---|
| Rust client: screens, windows, effects, tiles | About 64,000 lines of Java presentation code to replace, though not line for line | **Largest job**, low risk |
| "Which hero?" audit | `Dungeon.hero` about 1,460 times in rule code | **Highest risk** |
| Several active floors in one room | Level and turn queue are global variables that must be swapped per floor | Medium, not tested |
| Choices inside rules, such as "pick an item" | About 170 places open a window or selector | Medium, repetitive |
| Fork rules rewritten as Java mod code | Everything in section 1 of `01-gameplay.md` | Medium |

### Limits to accept

- **The browser cannot run the Java server.** Browser solo play needs a hosted server.
  Only the desktop version can play offline.
- **Desktop solo needs Java.** Bundle a small Java runtime with the download.
- **Vulkan does not exist natively on macOS.** The graphics library uses Metal there.
- **Pin one jar version.** Patches target exact methods, so each upstream release needs a
  check before upgrading.

## 3. Choices

| Part | Choice | Why |
|---|---|---|
| Server | Java 25, plain Java mod code | Same language as the rules |
| Patching | Replacement classes plus in-memory bytecode patches | Proven by the probe. Consider the Mixin library if patches pile up |
| Client | Rust with `wgpu` | One renderer for browser WebGPU and desktop Vulkan, with WebGL2 fallback |
| Network | WebSocket, binary messages | Works in both clients. Enough for this game's message rate |
| Message format | One schema that generates Java and Rust types | The two sides cannot drift apart |
| Assets | Server tool exports a versioned pack from the jar | Desktop can read it locally, the browser downloads it |

Browser notes:

- WebGPU needs HTTPS, so hosting needs a domain with a certificate, or a tunnel.
- The jar holds about 18 MB of music and 18 MB of text in all languages. Stream music, and
  send only the player's language.

### Keeping real time without the fork's lag

- One turn equals one second, as in the fork. A 40 Hz clock lets each actor act when its
  time arrives. This reuses the original queue instead of a second set of rules.
- Walking is 0.15 s per tile in the fork, much faster than one turn. The mod must scale
  movement time separately. Not tested.
- Send changes only. An idle room sends nothing; the fork sends about 86 KB/s per player.
- **Real time still needs light movement prediction** in the client, or your own hero
  will feel delayed by your ping. Predict walking only, never combat.
- Each room gets its own class loader, so rooms do not share global state. Not tested.

## 4. Milestones

| # | Build | Done when |
|---|---|---|
| 1 | Server mod loader, bots using every item, all bosses | 1,000 full bot runs without a crash |
| 2 | Several active floors, isolated rooms | Five bots on five floors, in two rooms at once |
| 3 | Asset exporter and Rust renderer | One floor looks right on Vulkan, WebGPU and WebGL2 |
| 4 | **First playable:** move, fight, pick up, stairs | Two people, one in a browser and one on desktop, clear floor 1 |
| 5 | Inventory, item choices, talents, shops, alchemy | Reach and beat Goo |
| 6 | All fork systems, checked against `01-gameplay.md` | Every row in section 1 has a passing test |
| 7 | Phone controls, sound, saves, HTTPS hosting, desktop package | Friends can join from a link |

Milestones 2 and 3 can run in parallel. Milestone 2 carries the largest untested
assumption, so do not build much client before it passes.

## 5. Licence

- The mod and client build on GPLv3 code and art, so treat both as GPLv3.
- **A private repo is fine while only you have the game.** Once friends receive the
  client, including through a browser, they are entitled to its source. Giving them repo
  access or a source archive is enough. It does not have to be public.
- Keep the original credits. Some sounds are CC Attribution and need theirs too.
- Use a name without "Pixel Dungeon" if you ever publish it.
- Upstream's author asks people not to use generative AI on Pixel Dungeon versions, and
  not to contact him if they do. The licence permits it; do not contact upstream.
