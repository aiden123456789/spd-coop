#!/bin/bash
# Tests every mod against the real game, on a Mac. Opens no window.
exec bash "$(dirname "$0")/start.sh" test headlessCheck
