# Sonoro release workflow (Picondo-style)

Build the common Sonoro application and its dependency JARs once, then produce platform-specific packages. Neither package builder rebuilds those JARs by default. No changes are made to the Sonoro DSP, UI, signing model or version number.

## Layout

```text
src/native/
  sonoro                     Linux launcher
  sonoro.bat                 Windows console/diagnostic launcher
  sonoro.c                   Windows Unicode GUI launcher source
  sonoro.rc / sonoro.ico     Windows icon resource and existing artwork
  sonoro.xcf / sonoro.png    Original artwork
  build-launcher.bat         MinGW-w64 resource/EXE builder
  sonoro.res / sonoro.exe    Generated on Windows (not checked in)
  license.txt                GPL licence
  ReleaseLibsVerifier.java   Common platform-independent release input verifier
  release-libs/
    README.md
    sonoro.jar               Generated application JAR
    log4j-api-2.25.6.jar      Generated from Gradle dependencies
    log4j-core-2.25.6.jar
    SHA256SUMS               Generated hashes of precisely the staged JARs
  appimage/
    build-appimage.sh
    uk.co.connectina.Sonoro.appdata.xml
    release-output/Sonoro/   Generated linked Linux runtime
  windows-installer/
    build-installer.bat
    sonoro.iss               Inno Setup source
    out/install/build/runtime/  Generated linked Windows runtime
    out/install/dist/        Generated installer
  build-appimage.sh          Compatibility wrapper for the old path
  build-installer.bat        Compatibility wrapper for the old path
```

The original top-level `src/native/release-output/` directory is obsolete and may be removed if it contains only an old generated runtime. The current builder uses `src/native/appimage/release-output/Sonoro/`, matching the Picondo appimage layout; do not confuse it with the shared `release-libs/` input directory.

All application launch paths (Gradle run/runSonoro, Linux launcher, Windows batch and compiled GUI launcher) explicitly enable compact object headers with `-XX:+UseCompactObjectHeaders`. This is the application JVM option, not a Gradle daemon setting. A changed native launch option requires repackaging; rebuild the Windows EXE from the updated C source.

## 1. Prepare release JARs on Linux (apollo)

Set `JAVA_HOME` to JDK 25 and `PATH_TO_FX` to the matching Linux JavaFX SDK lib directory as usual. Set the release version once using `-Pversion`:

```bash
./gradlew clean build jacocoTestReport prepareReleaseLibs -Pversion=1.0.0
cd src/native/release-libs
sha256sum -c SHA256SUMS
cd ../../..
```

The three current common JARs and `SHA256SUMS` must be transferred together to Windows. The manifest, `version.properties`, hashes, and JAR set are verified before packaging. A stale checksum, extra JAR, missing dependency, snapshot JAR, JavaFX SDK JAR, or requested version mismatch is deliberately rejected. Check `SHA256SUMS` and the verified JAR set when transferring minor releases; if only the application JAR changes, the new application JAR **and** updated SHA256SUMS must be transferred.

## 2. Build the AppImage on Linux

Prerequisites: x86_64 Linux (use your usual compatibility baseline, such as the Ubuntu 22.04 build VM), full JDK 25, matching Linux JavaFX SDK, zsync (`zsyncmake`) and AppImage's `appimagetool`. Put the trusted executable `appimagetool-x86_64.AppImage` in `src/native/appimage/` and make it executable, put `appimagetool` on PATH, or set `APPIMAGETOOL` to its absolute path. The script does not download an unpinned packaging executable.

```bash
cd src/native/appimage
./build-appimage.sh 1.0.0
```

`PATH_TO_FX` is used by default; `JAVAFX_PATH` may override it. `JAVA_HOME` selects the JDK (or the script derives it from jlink on PATH). The launcher and AppRun work from any working directory. For a direct runtime smoke test before publishing:

```bash
./release-output/Sonoro/bin/sonoro
./Sonoro-1.0.0-x86_64.AppImage
```

Outputs in `src/native/appimage/`:

- `Sonoro-1.0.0-x86_64.AppImage`
- `Sonoro-1.0.0-x86_64.AppImage.zsync`
- `Sonoro-latest-x86_64.AppImage.zsync`

The builder makes staged files readable and directories traversable by all users, without modifying source-file permissions. It runs appimagetool in a temporary packaging directory so the AppImage and zsync sidecar are generated together. If appimagetool succeeds but does not produce the sidecar, the builder invokes zsyncmake explicitly on the completed versioned AppImage. All three outputs must exist before publication.

Publish the versioned AppImage and its matching zsync first, then update the latest zsync metadata at the existing Connectina Sonoro download URL. The script does not upload any files or sign releases.

## 3. Transfer the shared JARs to Windows

Copy `src/native/release-libs/` to the equivalent Sonoro project directory on Windows. Never copy the Linux linked runtime, Linux JavaFX SDK or .so files into the Windows build. The Windows JavaFX SDK must be appropriate for Windows x86_64.

## 4. Build the native Windows launcher (standalone, if desired)

Set up x86_64 MinGW-w64 (`gcc.exe` and `windres.exe` on PATH), then:

```bat
cd src\native
build-launcher.bat
```

This creates `sonoro.res` (compiled icon resource) and `sonoro.exe` (GUI executable). The previously supplied binary and resource are intentionally not reused; they were generated from old source. The launcher uses its own installed directory and bundled `javaw.exe`, with JVM errors written to `%USERPROFILE%\.sonoro\jvm-stderr.log`. The batch launcher uses bundled `java.exe` for console diagnostics. Both handle spaces in install paths. Use `JDK_JAVA_OPTIONS` for optional JVM diagnostics on either platform.

## 5. Build the Inno Setup installer on Windows

Set `JAVA_HOME`, `PATH_TO_FX` and `INNO_HOME` as for Picondo. For example the existing Windows environment could use:

```bat
set "JAVA_HOME=C:\apps\java-25.0.5.1"
set "PATH_TO_FX=C:\apps\javafx-sdk-25.0.5.1\lib"
set "INNO_HOME=C:\Program Files\Inno Setup 7"
```

MinGW-w64 and GCC/windres must also be on PATH. Adjust paths to the actual installed toolchain; the compiler can alternatively be found as ISCC.exe on PATH.

```bat
cd src\native\windows-installer
build-installer.bat 1.0.0
```

The installer script invokes `build-launcher.bat` automatically every time to avoid stale launcher binaries. It runs jlink against the Windows JDK and JavaFX SDK, validates and copies only the same shared release JARs, adds JavaFX DLLs without overwriting JDK-provided files, includes the GPL licence, and builds the existing Sonoro installer layout:

```
out\install\dist\Sonoro-1.0.0-x86_64.exe
```

The installed folder is normally `C:\Program Files\Sonoro\runtime\` with `bin\sonoro.exe` and `bin\sonoro.bat`. The installer replaces the old runtime on upgrades; close Sonoro before upgrading. Preferences and per-user logs are outside the installed runtime.

## Optional local rebuild and version inference

Both builders infer the version from the staged JAR if omitted. The explicit version must match that JAR. If you intentionally want to rebuild the JARs locally, use an explicit numeric version and `--rebuild`:

```sh
./build-appimage.sh 1.0.0 --rebuild
```

```bat
build-installer.bat 1.0.0 --rebuild
```

Do not use --rebuild on the second host if you want identical application JAR bytes. The generated checksum file is an integrity check, not a release signature or an authentication mechanism.

## 6. Release acceptance

- Build from the same release-libs folder on both hosts, without --rebuild; compare each packaged JAR to the shared copy using the included SHA256SUMS.
- Verify launcher from an unrelated working directory and install path containing spaces; check native Windows startup, About (including WebView licence), theme, translation, audio device selection, Start/Stop, and exit.
- Verify error output and nonzero exit via the diagnostic batch launcher; test the GUI executable's early-startup error reporting by using a controlled disposable broken runtime.
- Test Linux AppImage on the intended minimum supported distribution and on apollo; confirm zsync metadata points to the exact versioned image. Test Windows clean install, upgrade from the previous release and uninstall without removing user preferences.
- Publish the matching corresponding Sonoro source and build scripts alongside the GPL binaries through your release process, and review third-party licence notices for any bundled components.

For portable automated checks without building native packages:

```sh
python3 src/native/tests/test-packaging.py
```

The tests exercise the shared verifier, Linux launch arguments and exit codes, and a mocked Linux packaging flow. A mock is not proof of an actual AppImage, Inno Setup installer or native executable.
