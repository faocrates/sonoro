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

Reports: build/test-results/test, build/reports/tests/test, build/reports/jacoco/test. No enforced coverage threshold. Release task copies sonoro.jar plus Log4j API/core into src/native/release-libs, removes obsolete JARs, excludes JavaFX and JSObject jars and creates SHA256SUMS covering precisely the staged JARs. Both native packagers verify those bytes and the embedded release version using the same Java source-file helper. Snapshot artifact version is base version-date-build; generated version.properties exposes app.version, app.date (dd-MM-yyyy), app.build (BUILD_NUMBER or 0), Main reads with fallback. Release version overrides base through -Pversion. Jar manifest includes implementation metadata.

## CI
Jenkins uses named JDK-25, PATH_TO_FX=$HOME/.sonoro/lib, branch main by default, GitHub credential ID (not secret value). SNAPSHOT/RELEASE parameters; validate numeric x.y.z release; clean build/test/coverage/release JAR staging. Archives/fingerprints JARs and SHA256SUMS, reports JUnit and coverage; disables concurrent builds; retains 20 builds/10 artifacts. Does not build or upload native installers in shown pipeline.

## Native release (Linux + Windows)

See the [Picondo-style native release workflow](../src/native/new-build-process.md) for Linux and Windows prerequisites, paths, common release-libs transfer, native executable creation, package outputs and acceptance tests.

- Linux: `bash src/native/appimage/build-appimage.sh 1.0.0`. Builds the local jlink runtime and AppImage, including versioned and latest zsync metadata. The original `src/native/build-appimage.sh` is a compatibility wrapper.
- Windows: set JAVA_HOME, PATH_TO_FX and INNO_HOME; ensure x86_64 MinGW-w64 (gcc and windres) is on PATH. Run `src\native\windows-installer\build-installer.bat 1.0.0`. The installer automatically compiles the current launcher by running `src\native\build-launcher.bat`. The old top-level installer script remains a compatibility wrapper.
- Both verify SHA256SUMS and the exact release version and reuse the staged application JARs unless --rebuild is explicitly requested. No external Java/JavaFX installation is required when running the packaged application.
- Generated native binaries (sonoro.exe and sonoro.res), linked runtimes and application JARs are build outputs, not source files. Publish matching Sonoro source and build instructions with releases.

## Change workflow
Small fix: inspect context, write focused acceptance criteria and regression test, implement, review and update docs. Complex change: update brief/PRD/UX/architecture as relevant, break into stories, review with owner, then implement and verify. Never generate fictitious sprint progress. Preserve stable release behaviour and keep scope proportionate.
