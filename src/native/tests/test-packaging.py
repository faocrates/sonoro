#!/usr/bin/env python3
"""Headless packaging regression tests; real JDK/JavaFX/AppImage/Windows builds are separate."""
import hashlib
import os
import platform
from pathlib import Path
import shutil
import subprocess
import tempfile
import unittest
import zipfile

NATIVE = Path(__file__).resolve().parents[1]
JAVA = shutil.which("java")


def write_executable(path, content):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(content, encoding="utf-8")
    path.chmod(0o755)


def write_release(path, version="1.0.0", app_version=None):
    path.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(path / "sonoro.jar", "w") as jar:
        jar.writestr("META-INF/MANIFEST.MF",
                     f"Manifest-Version: 1.0\r\nImplementation-Version: {version}\r\n"
                     "Main-Class: uk.co.connectina.sonoro.Main\r\n\r\n")
        jar.writestr("version.properties", f"app.version={app_version or version}\n")
    for name in ("log4j-api-2.25.5.jar", "log4j-core-2.25.5.jar"):
        with zipfile.ZipFile(path / name, "w") as jar:
            jar.writestr("fixture.txt", name)
    write_checksums(path)


def write_checksums(path):
    (path / "SHA256SUMS").write_text(
        "".join(f"{hashlib.sha256(jar.read_bytes()).hexdigest()}  {jar.name}\n"
                for jar in sorted(path.glob("*.jar"))), encoding="utf-8")


@unittest.skipUnless(JAVA, "Java with source-file launcher is required")
class ReleaseLibsTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory(prefix="sonoro release ")
        self.addCleanup(self.temp.cleanup)
        self.libs = Path(self.temp.name) / "release-libs"
        write_release(self.libs)

    def verify(self, *args):
        return subprocess.run([JAVA, str(NATIVE / "ReleaseLibsVerifier.java"), str(self.libs), *args],
                              capture_output=True, text=True)

    def test_release_version_inferred_or_explicit(self):
        for args in ((), ("1.0.0",)):
            result = self.verify(*args)
            self.assertEqual(0, result.returncode, result.stderr)
            self.assertEqual("1.0.0", result.stdout.strip())

    def test_wrong_version_rejected(self):
        self.assertIn("does not match", self.verify("9.9.9").stderr)

    def test_snapshot_rejected(self):
        write_release(self.libs, "1.0.0-20261226-0", "1.0.0")
        self.assertIn("not a release build", self.verify().stderr)

    def test_inconsistent_embedded_version_rejected(self):
        write_release(self.libs, "1.0.0", "1.0.1")
        self.assertIn("inconsistent app.version", self.verify().stderr)

    def test_modified_jar_rejected(self):
        (self.libs / "sonoro.jar").write_bytes(b"corrupt")
        self.assertIn("SHA-256 mismatch", self.verify().stderr)

    def test_missing_or_extra_jar_rejected(self):
        jar = self.libs / "log4j-api-2.25.5.jar"
        jar.unlink()
        self.assertIn("JAR set differs", self.verify().stderr)
        write_release(self.libs)
        (self.libs / "old.jar").write_bytes(b"old")
        self.assertIn("JAR set differs", self.verify().stderr)

    def test_javafx_jar_rejected_even_if_checksummed(self):
        (self.libs / "javafx.web.jar").write_bytes(b"platform")
        write_checksums(self.libs)
        self.assertIn("platform-specific", self.verify().stderr)

    def test_missing_checksum_file_rejected(self):
        (self.libs / "SHA256SUMS").unlink()
        result = self.verify()
        self.assertNotEqual(0, result.returncode)
        self.assertIn("SHA256SUMS", result.stderr)


@unittest.skipUnless(platform.system() == "Linux", "Linux launcher test")
class LinuxLauncherTests(unittest.TestCase):
    def test_space_paths_symlink_arguments_and_exit_code(self):
        with tempfile.TemporaryDirectory(prefix="sonoro runtime ") as temp:
            home = Path(temp) / "runtime with spaces"
            (home / "lib").mkdir(parents=True)
            (home / "lib" / "sonoro.jar").touch()
            (home / "bin").mkdir()
            launcher = home / "bin" / "sonoro"
            shutil.copy2(NATIVE / "sonoro", launcher)
            write_executable(home / "bin" / "java", """#!/bin/sh
printf '%s\\n' "$JAVA_HOME" "$LD_LIBRARY_PATH" "$@"
exit 17
""")
            link = Path(temp) / "sonoro-link"
            link.symlink_to(launcher)
            result = subprocess.run([str(link), "two words", "literal*"], cwd="/",
                                    capture_output=True, text=True)
            self.assertEqual(17, result.returncode, result.stderr)
            lines = result.stdout.splitlines()
            self.assertEqual(str(home), lines[0])
            self.assertTrue(lines[1].startswith(str(home / "lib") + ":"))
            self.assertIn(str(home / "lib") + "/*", lines)
            self.assertIn("uk.co.connectina.sonoro.Main", lines)
            self.assertEqual(["two words", "literal*"], lines[-2:])
            (home / "bin" / "java").unlink()
            self.assertNotEqual(0, subprocess.run([str(link)], capture_output=True).returncode)


@unittest.skipUnless(JAVA and platform.system() == "Linux" and platform.machine() == "x86_64",
                     "Linux x86_64 and Java required")
class AppImageScriptTests(unittest.TestCase):
    def test_mock_packaging_preserves_verified_jars_and_metadata(self):
        # Exercise the actual script against a fixture in an isolated project;
        # fake jlink and appimagetool deliberately do NOT create a real package.
        with tempfile.TemporaryDirectory(prefix="sonoro packaging ") as temp:
            root = Path(temp) / "project with spaces"
            native = root / "src" / "native"
            appimage = native / "appimage"
            icons = root / "src" / "main" / "resources" / "image" / "icon"
            icons.mkdir(parents=True)
            appimage.mkdir(parents=True)
            for name in ("sonoro", "ReleaseLibsVerifier.java", "license.txt"):
                shutil.copy2(NATIVE / name, native / name)
            for name in ("build-appimage.sh", "uk.co.connectina.Sonoro.appdata.xml"):
                shutil.copy2(NATIVE / "appimage" / name, appimage / name)
            for name in ("sonoro-128.png", "sonoro-256.png"):
                shutil.copy2(NATIVE.parent / "main" / "resources" / "image" / "icon" / name, icons / name)
            (root / "README.md").write_text("Test fixture")
            (root / "README.md").chmod(0o600)
            libs = native / "release-libs"
            write_release(libs)

            jdk = Path(temp) / "mock jdk"
            (jdk / "jmods").mkdir(parents=True)
            (jdk / "release").write_text('JAVA_VERSION="25.0.5"\n')
            # Invoke real Java only for the source-file verifier.
            write_executable(jdk / "bin" / "java", '''#!/bin/sh
exec "$REAL_JAVA" "$@"
''')
            write_executable(jdk / "bin" / "jlink", '''#!/bin/sh
set -eu
while [ "$#" -gt 0 ]; do
    case "$1" in
        --output) dest=$2; shift ;;
    esac
    shift
done
mkdir -p "$dest/bin" "$dest/lib"
# Simulate the linked runtime's java.exe/Java command for module/version checks.
printf '#!/bin/sh\\nexit 0\\n' > "$dest/bin/java"
chmod +x "$dest/bin/java"
''')
            fx = Path(temp) / "javafx lib"
            fx.mkdir()
            for name in ("javafx.base.jar", "javafx.graphics.jar", "javafx.controls.jar",
                         "javafx.fxml.jar", "javafx.web.jar", "javafx.media.jar", "libglass.so",
                         "libprism_sw.so", "libprism_es2.so", "libprism_common.so", "libjavafx_font.so",
                         "libjavafx_iio.so", "libjfxwebkit.so", "libjfxmedia.so"):
                (fx / name).write_bytes(b"mock JavaFX")
            tools = Path(temp) / "mock tools"
            write_executable(tools / "zsyncmake", '''#!/bin/sh
set -eu
[ "$1" = -u ]
[ "$3" = -o ]
[ "$2" = "$5" ]
test -s "$5"
printf 'Filename: %s\\nURL: %s\\nFallback: yes\\n' "$5" "$2" > "$4"
''')
            write_executable(tools / "appimagetool", '''#!/bin/sh
set -eu
[ "$1" = --updateinformation ]
[ "$2" = "zsync|https://www.connectina.co.uk/sonoro/downloads/Sonoro-latest-x86_64.AppImage.zsync" ]
shift 2
test -x "$1/AppRun"
test -x "$1/bin/sonoro"
test -s "$1/LICENSE.txt"
[ "$(stat -c %a "$1/README.md")" = 644 ]
test -s "$1/lib/SHA256SUMS"
test -s "$1/uk.co.connectina.Sonoro.png"
test ! -e "$1/lib/javafx.web.jar"
printf 'mock AppImage' > "$2"
if [ "${MOCK_SKIP_ZSYNC:-0}" = 0 ]; then
    # Simulate a tool that writes its sidecar in the current working directory.
    printf 'Filename: %s\\n' "${2##*/}" > "${2##*/}.zsync"
fi
''')
            env = dict(os.environ, JAVA_HOME=str(jdk), PATH_TO_FX=str(fx),
                       JAVAFX_PATH=str(fx), REAL_JAVA=JAVA, APPIMAGETOOL=os.path.relpath(tools / "appimagetool", appimage),
                       PATH=str(tools) + os.pathsep + os.environ["PATH"])
            script = appimage / "build-appimage.sh"
            result = subprocess.run(["bash", str(script)], cwd="/", env=env, text=True, capture_output=True)
            self.assertEqual(0, result.returncode, result.stdout + result.stderr)
            runtime = appimage / "release-output" / "Sonoro"
            for jar in libs.glob("*.jar"):
                self.assertEqual(jar.read_bytes(), (runtime / "lib" / jar.name).read_bytes())
            self.assertTrue((appimage / "Sonoro-1.0.0-x86_64.AppImage").exists())
            self.assertEqual((appimage / "Sonoro-1.0.0-x86_64.AppImage.zsync").read_bytes(),
                             (appimage / "Sonoro-latest-x86_64.AppImage.zsync").read_bytes())
            self.assertFalse((appimage / "Sonoro.AppDir").exists())
            self.assertEqual(0o600, (root / "README.md").stat().st_mode & 0o777)
            self.assertEqual(0o644, (runtime / "README.md").stat().st_mode & 0o777)
            # A successful packager that does not produce its own sidecar should
            # also succeed, using explicit zsyncmake and the versioned filename.
            result = subprocess.run(["bash", str(script)], cwd="/", env=dict(env, MOCK_SKIP_ZSYNC="1"),
                                    text=True, capture_output=True)
            self.assertEqual(0, result.returncode, result.stdout + result.stderr)
            metadata = (appimage / "Sonoro-1.0.0-x86_64.AppImage.zsync").read_text()
            self.assertIn("URL: Sonoro-1.0.0-x86_64.AppImage", metadata)
            self.assertIn("Fallback: yes", metadata)
            self.assertEqual(metadata, (appimage / "Sonoro-latest-x86_64.AppImage.zsync").read_text())
            self.assertFalse(list(appimage.glob(".sonoro-package.*")))
            # Reject the wrong version before replacing the successful output or runtime.
            result = subprocess.run(["bash", str(script), "9.9.9"], cwd="/", env=env, capture_output=True)
            self.assertNotEqual(0, result.returncode)
            self.assertTrue((appimage / "Sonoro-1.0.0-x86_64.AppImage").exists())


if __name__ == "__main__":
    unittest.main(verbosity=2)
