#!/bin/bash
# upload.sh <tag of a release> <files...>
# One file at a time, and again if it hangs: GitHub sometimes takes a file and never says that it is done.
set -u
tag=$1; shift
limit() { if command -v timeout > /dev/null; then timeout 120 "$@"; else perl -e 'alarm 120; exec @ARGV' "$@"; fi; } # a Mac has no timeout
for f in "$@"; do
  done=no
  for i in 1 2 3 4; do
    if limit gh release upload "$tag" "$f" --clobber; then done=yes; break; fi
    echo "$f did not arrive, try $i"
    sleep 5
  done
  [ $done = yes ] || exit 1
done
# Others may add theirs at the same time, so only these count.
there=$(gh release view "$tag" --json assets --jq '.assets[] | select(.state == "uploaded") | .name' | tr -d '\r')
for f in "$@"; do
  grep -qxF "$(basename "$f")" <<< "$there" || { echo "$f is not there"; exit 1; }
done
echo "$# files are there"
