@echo off
rem Runs games for others to join. The settings are in server.txt, which the first start makes.
rem Type "help" for the commands and "stop" to save and end.
cd /d "%~dp0"
runtime\bin\java.exe -cp "lib\*" spdcoop.loader.Dedicated %*
pause
