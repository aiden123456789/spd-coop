#!/bin/bash
# try.sh <the release jar, or the program of an app> <folder with the test kit> <parts...>
# Starts the release the way a player does, but with the test kit as the only other mod, and plays the real rules with no window.
set -u
case "$1" in *.jar) start=(java -jar "$1") name=jar ;; *) start=("$1") name=app ;; esac
here=$PWD kit="$2" rc=0
command -v cygpath > /dev/null && here=$(cygpath -m "$PWD") # Windows itself knows no /c/
home="$here/home of the $name"
shift 2
mkdir -p "$home/mods" seen
cp "$kit"/testkit-*.jar "$home/mods/"
for part in "$@"; do
  from=$SECONDS out="seen/$name-$part.txt"
  # An app takes no options for its Java, so they go in this way.
  JAVA_TOOL_OPTIONS="-Dspdcoop.silent=true '-Dspdcoop.home=$home' -Dspdcoop.only=$part '-Dspdcoop.saves=$home/saves-$part'" \
    "${start[@]}" --quiet --headless spdcoop.testkit.HeadlessMain > "$out" 2>&1
  code=$?
  checks=$(grep -c '^ok' "$out")
  echo "$name, $part: exit $code after $((SECONDS - from)) s, $checks checks"
  if [ $code != 0 ] || [ "$checks" = 0 ]; then rc=1; grep '^FAIL' "$out"; tail -40 "$out"; fi
done
exit $rc
