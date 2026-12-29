@echo off
rem Starts Shattered Pixel Dungeon with all the mods.
if not exist "%~dp0start.ps1" (echo Extract the whole zip first, then run this again. & pause & exit /b 1)
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0start.ps1" runGame
pause
