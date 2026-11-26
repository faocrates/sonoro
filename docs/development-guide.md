# Development and release guide

## Development
Install JDK 25 and matching platform JavaFX SDK (Main declares 25.3); set `PATH_TO_FX` to SDK lib or `-PjavafxLibPath=/path/to/lib` (default /opt/javafx/lib). Gradle 9.9.2 wrapper; Maven Central for Log4j 2.25.5 and JUnit 6.1.3. JavaFX compileOnly/testImplementation local jars; application module path and native access flags configured explicitly. No OpenJFX Gradle plugin. Use `gradlew.bat` on Windows.

```sh
./gradlew clean compileJava --warning-mode all
./gradlew run --warning-mode all
./gradlew runSonoro --warning-mode all
./gradlew test jacocoTestReport
./gradlew clean build jacocoTestReport prepareReleaseLibs -Pversion=1.0.0
```

Reports: build/test-results/test, build/reports/tests/test, build/reports/jacoco/test. No enforced coverage threshold. Release task copies sonoro.jar plus Log4j API/core into src/native/release-libs, removes obsolete JARs, excludes JavaFX and JSObject jars. Snapshot artifact version is base version-date-build; generated version.properties exposes app.version, app.date (dd-MM-yyyy), app.build (BUILD_NUMBER or 0), Main reads with fallback. Release version overrides base through -Pversion. Jar manifest includes implementation metadata.

## CI
Jenkins uses named JDK-25, PATH_TO_FX=$HOME/.sonoro/lib, branch main by default, GitHub credential ID (not secret value). SNAPSHOT/RELEASE parameters; validate numeric x.y.z release; clean build/test/coverage/release JAR staging. Archives/fingerprints JARs, reports JUnit and coverage; disables concurrent builds; retains 20 builds/10 artifacts. Does not build or upload native installers in shown pipeline.

## Linux
From repo root after staging JARs: `bash src/native/build-appimage.sh 1.0.0`. Script changes to its directory; JAVAFX_PATH default /opt/javafx/lib (distinct from Gradle PATH_TO_FX). Requires jlink, zsyncmake, appimagetool (script can download), matching native .so files, icons and launcher. jlink generates custom runtime with java.desktop/management and javafx controls/FXML/web; copy native libraries and application JARs. Launcher uses bundled Java. AppImage x86_64 includes desktop/AppStream metadata. Publish versioned `Sonoro-1.0.0-x86_64.AppImage`, its `.zsync` and `Sonoro-latest-x86_64.AppImage.zsync` together under website downloads path; latest metadata references actual versioned binary. Embedded update URL points to latest zsync. Verify update from older build and clean install.

## Windows
Set JAVA_HOME and PATH_TO_FX (SDK lib; sibling bin contains DLLs), Inno Setup 6 ISCC at configured path; ensure launcher exe, bat, ico, license and staged JARs. Run `src\\native\\build-installer.bat 1.0.0` on Windows. Script builds custom runtime, stages DLLs/JARs and generates Inno Setup script; output under src/native/output-windows/install/dist. Native launcher source and build-launcher.bat also present; rebuild if launcher changes and inspect command/classpath (known issue). Smoke test installer, startup, About, audio, charts, stop/exit and uninstall. Historical user confirmation: Linux and Windows installs worked; not re-tested here.

## Change workflow
Small fix: inspect context, write focused acceptance criteria and regression test, implement, review and update docs. Complex change: update brief/PRD/UX/architecture as relevant, break into stories, review with owner, then implement and verify. Never generate fictitious sprint progress. Preserve stable release behaviour and keep scope proportionate.
