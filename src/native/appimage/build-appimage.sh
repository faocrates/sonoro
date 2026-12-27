#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
NATIVE_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
PROJECT_ROOT="$(cd "$NATIVE_DIR/../.." && pwd)"
LIB_DIR="$NATIVE_DIR/release-libs"
IMAGE_DIR="$PROJECT_ROOT/src/main/resources/image/icon"
cd "$SCRIPT_DIR"

die() { printf 'Error: %s\n' "$*" >&2; exit 1; }
usage() { echo "Usage: $0 [x.y.z] [--rebuild]"; }

VERSION=""
REBUILD=0
for arg in "$@"; do
    case "$arg" in
        --rebuild) REBUILD=1 ;;
        --help|-h) usage; exit 0 ;;
        -*) die "Unknown option: $arg" ;;
        *) [[ -z "$VERSION" && "$arg" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || { usage; exit 1; }; VERSION="$arg" ;;
    esac
done
[[ "$REBUILD" == 0 || -n "$VERSION" ]] || die "--rebuild requires an explicit release version."

[[ "$(uname -s)" == Linux && "$(uname -m)" == x86_64 ]] || die "Build this x86_64 AppImage on x86_64 Linux."
if [[ -z "${JAVA_HOME:-}" ]]; then
    JLINK_PATH="$(command -v jlink)" || die "Set JAVA_HOME to your Linux JDK 25."
    JAVA_HOME="$(dirname "$(dirname "$(readlink -f "$JLINK_PATH")")")"
fi
export JAVA_HOME
JAVA="$JAVA_HOME/bin/java"
JLINK="$JAVA_HOME/bin/jlink"
[[ -x "$JAVA" && -x "$JLINK" && -d "$JAVA_HOME/jmods" ]] || die "JAVA_HOME must reference a full JDK 25."
grep -Eq '^JAVA_VERSION="25([.+"]|$)' "$JAVA_HOME/release" || die "Sonoro requires JDK 25."
export JAVAFX_PATH="${JAVAFX_PATH:-${PATH_TO_FX:-/opt/javafx/lib}}"
export PATH_TO_FX="$JAVAFX_PATH"

if [[ "$REBUILD" == 1 ]]; then
    echo "Preparing shared release libraries for $VERSION..."
    (cd "$PROJECT_ROOT" && bash ./gradlew prepareReleaseLibs "-Pversion=$VERSION")
else
    echo "Using existing shared release libraries without rebuilding: $LIB_DIR"
fi

VERSION="$("$JAVA" "$NATIVE_DIR/ReleaseLibsVerifier.java" "$LIB_DIR" "$VERSION")"
echo "Validated Sonoro $VERSION and all shared library checksums."

# JavaFX SDK JARs go into jlink, not the shared application classpath.
for file in javafx.base.jar javafx.graphics.jar javafx.controls.jar javafx.fxml.jar javafx.web.jar javafx.media.jar \
    libglass.so libprism_sw.so libprism_es2.so libprism_common.so libjavafx_font.so libjavafx_iio.so libjfxwebkit.so libjfxmedia.so; do
    [[ -s "$JAVAFX_PATH/$file" ]] || die "Missing JavaFX SDK file: $JAVAFX_PATH/$file"
done
for file in "$NATIVE_DIR/sonoro" "$NATIVE_DIR/license.txt" "$IMAGE_DIR/sonoro-256.png" "$IMAGE_DIR/sonoro-128.png" \
    "$SCRIPT_DIR/uk.co.connectina.Sonoro.appdata.xml"; do
    [[ -s "$file" ]] || die "Missing $file"
done
ZSYNCMAKE="$(command -v zsyncmake)" || die "Install zsync (zsyncmake) before building."
ZSYNCMAKE="$(readlink -f -- "$ZSYNCMAKE")"

# Use an explicitly selected or previously downloaded release tool; avoid unpinned tool downloads.
if [[ -n "${APPIMAGETOOL:-}" ]]; then
    APPIMAGETOOL="$(command -v "$APPIMAGETOOL")" || die "APPIMAGETOOL is not executable."
elif [[ -x "$SCRIPT_DIR/appimagetool-x86_64.AppImage" ]]; then
    APPIMAGETOOL="$SCRIPT_DIR/appimagetool-x86_64.AppImage"
else
    APPIMAGETOOL="$(command -v appimagetool)" || die "Install appimagetool or place appimagetool-x86_64.AppImage in $SCRIPT_DIR (chmod +x)."
fi
# The packaging tool is invoked from a different working directory below.
APPIMAGETOOL="$(readlink -f -- "$APPIMAGETOOL")"
[[ -x "$APPIMAGETOOL" ]] || die "APPIMAGETOOL is not executable."

APP_NAME="Sonoro"
ARCH="x86_64"
RELEASE_DIR="$SCRIPT_DIR/release-output/Sonoro"
APPDIR="$SCRIPT_DIR/Sonoro.AppDir"
APPIMAGE_FILE="${APP_NAME}-${VERSION}-${ARCH}.AppImage"
LATEST_ZSYNC_FILE="${APP_NAME}-latest-${ARCH}.AppImage.zsync"
UPDATE_INFORMATION="zsync|https://www.connectina.co.uk/sonoro/downloads/$LATEST_ZSYNC_FILE"

echo "Creating Sonoro $VERSION Linux runtime..."
rm -rf -- "$RELEASE_DIR" "$APPDIR"
mkdir -p "$(dirname "$RELEASE_DIR")"
"$JLINK" \
    --module-path "$JAVA_HOME/jmods:$JAVAFX_PATH" \
    --add-modules java.base,java.desktop,java.management,java.xml,javafx.controls,javafx.fxml,javafx.web,javafx.media \
    --ignore-signing-information \
    --output "$RELEASE_DIR" \
    --compress zip-6 --strip-debug --no-header-files --no-man-pages

# Preserve all release JARs exactly; do not copy JavaFX SDK JARs.
for jar in "$LIB_DIR/"*.jar; do
    cp -- "$jar" "$RELEASE_DIR/lib/"
    cmp -s "$jar" "$RELEASE_DIR/lib/${jar##*/}" || die "Staged JAR mismatch: ${jar##*/}"
done
cp -- "$LIB_DIR/SHA256SUMS" "$RELEASE_DIR/lib/"
cp -aL -- "$JAVAFX_PATH/"*.so "$RELEASE_DIR/lib/"
cp -- "$NATIVE_DIR/sonoro" "$RELEASE_DIR/bin/sonoro"
chmod 755 "$RELEASE_DIR/bin/sonoro"
cp -- "$IMAGE_DIR/sonoro-256.png" "$IMAGE_DIR/sonoro-128.png" "$RELEASE_DIR/bin/"
cp -- "$NATIVE_DIR/license.txt" "$RELEASE_DIR/LICENSE.txt"
cp -- "$PROJECT_ROOT/README.md" "$RELEASE_DIR/README.md"
if [[ -d "$(dirname "$JAVAFX_PATH")/legal" ]]; then
    mkdir -p "$RELEASE_DIR/legal/javafx-sdk"
    cp -a -- "$(dirname "$JAVAFX_PATH")/legal/." "$RELEASE_DIR/legal/javafx-sdk/"
fi

# Source files can have restrictive modes; only change the staged runtime.
chmod -R a+rX -- "$RELEASE_DIR"

echo "Checking linked runtime..."
"$RELEASE_DIR/bin/java" -version
for module in java.desktop javafx.graphics javafx.web javafx.media; do
    "$RELEASE_DIR/bin/java" --describe-module "$module" >/dev/null
done

echo "Creating AppDir..."
mkdir -p "$APPDIR"
cp -a "$RELEASE_DIR/." "$APPDIR/"
for jar in "$LIB_DIR/"*.jar; do
    cmp -s "$jar" "$APPDIR/lib/${jar##*/}" || die "AppDir JAR mismatch: ${jar##*/}"
done
cat > "$APPDIR/uk.co.connectina.Sonoro.desktop" << DESKTOP
[Desktop Entry]
Type=Application
Name=Sonoro
X-AppImage-Version=${VERSION}
GenericName=Audio SNR Meter
Comment=Audio Signal-to-Noise Ratio Meter
Exec=sonoro
Icon=uk.co.connectina.Sonoro
Categories=Utility;
Terminal=false
Keywords=ham;radio;amateur;snr;signal-to-noise-ratio;
StartupWMClass=uk.co.connectina.sonoro.Main
DESKTOP
mkdir -p "$APPDIR/usr/share/applications" "$APPDIR/usr/share/metainfo" \
    "$APPDIR/usr/share/icons/hicolor/256x256/apps" "$APPDIR/usr/share/icons/hicolor/128x128/apps"
cp -- "$IMAGE_DIR/sonoro-256.png" "$APPDIR/uk.co.connectina.Sonoro.png"
cp -- "$IMAGE_DIR/sonoro-256.png" "$APPDIR/.DirIcon"
cp -- "$IMAGE_DIR/sonoro-256.png" "$APPDIR/usr/share/icons/hicolor/256x256/apps/uk.co.connectina.Sonoro.png"
cp -- "$IMAGE_DIR/sonoro-128.png" "$APPDIR/usr/share/icons/hicolor/128x128/apps/uk.co.connectina.Sonoro.png"
cp -- "$APPDIR/uk.co.connectina.Sonoro.desktop" "$APPDIR/usr/share/applications/"
cp -- "$SCRIPT_DIR/uk.co.connectina.Sonoro.appdata.xml" "$APPDIR/usr/share/metainfo/"

cat > "$APPDIR/AppRun" <<'APPRUN'
#!/bin/sh
set -eu
SELF=$(readlink -f -- "$0")
HERE=$(dirname -- "$SELF")
exec "$HERE/bin/sonoro" "$@"
APPRUN
chmod 755 "$APPDIR/AppRun"
# All packaged files must be readable and directories traversable by other users.
chmod -R a+rX -- "$APPDIR"

# Build under a temporary directory with the final basename (including zsync target).
# Publish local output only after all files were created successfully.
PACKAGE_DIR="$(mktemp -d "$SCRIPT_DIR/.sonoro-package.XXXXXX")"
trap 'rm -rf -- "$PACKAGE_DIR"' EXIT
echo "Building Sonoro AppImage..."
(
    # Some tool builds write the zsync file relative to their working directory.
    # Keep both outputs together regardless of the tool's output-path handling.
    cd "$PACKAGE_DIR"
    ARCH="$ARCH" "$APPIMAGETOOL" --updateinformation "$UPDATE_INFORMATION" "$APPDIR" "$APPIMAGE_FILE"
    [[ -s "$APPIMAGE_FILE" ]] || die "AppImage was not created."
    if [[ ! -s "$APPIMAGE_FILE.zsync" ]]; then
        echo "Generating missing AppImage update metadata with zsyncmake..."
        "$ZSYNCMAKE" -u "$APPIMAGE_FILE" -o "$APPIMAGE_FILE.zsync" "$APPIMAGE_FILE"
    fi
    [[ -s "$APPIMAGE_FILE.zsync" ]] || die "AppImage update metadata was not generated."
)
chmod 755 "$PACKAGE_DIR/$APPIMAGE_FILE"
chmod 644 "$PACKAGE_DIR/$APPIMAGE_FILE.zsync"
cp -- "$PACKAGE_DIR/$APPIMAGE_FILE.zsync" "$PACKAGE_DIR/$LATEST_ZSYNC_FILE"
mv -- "$PACKAGE_DIR/$APPIMAGE_FILE" "$PACKAGE_DIR/$APPIMAGE_FILE.zsync" "$SCRIPT_DIR/"
mv -- "$PACKAGE_DIR/$LATEST_ZSYNC_FILE" "$SCRIPT_DIR/"
rm -rf -- "$APPDIR"

echo "AppImage build complete."
ls -lh "$APPIMAGE_FILE" "$APPIMAGE_FILE.zsync" "$LATEST_ZSYNC_FILE"
echo "To test: ./$APPIMAGE_FILE"
echo "Publish the versioned binary and its zsync first; then update $LATEST_ZSYNC_FILE."
