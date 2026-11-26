#!/bin/bash
set -e

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

# Configuration
APP_NAME="Sonoro"
VERSION=${1:-"1.0.0"}
ARCH="x86_64"
RELEASE_DIR="release-output/Sonoro"
LIB_DIR="$SCRIPT_DIR/release-libs"
IMAGE_DIR="$SCRIPT_DIR/../main/resources/image"
APPDIR="${APP_NAME}.AppDir"
APPIMAGE_FILE="${APP_NAME}-${VERSION}-${ARCH}.AppImage"
UPDATE_URL="https://www.connectina.co.uk/sonoro/downloads/Sonoro-latest-${ARCH}.AppImage.zsync"
UPDATE_INFORMATION="zsync|${UPDATE_URL}"
LATEST_ZSYNC_FILE="${APP_NAME}-latest-${ARCH}.AppImage.zsync"
export JAVAFX_PATH="${JAVAFX_PATH:-/opt/javafx/lib}"

shopt -s nullglob
APP_JARS=("$LIB_DIR/"*.jar)
for required in "$LIB_DIR/sonoro.jar" "$LIB_DIR/"log4j-api-*.jar "$LIB_DIR/"log4j-core-*.jar; do
    test -s "$required" || { echo "Missing JAR: $required"; exit 1; }
done
compgen -G "$LIB_DIR/log4j-api-*.jar" >/dev/null || exit 1
compgen -G "$LIB_DIR/log4j-core-*.jar" >/dev/null || exit 1
FX_LIBS=(libglass.so libprism_sw.so libprism_es2.so libprism_common.so libjavafx_font.so libjavafx_iio.so libjfxwebkit.so libjfxmedia.so)

# Validate prerequisites
for cmd in jlink zsyncmake; do
    if ! command -v "$cmd" >/dev/null 2>&1; then
        echo "Error: $cmd not found."
        exit 1
    fi
done
for file in "${APP_JARS[@]}"; do
    if [ ! -s "$file" ]; then
        echo "Error: Missing application JAR: $file"
        exit 1
    fi
done
for file in javafx.graphics.jar "${FX_LIBS[@]}"; do
    if [ ! -s "$JAVAFX_PATH/$file" ]; then
        echo "Error: Missing JavaFX file: $JAVAFX_PATH/$file"
        exit 1
    fi
done
for file in "$SCRIPT_DIR/sonoro" "$IMAGE_DIR/sonoro-256.png" "$IMAGE_DIR/sonoro-128.png"; do
    if [ ! -s "$file" ]; then
        echo "Error: Missing file: $file"
        exit 1
    fi
done

echo "Creating custom runtime..."
rm -rf "$RELEASE_DIR"
jlink \
  --module-path "$JAVAFX_PATH" \
  --add-modules java.base,java.desktop,java.management,javafx.controls,javafx.fxml,javafx.web \
  --output "$RELEASE_DIR" \
  --compress zip-6 \
  --strip-debug \
  --no-header-files \
  --no-man-pages

echo "Copying application JARs..."
for file in "${APP_JARS[@]}"; do
    cp "$file" "$RELEASE_DIR/lib/"
done

echo "Copying JavaFX native libraries..."
cp -aL "$JAVAFX_PATH/"*.so "$RELEASE_DIR/lib/"
for file in "${FX_LIBS[@]}"; do
    test -s "$RELEASE_DIR/lib/$file"
done

cp "$SCRIPT_DIR/sonoro" "$RELEASE_DIR/bin/"
chmod 755 "$RELEASE_DIR/bin/sonoro"
cp "$IMAGE_DIR/sonoro-256.png" "$IMAGE_DIR/sonoro-128.png" "$RELEASE_DIR/bin/"

echo "Testing custom Java runtime..."
"$RELEASE_DIR/bin/java" -version

echo "========================================"
echo "Building ${APP_NAME} AppImage v${VERSION}"
echo "========================================"

# Clean previous builds
echo "Cleaning previous builds..."
rm -rf "$APPDIR"
rm -f "$APPIMAGE_FILE" "${APPIMAGE_FILE}.zsync" "$LATEST_ZSYNC_FILE"

# Download appimagetool if needed
APPIMAGETOOL="appimagetool-${ARCH}.AppImage"
if [ ! -f "$APPIMAGETOOL" ]; then
    echo "Downloading appimagetool..."
    wget -q "https://github.com/AppImage/AppImageKit/releases/download/continuous/${APPIMAGETOOL}"
fi
chmod +x "$APPIMAGETOOL"

# Create AppDir and copy the complete runtime
mkdir -p "$APPDIR"
cp -a "$RELEASE_DIR/." "$APPDIR/"

# Desktop integration
cat > "$APPDIR/uk.co.connectina.Sonoro.desktop" << EOF
[Desktop Entry]
Type=Application
Name=Sonoro
X-AppImage-Version=${VERSION}
GenericName=Audio SNR Meter
Comment=Audio SNR Meter Application
Exec=sonoro
Icon=uk.co.connectina.Sonoro
Categories=Utility;
Terminal=false
Keywords=ham;radio;amateur;snr;signal-to-noise-ratio;
StartupWMClass=uk.co.connectina.sonoro.Main
EOF

mkdir -p "$APPDIR/usr/share/applications" \
         "$APPDIR/usr/share/metainfo" \
         "$APPDIR/usr/share/icons/hicolor/256x256/apps" \
         "$APPDIR/usr/share/icons/hicolor/128x128/apps" \
         "$APPDIR/usr/share/icons/hicolor/scalable/apps"

cp "$IMAGE_DIR/sonoro-256.png" "$APPDIR/uk.co.connectina.Sonoro.png"
cp "$IMAGE_DIR/sonoro-256.png" "$APPDIR/.DirIcon"
cp "$IMAGE_DIR/sonoro-256.png" "$APPDIR/usr/share/icons/hicolor/256x256/apps/uk.co.connectina.Sonoro.png"
cp "$IMAGE_DIR/sonoro-128.png" "$APPDIR/usr/share/icons/hicolor/128x128/apps/uk.co.connectina.Sonoro.png"
cp "$APPDIR/uk.co.connectina.Sonoro.desktop" "$APPDIR/usr/share/applications/"

if [ -f "uk.co.connectina.Sonoro.appdata.xml" ]; then
    cp uk.co.connectina.Sonoro.appdata.xml "$APPDIR/usr/share/metainfo/"
else
    echo "Note: uk.co.connectina.Sonoro.appdata.xml not found (optional)"
fi

# Create AppRun
cat > "$APPDIR/AppRun" << 'APPRUN'
#!/bin/bash
SELF=$(readlink -f "$0")
HERE=${SELF%/*}
export JAVA_HOME="$HERE"
export PATH="$HERE/bin:$PATH"
export LD_LIBRARY_PATH="$HERE/lib:$HERE/bin:$HERE/lib/server${LD_LIBRARY_PATH:+:$LD_LIBRARY_PATH}"
exec "$HERE/bin/sonoro" "$@"
APPRUN
chmod +x "$APPDIR/AppRun"

# Build AppImage
echo "Building AppImage..."
ARCH="$ARCH" "./$APPIMAGETOOL" \
    --updateinformation "$UPDATE_INFORMATION" \
    "$APPDIR" "$APPIMAGE_FILE"

if [ ! -s "${APPIMAGE_FILE}.zsync" ]; then
    echo "Error: AppImage update metadata was not generated!"
    exit 1
fi
cp "${APPIMAGE_FILE}.zsync" "$LATEST_ZSYNC_FILE"

# Cleanup
rm -rf "$APPDIR"
echo ""
echo "========================================"
echo "✓ AppImage Build Complete!"
echo "========================================"
echo "File: ${APPIMAGE_FILE}"
ls -lh "$APPIMAGE_FILE" "${APPIMAGE_FILE}.zsync" "$LATEST_ZSYNC_FILE"
echo ""
echo "To test: ./${APPIMAGE_FILE}"
echo "To distribute: Upload ${APPIMAGE_FILE} first, then ${LATEST_ZSYNC_FILE}"
echo "Update information: ${UPDATE_INFORMATION}"
echo "========================================"

