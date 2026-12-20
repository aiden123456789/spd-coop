@echo off
rem Starts your own copy of the game with the mods in the "mods" folder.
rem The first start asks where the game is. Delete config\game-path.txt to choose again.
cd /d "%~dp0"
start "" runtime\bin\javaw.exe -cp "lib\*" spdcoop.loader.Main %*
