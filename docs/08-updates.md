# How the launcher updates

Date: 2026-12-29. Asked for by brandoncamp16. Code: `loader/Updates`, `loader/Picker`, `launcher/Current`, `tools/UpdateList`.

## What a player sees

- Each start asks the release page what is newest. With nothing new the game starts right away. Offline, or when the page does not answer within a few
  seconds, it does too.
- With something new the launcher opens. The launcher itself, the game and each mod have an "Update" button, and above them is "Update All".
  "Play" goes on without updating.
- Parts that use each other and have both changed are updated together, and the line says so. Otherwise an old mod could call something that is gone.
  `Mod Base` is what all mods stand on. The network and server parts belong to "Co-op Multiplayer".
- **The game** is offered in a newer version only when the mods in the release are made for it. A newer game would not run with older mods.

## How it works

- A release has a file `updates.properties` beside the downloads. `./gradlew updateList` writes it from the release jar: the number of the build, the SHA-256 of
  every jar inside, where in the file it lies, what each mod needs, and which game it is for (`loader/src/main/resources/game.properties`).
- The launcher asks for `releases/latest/download/updates.properties`, so it follows whatever release GitHub calls the latest.
- It compares hashes, not versions: a mod that did not change is no update. A release with a lower build number than its own is ignored.
- It fetches only the pieces it needs out of the release jar, and checks each hash.
- An update is a whole new folder in `bundles`, and `current.properties` says to use it. The old one stays as it was, so a game that runs is not disturbed,
  and a download that fails changes nothing. Unused folders go at the next start.
- Whoever downloads a newer app gets what is in it: `current.properties` holds only for the program it was made with. The same if a file is missing.
- What cannot replace itself is the small program that starts all this (`launcher/`) and the app's Java. When the rest needs a newer one, raise `Start.SHELL`
  and `Shell` in `build.gradle`; the launcher then shows "Open Page".
- So a new build of `main` keeps the apps of the last one, unless the launcher's own code has changed: `launcherCode` in `build.gradle`, and
  `packaging/release/apps.sh`. Whoever downloads one gets the newest with "Update All" at the first start. Numbered releases have new apps.
- A jar that somebody built for themselves has build number 0 and never asks.

## Trying it

`-Dspdcoop.updates=<address>/` takes another place than the release page, and an empty one never asks. `-Dspdcoop.home=<folder>` keeps it away from the real one.

## When a new version of the game comes out

Change the mods for it, `game.properties`, `supported-games.properties`, and `shatteredpd` in each `fabric.mod.json`. Launchers then offer all of it at once.
