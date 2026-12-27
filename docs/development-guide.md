# Development and release guide

## Development
Install JDK 25 and matching platform JavaFX SDK (Main declares 25.3); set `PATH_TO_FX` to SDK lib or `-PjavafxLibPath=/path/to/lib` (default /opt/javafx/lib). Gradle 9.9.4 wrapper; Maven Central for Log4j 2.25.6 LTS and JUnit 6.1.3. JaCoCo 0.8.16. JavaFX compileOnly/testImplementation local jars; application module path and native access flags configured explicitly. No OpenJFX Gradle plugin. Use `gradlew.bat` on Windows.

```sh
./gradlew clean compileJava --warning-mode all
./gradlew run --warning-mode all
./gradlew runSonoro --warning-mode all
./gradlew test jacocoTestReport
./gradlew staticAnalysis
./gradlew clean build jacocoTestReport prepareReleaseLibs -Pversion=1.0.0
```

Both Gradle run tasks inherit the application JVM arguments, including explicit `-XX:+UseCompactObjectHeaders`. The Linux and Windows native launchers use the same setting. Java 25 normally defaults to disabled compact headers; the explicit option enables this memory optimisation consistently.

Reports: build/test-results/test, build/reports/tests/test, build/reports/jacoco/test. No enforced coverage threshold. Release task copies sonoro.jar plus Log4j API/core into src/native/release-libs, removes obsolete JARs, excludes JavaFX and JSObject jars and creates SHA256SUMS covering precisely the staged JARs. Both native packagers verify those bytes and the embedded release version using the same Java source-file helper. Snapshot artifact version is base version-date-build; generated version.properties exposes app.version, app.date (yyyyMMdd, matching Picondo), app.build (BUILD_NUMBER or 0), Main reads with fallback. Release version overrides base through -Pversion. Jar manifest includes implementation metadata.

## Application logging

`LogPathUtils` resolves the platform-specific per-user log directory and sets `sonoro.log.dir` before Main obtains its first Log4j logger. Windows uses APPDATA/Sonoro/logs (or the profile's AppData/Roaming/Sonoro/logs); Linux uses an absolute XDG_DATA_HOME/sonoro/logs (or ~/.local/share/sonoro/logs); macOS uses ~/Library/Logs/Sonoro. Other platforms use ~/.sonoro/logs. If the chosen directory cannot be created, Sonoro tries ~/.sonoro/logs and reports directory errors to stderr. For temporary diagnostics, override the directory using `-Dsonoro.log.dir=/absolute/path` at application launch.

`src/main/resources/log4j2.xml` logs INFO and above to the console and `sonoro.log`. It rolls daily or when the file reaches 10 MB; the rollover strategy permits up to 21 indexed archives per date and deletes Sonoro archives older than seven days during a rollover. Startup, shutdown and capture lifecycle/errors are logged; individual audio frames are not. The Windows GUI launcher continues to capture its separate JVM stderr file in %USERPROFILE%/.sonoro; no changes to the native launchers, preferences or release staging locations are required.

## CI
Jenkins uses named JDK-25, PATH_TO_FX=$HOME/.sonoro/lib, fixed develop branch (both snapshot and release builds), SSH checkout at `git@github.com:faocrates/sonoro.git` using the dedicated Jenkins SSH credential ID `sonoro-github-ssh` (not a secret value). Set the job’s Pipeline from SCM branch specifier to `*/develop` with the same URL/credential. The explicit checkout uses `develop` directly instead of a branch parameter, preventing a previously configured parameter value from selecting main; `skipDefaultCheckout()` retains only the explicit workspace checkout. Configure only the intended SCM polling trigger in the job. SNAPSHOT/RELEASE parameters; validate numeric x.y.z release; clean build/test/coverage/release JAR staging. Archives/fingerprints JARs and SHA256SUMS, reports JUnit and coverage; disables concurrent builds; retains 20 builds/10 artifacts. Does not build or upload native installers in shown pipeline.

## Static analysis and CI quality reports

The Gradle build uses the same focused reliability analysis as Picondo: SpotBugs Gradle plugin 6.5.15 / engine 4.10.2 and PMD 7.29.0. The configuration is in `config/spotbugs/reliability-inclusions.xml` and `config/pmd/reliability.xml`. Both tools are build-only dependencies. Findings are advisory, not a fixed warning-count gate.

Local equivalent of the CI checks (JDK 25, platform JavaFX SDK and Python 3):

```sh
./gradlew clean build jacocoTestReport spotbugsMain pmdMain --no-daemon
python3 scripts/verify-quality-reports.py
```

The named `staticAnalysis` task generates the production-code reports alone. The HTML and XML output for the main sources is under `build/reports/spotbugs/main.{html,xml}` and `build/reports/pmd/main.{html,xml}`. The full build also generates and archives equivalent `test.{html,xml}` reports; the Jenkins dashboards and quality gate still focus on production-code findings. The full Gradle build also runs the standard analysis tasks wired into its check lifecycle. Jenkins publishes JUnit, JaCoCo, SpotBugs and PMD; the latter two use Warnings Next Generation. The agent must have Python 3, already used by Picondo CI. Sonoro's current unit tests are headless; no virtual display is added.

Jenkins cleans prior reports before preflight and preserves raw reports in the build-stage post action. The report verifier requires all four existing unit-test suites to run without skips or failures, valid nonempty JaCoCo counters, valid XML and HTML analysis reports and no analyzer/configuration errors or unresolved SpotBugs classes. It permits low coverage and any number of advisory findings. It checks the reports before dashboard publication and artifact archiving; failed/unstable builds do not progress to release artifact archiving. Run its isolated fixture tests with `python3 scripts/test_verify_quality_reports.py`.

### Reliability baseline review

The first real Sonoro analysis on apollo found one production SpotBugs finding (static main window) and five PMD findings, plus a test-side SpotBugs reader warning. The main stage is now owned by its application instance; callers pass the owner explicitly to Settings/About/error dialogs. The I18N test reader is explicitly closed. The PMD rules are retained with narrow, documented `NOPMD` markers: Java Sound mixers are borrowed from the provider and are not opened by Sonoro; only the capture line is owned and closed. The shutdown line snapshot is already explicitly closed. The capture worker comparison must use identity, so both callbacks use a shared identity predicate. Do not replace identity with value equality or close an unowned mixer merely to silence an analyzer. The PMD toolchain auxiliary classpath is configured for all PMD tasks (including tests).

## Native release (Linux + Windows)

See the [Picondo-style native release workflow](../src/native/new-build-process.md) for Linux and Windows prerequisites, paths, common release-libs transfer, native executable creation, package outputs and acceptance tests.

- Linux: `bash src/native/appimage/build-appimage.sh 1.0.0`. Builds the local jlink runtime and AppImage, including versioned and latest zsync metadata. The original `src/native/build-appimage.sh` is a compatibility wrapper.
- Windows: set JAVA_HOME, PATH_TO_FX and INNO_HOME; ensure x86_64 MinGW-w64 (gcc and windres) is on PATH. Run `src\native\windows-installer\build-installer.bat 1.0.0`. The installer automatically compiles the current launcher by running `src\native\build-launcher.bat`. The old top-level installer script remains a compatibility wrapper.
- Both verify SHA256SUMS and the exact release version and reuse the staged application JARs unless --rebuild is explicitly requested. No external Java/JavaFX installation is required when running the packaged application.
- Generated native binaries (sonoro.exe and sonoro.res), linked runtimes and application JARs are build outputs, not source files. Publish matching Sonoro source and build instructions with releases.

## Change workflow
Small fix: inspect context, write focused acceptance criteria and regression test, implement, review and update docs. Complex change: update brief/PRD/UX/architecture as relevant, break into stories, review with owner, then implement and verify. Never generate fictitious sprint progress. Preserve stable release behaviour and keep scope proportionate.
