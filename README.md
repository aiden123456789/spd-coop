# spd-coop

Real-time combat, controller, multiplayer and web mods for Shattered Pixel Dungeon 4.0.4.

This repo contains **no game code, art or sound**. You supply your own copy of the game. Mods
change it in memory with [Mixin](https://github.com/FabricMC/Mixin) through
[Fabric Loader](https://github.com/FabricMC/fabric-loader), the same way Minecraft Fabric mods
do. The game's files are only read.

| Folder | What it is |
|---|---|
| `launcher/` | What the release jar starts with: finds a new enough Java, unpacks the mods and hands over to `loader/` |
| `loader/` | Finds and checks the game, and teaches Fabric Loader how to start it |
| `api/` | Interfaces and balance numbers shared by the mods. Must stay browser-safe |
| `dropamount/` | Dropping a stack asks how many |
| `base/` | Keeps modded saves apart from the original's |
| `net/` | Messages between players and host. Must stay browser-safe |
| `server/` | Runs floors with no window and sends them to the players |
| `client/` | The Multiplayer window, lobby and chat, hosting and joining |
| `splitscreen/` | Up to four players on one computer, in one window |
| `quickslots/` | Up to six more quickslots, stacked or in one long row |
| `shopkeeper/` | Shopkeepers throw monsters out of the shop, and can be fought; beat one and his stock is free |
| `soundtrack/` | The Enhanced Audio mod: "Better SFX", "Better Ambience" and "Better Music" in the settings Audio tab, recorded by a player |
| `testkit/` | Plays the real rules with no window. Not shipped to players |
| `tools/` | Repo checker, Windows launch test, local-model scripts |
| `data/` | `balance.json`, taken from the online version |
| `docs/` | Plans and progress |

## Setup

The mods need Shattered Pixel Dungeon 4.0.4 (the desktop jar), which the first start can download from its maker: this repo holds no
game code, art or sound, and the repo rules check fails if any of it leaks into a build.

### Playing

Unzip the download for your system and open `spd-coop` in it. It has its own Java, so there is nothing to install:

| Download | For |
|---|---|
| `spd-coop-<version>-Windows.zip` | Windows 10 and 11 |
| `spd-coop-<version>-macOS-Apple.zip` | Macs with an Apple chip |
| `spd-coop-<version>-Linux.zip` | 64-bit Linux; the program is `bin/spd-coop` |
| `spd-coop-<version>-Java.jar` | Any of these, and Macs with an Intel chip, with [Java 17 or newer](https://adoptium.net) installed |

The first start asks which mods you want, all of them
ticked. If the game is not beside it, **Download** gets it from its official release page, and **Browse** takes a copy you have. Later it starts at once. **Hold Shift** while it starts to choose again, or click "Mods Installed" on the title screen, where a change can restart the game.

A mod needs others sometimes: switching it on switches those on too, and switching one off takes along what needs it.
Mods made by others go into the `mods` folder that "Open Mods Folder" shows. It is in `%APPDATA%\.spdcoop\launcher` on Windows,
`~/Library/Application Support/spd-coop-launcher` on a Mac and `~/.local/share/.spdcoop/launcher` on Linux, with the logs and the settings of the start.

On Windows the first start may be stopped, because the program is not signed: click More info, then Run anyway.

On a Mac:
- The first try to open it is refused, because it is not signed. Go to System Settings, Privacy & Security, and choose Open Anyway.
- Players in split-screen get windows of their own beside each other, not one window for all.
- Switch 2 controllers may not work.

From the source, `./gradlew runGame` starts the game with the mods and `./gradlew releaseJar` builds the jar in `dist/`.
`packaging/play` has launchers for that which need nothing installed: put them beside a folder `source` that holds this repo, and
start `PLAY.bat` or, on a Mac, `PLAY.command`.

To play together, click **Multiplayer** on the title screen. One player hosts with "Players: any
computer" and a password; the others enter the address the host is shown, and wait
there until everyone is ready and the first player starts the game. Who comes later sees in the lobby who is there and
goes down when they like. Up to five players share one run, from the first floor to the Amulet. The
connection is not encrypted, so use a network you trust.

`docs/07-multiplayer-scaling.md` says what grows with the number of players, and what a host can change under "Game Rules".

On one computer up to four can play, in one window. Press the menu button (Start) on another controller twice at any time, also in a
run you play alone, and pick a character. Or choose **Splitscreen** under Multiplayer first. Splitscreen is a mod of
its own, and needs the co-op mod and the controller mod.

The co-op mod needs `realtime`, `dropamount`, `server` and `net`; all of ours
need `api` and `base`. A mod whose requirements are missing stays off: the game says so when it starts, and the list of mods names what it needs.

To run games on a computer nobody plays on, build the server download with `./gradlew distWindowsServer`
and read the `README.txt` in it.

### Developing

JDK 17. Create `local.properties` in the repo root with the path to your copy of the game's
desktop jar:

    game.jar=C:/path/to/ShatteredPD-v4.0.4-Java.jar

| Command | Does |
|---|---|
| `./gradlew verify` | Unit tests, headless play, and the no-game-files check - run it before committing |
| `./gradlew runGame` | Starts the game with the mods |
| `./gradlew headlessCheck` | Bot soaks on the real rules, no window (`-Pdeep=10` for a longer run) |
| `./gradlew releaseJar` | Builds the jar that players with Java download, in `dist/` |
| `./gradlew updateList` | Lists what is in that jar, for the launchers that players have already |
| `./gradlew releaseApp` | Builds the app for the system it runs on, with its own Java, in `dist/` |
| `./gradlew distWindowsServer` | Builds the dedicated server's download |
| `tools/try-windows.ps1 -Game <folder>` | Starts the player download and checks the window |
| `tools/try-server.ps1 -Game <folder>` | Starts the server download and types at it |
| `tools/two-windows.ps1 -Game <jar> -Steps "..."` | Plays host and joiner in two real windows |

`STATUS.md` says what is done and what is next; `docs/` holds the plans and `docs/progress.md`
the per-phase log.

### Releasing

GitHub builds every push to `main`, with the apps for Windows, Linux and Macs with an Apple chip (`.github/workflows/build.yml`). To release:
set the version in `build.gradle`, push that, and push a tag of the same version with a v, like `v0.4.0`. GitHub makes a **draft** with the apps and the jar, but only if they pass when tried on all of these systems.
Players see it, and the game tells them about it, once somebody publishes the draft.

Each push to `main`, a merged pull request too, also replaces the release `preview`, which is the latest release for now. It has the
new jar and the apps of the release before, which update themselves from it. An app is built again only when the launcher's own code has changed (`launcherCode` in
`build.gradle`) or the app is missing, and is added when it is done. The tests on each system come after that, so look at them too. Pull requests are only built. To test before a numbered release: `gh workflow run build.yml --ref main`. Launchers offer players what is new in the latest
release: see `docs/08-updates.md`.

## Changing the game

Write a mixin in a mod module and list it in that module's `*.mixins.json`. Prefer small
injections over `@Overwrite`. Never copy a game class into this repo; `verify` fails if you do.

Licence: GPL-3.0-or-later, like the game. This is an unofficial mod.

The apps carry a [Temurin](https://adoptium.net) Java 17 (GPL 2 with the Classpath Exception; its licences are in the folder `legal` of its `runtime`). The release jar carries Fabric Loader and Mixin, ASM, and JNA. The controller mod carries SDL 3 (zlib licence) and, on Windows, [libusb](https://github.com/libusb/libusb) (LGPL 2.1, unchanged; its licence is beside it in the jar).
