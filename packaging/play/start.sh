#!/bin/bash
# For a Mac. Gets what the game needs (first run only), then starts it with the mods.
# Everything is kept inside this folder. Delete the folder and it is all gone.
root="$(cd "$(dirname "$0")" && pwd)"
source="$root/source"
get="$root/downloads"
[ $# -gt 0 ] || set -- runGame

fail() { printf '\n%s\n' "$1"; exit 1; }

[ "$(uname -s)" = Darwin ] || fail "This is for a Mac. On Windows, double-click PLAY.bat."
[ -f "$source/gradlew" ] || fail "Some files are missing. Extract the whole zip first, then run this again."
mkdir -p "$get" || fail "Cannot write to this folder. Move it to your Documents or Desktop and try again."

sha() { shasum -a 256 "$1" | cut -d ' ' -f 1; }

# what, address, file, SHA-256
get_checked() {
	[ -f "$3" ] && [ "$(sha "$3")" = "$4" ] && return
	echo "Downloading $1 ..."
	curl -L --fail --progress-bar -o "$3" "$2" || fail "Could not download $1. Check your internet connection and try again."
	local is; is="$(sha "$3")"
	if [ "$is" != "$4" ]; then
		rm -f "$3"
		fail "The download of $1 is damaged or has changed (SHA-256 $is). Nothing was run."
	fi
}

game="$get/ShatteredPD-v4.0.4-Java.jar"
get_checked "Shattered Pixel Dungeon 4.0.4" "https://github.com/00-Evan/shattered-pixel-dungeon/releases/download/v4.0.4/ShatteredPD-v4.0.4-Java.jar" "$game" 1e98d7d7b15034c1853f83a177bb92fb2244810686fbfb259cc2f1197e0a8d7f

# Asked this way because an Apple Silicon Mac can call itself an Intel one, when Terminal runs in Rosetta.
if [ "$(sysctl -n hw.optional.arm64 2>/dev/null)" = 1 ]; then
	arch=aarch64; sum=2a88ccb044a8fb00957be93245da6357c11b55717511509d147cbcc5d93b2109
else
	arch=x64; sum=63a1469b52a8063a9f70e539f815093f3a33ef71e6f901b5f43545dbe4e72858
fi
jdk="$get/jdk-mac-$arch"
java_home() { for d in "$jdk"/*/Contents/Home; do [ -x "$d/bin/javac" ] && echo "$d" && return; done; }
if [ -z "$(java_home)" ]; then
	tgz="$get/jdk17-mac-$arch.tar.gz"
	get_checked "Java 17 (about 180 MB)" "https://github.com/adoptium/temurin17-binaries/releases/download/jdk-17.0.21.1%2B2/OpenJDK17U-jdk_${arch}_mac_hotspot_17.0.21.1_2.tar.gz" "$tgz" "$sum"
	echo "Unpacking Java ..."
	mkdir -p "$jdk" && tar -xzf "$tgz" -C "$jdk" || fail "Could not unpack Java."
	rm -f "$tgz"
fi
JAVA_HOME="$(java_home)"
[ -n "$JAVA_HOME" ] || fail "Java was unpacked, but is not where it should be. Delete the folder $jdk and try again."
export JAVA_HOME SPD_GAME_JAR="$game"

log="$root/log-$1.txt"
echo "Building the mods and running $*. The first time takes a few minutes ..."
cd "$source" || exit 1
sh ./gradlew "$@" --no-daemon --console=plain 2>&1 | tee "$log"
code=${PIPESTATUS[0]}
if [ "$code" -ne 0 ]; then printf '\nSomething went wrong. Send Claude this file: %s\n' "$log"
elif [ "$1" != runGame ]; then printf '\nAll checks passed.\n'
fi
exit "$code"
