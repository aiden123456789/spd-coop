#!/bin/bash
# apps.sh <the new jar> <tag of the release that is out> <folder>
# Puts the apps of that release into the folder, and prints which have to be built, as a matrix for GitHub.
# An app updates itself from the jar, so it is good for as long as the launcher's own code is the same ("Launcher" in the jar, see build.gradle).
# One with older code stays until the new one is there. One that could not update itself any more, or of another version, does not.
set -u
jar=$1 tag=$2 to=$3
mkdir -p "$to"
says() { unzip -p "$1" META-INF/MANIFEST.MF | tr -d '\r' | sed -n "s/^$2: //p"; }
inner() { unzip -p "$1" "$(unzip -Z1 "$1" | grep 'app/spd-coop-.*-Java\.jar$')"; }
launcher=$(says "$jar" Launcher) shell=$(says "$jar" Shell)
[ -n "$launcher" ] && [ -n "$shell" ] || { echo "$jar does not say which launcher it has" >&2; exit 1; }
old=$(mktemp -d)
build=
while IFS='|' read -r end name os; do
  zip=$(basename "$jar" Java.jar)$end
  if gh release download "$tag" --pattern "$zip" --dir "$old" >&2 && inner "$old/$zip" > "$old/$end.jar" && [ "$(says "$old/$end.jar" Shell)" = "$shell" ]; then
    mv "$old/$zip" "$to/"
    [ "$(says "$old/$end.jar" Launcher)" = "$launcher" ] && { echo "$name: the same launcher, so the app stays" >&2; continue; }
  fi
  echo "$name: a new app is needed" >&2
  build="$build${build:+,}{\"name\":\"$name\",\"os\":\"$os\"}"
done <<'LIST'
Windows.zip|Windows|windows-2025
Linux.zip|Linux|ubuntu-24.04
macOS-Apple.zip|Apple Mac|macos-26
LIST
echo "[$build]"
