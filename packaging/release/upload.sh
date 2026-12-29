#!/bin/bash
# upload.sh <tag of a draft> <files...>
# One file at a time, and again if it hangs: GitHub sometimes takes a file and never says that it is done.
set -u
tag=$1; shift
for f in "$@"; do
  done=no
  for i in 1 2 3 4; do
    if timeout 120 gh release upload "$tag" "$f" --clobber; then done=yes; break; fi
    echo "$f did not arrive, try $i"
    sleep 5
  done
  [ $done = yes ] || exit 1
done
there=$(gh release view "$tag" --json assets --jq '[.assets[] | select(.state == "uploaded")] | length')
echo "$there of $# files are there"
[ "$there" = $# ]
