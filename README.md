# spd-coop

Real-time combat, controller, multiplayer and web mods for Shattered Pixel Dungeon 4.0.4.

This repo contains **no game code, art or sound**. You supply your own copy of the game. Mods
change it in memory with [Mixin](https://github.com/FabricMC/Mixin) through
[Fabric Loader](https://github.com/FabricMC/fabric-loader), the same way Minecraft Fabric mods
do. The game's files are only read.

| Folder | What it is |
|---|---|
| `loader/` | Finds and checks the game, and teaches Fabric Loader how to start it |
| `api/` | Interfaces and balance numbers shared by the mods. Must stay browser-safe |
| `base/` | Keeps modded saves apart from the original's |
| `testkit/` | Plays the real rules with no window. Not shipped to players |
| `tools/` | Repo checker, Windows launch test, local-model scripts |
| `data/` | `balance.json`, taken from the online version |
| `docs/` | Plans and progress |

## Setup

Needs JDK 17. Create `local.properties` with the path to your copy of the game's desktop jar:

    game.jar=C:/path/to/ShatteredPD-v4.0.4-Java.jar

| Command | Does |
|---|---|
| `./gradlew runGame` | Starts the game with the mods |
| `./gradlew verify` | Unit tests, headless play, and the no-game-files check |
| `./gradlew distWindows` | Builds the player download in `dist/` |
| `tools/try-windows.ps1 -Game <folder>` | Starts that download and checks the window |

## Changing the game

Write a mixin in a mod module and list it in that module's `*.mixins.json`. Prefer small
injections over `@Overwrite`. Never copy a game class into this repo; `verify` fails if you do.

Licence: GPL-3.0-or-later, like the game. This is an unofficial mod.
