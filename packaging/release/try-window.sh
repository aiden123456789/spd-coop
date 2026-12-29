#!/bin/bash
# try-window.sh <the release jar, or the program of an app>
# Opens the real window, for a picture of it. A machine that cannot draw is told apart from a game that does not start.
set -u
case "$1" in *.jar) start=(java -jar "$1") name=jar ;; *) start=("$1") name=app ;; esac
here=$PWD
command -v cygpath > /dev/null && here=$(cygpath -m "$PWD") # Windows itself knows no /c/
home="$here/home of the $name window" out="seen/$name-window.txt"
mkdir -p seen
screen=()
if [ "$(uname)" = Linux ]; then
  screen=(xvfb-run -a -s "-screen 0 1280x800x24")
  command -v xvfb-run > /dev/null || sudo apt-get install -y -qq xvfb libgl1-mesa-dri > /dev/null 2>&1
fi
# An app takes no options for its Java, so they go in this way.
JAVA_TOOL_OPTIONS="-Dspdcoop.silent=true '-Dspdcoop.home=$home' -Dspdcoop.profile=ci" \
  ${screen[@]+"${screen[@]}"} "${start[@]}" --quiet > "$out" 2>&1 &
launcher=$!
up=no
for i in $(seq 60); do
  sleep 1
  if grep -q '^Controllers: SDL 3' "$out"; then up=yes; break; fi # said in the game's first frame
  kill -0 $launcher 2>/dev/null || break
done
sleep 5
[ "$(uname)" = Darwin ] && screencapture -x "seen/$name-window.png"
kill -0 $launcher 2>/dev/null && alive=yes || alive=no
grep -v '^	\|INFO' "$out" | tail -40
echo "$name, first frame: $up, still running: $alive"
rc=0
if [ $name = app ]; then # the game has to run with the app's own Java, whatever else is installed
  if command -v cygpath > /dev/null; then
    games=$(powershell -NoProfile -Command "Get-CimInstance Win32_Process -Filter \"name like 'java%'\" | Where-Object { \$_.CommandLine -match 'spdcoop.loader.Main' } | ForEach-Object { \$_.ExecutablePath }" | tr '\\' '/' | tr -d '\r')
  else
    games=$(ps -Awwo command | grep 'spdcoop\.loader\.Main' | grep -v grep)
  fi
  echo "The game's Java: $(echo "$games" | cut -c1-160)"
  [ $alive = no ] || echo "$games" | grep -q 'runtime/' || { echo "That is not the app's own."; rc=1; }
fi
ended() { # this ends every Java, so only on a machine that is thrown away
  [ "${GITHUB_ACTIONS:-}" = true ] || return 0
  if command -v taskkill > /dev/null; then
    for p in spd-coop.exe javaw.exe java.exe; do taskkill //F //IM $p; done > /dev/null 2>&1
  else
    pkill java; pkill -x spd-coop
  fi
  sleep 2
}
kill $launcher 2>/dev/null
ended
if [ "$(uname)" = Darwin ]; then # the first start as a player sees it, which also asks the system for the Shift key
  JAVA_TOOL_OPTIONS="'-Dspdcoop.home=$here/home of the $name first start'" "${start[@]}" > "seen/$name-first-start.txt" 2>&1 &
  sleep 12
  screencapture -x "seen/$name-first-start.png"
  cat "seen/$name-first-start.txt"
  ended
  if grep -q 'Cannot ask for the Shift key' "seen/$name-first-start.txt"; then exit 1; fi
fi
[ $up = yes ] && [ $alive = yes ] && exit $rc
[ "${GITHUB_ACTIONS:-}" = true ] || exit 1

# Is it the machine? Then the game without any of ours fails here in the same way.
first=(); [ "$(uname)" = Darwin ] && first=(-XstartOnFirstThread)
game=$(cat "$home/config/game-path.txt")
${screen[@]+"${screen[@]}"} java ${first[@]+"${first[@]}"} -jar "$game" > seen/plain-game.txt 2>&1 &
sleep 20
ended
echo "--- the game without mods:"
tail -40 seen/plain-game.txt
why() { grep -m1 'Description :' "$1"; }
if grep -q "Couldn't create window" "$out" && [ -n "$(why "$out")" ] && [ "$(why "$out")" = "$(why seen/plain-game.txt)" ]; then
  echo "::warning::This machine cannot draw the game, with or without mods: $(why "$out"). The window has to be tried by a person."
  exit $rc
fi
exit 1
