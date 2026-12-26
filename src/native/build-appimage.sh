#!/bin/sh
# Compatibility entry point; output is now in native/appimage/.
set -eu
HERE=$(CDPATH= cd -P -- "$(dirname -- "$0")" && pwd)
exec bash "$HERE/appimage/build-appimage.sh" "$@"
