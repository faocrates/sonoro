# Baseline verification record

Date: 26 November 2026. Documentary reconstruction, not a new release certification.

- Inspected provided source, README, build/CI configuration, test method names and native packaging scripts, plus website text and selected prior development discussions.
- Historical collaboration: Gradle compile/run/runSonoro/test/JaCoCo and release JAR staging reported successful; user confirmed Linux and Windows installations worked. These reports are not fresh execution evidence.
- Current environment has the targeted JDK 25; matching JavaFX SDK and physical radio not established. No build, test run, GUI, native package creation or live audio validation was performed. Archive includes generated classes but not evidence sufficient to certify tests.
- BMAD upstream root README consulted: stable v6.12 and preview v7 distinguished. Stable branch fetch failed; directory conventions are a conservative adaptation, not installer-generated or validated against a pinned BMAD config.
- No fabricated epics, sprint status or completed stories. Use BMAD planning/implementation workflows for future change requests and record actual validation evidence.

## 26 December 2026 — Picondo consistency change

See [UI consistency UAT](../../docs/ui-consistency-uat.md) for current implementation verification, including the 22 passing headless tests, limitations of the local toolchain and pending desktop/hardware acceptance.

### UI follow-up — same day

Settings now shows the translated text label beside the icon. The About artwork is a proportional background with its matched gold edge colour and bottom-aligned metadata; the original artwork is unchanged. The initial dialog dimensions better match the square artwork. All 23 headless tests passed (one new assertion-based resource test), and the supplementary JavaFX signature compilation succeeded. The actual Java 25/JavaFX display still requires a local smoke test, particularly About at different sizes and themes.

## 26 December 2026 — Picondo-style native packaging

- 23/23 existing Sonoro DSP, preference, localisation and UI-resource headless tests passed again using available Java 21 and cached JUnit 5.12.1/Platform 1.12.1; no application Java code changed.
- 10/10 native packaging regression tests passed via `python3 src/native/tests/test-packaging.py` using Java 21 source-file mode and temporary mock release JARs. Coverage includes release version inference/mismatch, snapshot rejection, inconsistent metadata, changed/missing/extra JARs, forbidden JavaFX JARs, missing checksums, Linux launcher argument/path/exit status, and a mocked AppImage build producing matching zsync filenames with identical staged JAR bytes. Shell syntax checks passed. The existing Sonoro ICO contains all six sizes from 16 to 256 pixels.
- The actual Gradle 9.9.2 `prepareReleaseLibs -Pversion=1.0.0` attempt could not run because the wrapper distribution download was blocked (network unreachable). The environment lacks a full JDK 25/appropriate JavaFX SDK, appimagetool, Windows/MinGW-w64 and Inno Setup. No real production release JARs, linked runtime, AppImage, Windows launcher EXE or installer were generated or tested. Do not regard the mocks as package certification.
- The old launcher EXE and COFF resource were removed; Sonoro's original ICO and RC source remain. Installer script calls the native build script to generate fresh Windows binaries. Existing GPL licence and application version retained.
- Run the real dual-platform build and hardware smoke checks in [the native release workflow](../../src/native/new-build-process.md).

## 26 December 2026 — dependency maintenance and compact object headers

- Updated the Gradle wrapper distribution to 9.9.4, Log4j API and Core to 2.25.6 LTS, and JaCoCo to 0.8.16. JUnit 6.1.3 and Foojay resolver 1.0.0 are retained. No change to Java, local JavaFX SDK selection or the application version.
- Enabled compact object headers explicitly (`-XX:+UseCompactObjectHeaders`) for the application JVM in Gradle run/runSonoro and all three native launcher sources. The Windows installer already compiles the current C source. Gradle daemon/test JVM settings were not changed.
- 11/11 packaging regression tests passed, including the new cross-launcher configuration assertion and the simulated Linux launch argument check. Linux shell syntax check passed. The Gradle wrapper download failed with network unreachable; actual dependency resolution, application build, real JDK 25 flag verification and native Windows compilation remain to be checked on the development/build hosts.

## 26 December 2026 — Picondo-style CI static analysis

- Configured SpotBugs Gradle plugin 6.5.15 / engine 4.10.2 and PMD 7.29.0 using the same focused reliability rules and report conventions as Picondo. The analyzers are build-only and findings remain advisory; the Sonoro application version in the replacement build file follows the previously delivered 1.0.2 baseline. Existing SSH checkout, release staging, JUnit, JaCoCo and compact headers are preserved.
- Added a report verifier and 12 synthetic regression tests: all 12 passed, including valid reports with findings/low coverage, clean reports, missing or skipped tests, failed tests, missing/empty coverage, analyzer and missing-class errors, malformed XML and missing HTML. Rule configuration XML parsed and matched the supplied Picondo rules. No real analysis report or warning count is claimed.
- A real `./gradlew clean build jacocoTestReport spotbugsMain pmdMain --no-daemon` attempt failed at Gradle distribution download because network access was unavailable. Actual analyzer resolution, Java 25 bytecode analysis and Jenkins dashboard publication on sanjivani remain to be validated.

## 26 December 2026 — review of first actual Sonoro quality reports

- User's production Gradle 9.9.4/JDK 25 build on apollo succeeded: 23/23 tests, JaCoCo instruction 34.70%, branch 45.18%, line 28.93%; SpotBugs main 1 priority-1 finding, PMD main 5 priority-3 findings, PMD test 0; quality gate PASS. One SpotBugs test stream warning was reported in the console. The PMD test auxiliary classpath warning was due to previous main-only configuration.
- Fixed the main-window static-field finding by making the Stage instance-owned and passing the dialog owner explicitly. Closed the I18N test reader explicitly. Reviewed all five PMD findings: borrowed mixers, the explicitly closed shutdown line alias and required capture identity comparisons are intentional; retained line-scoped documented suppression markers (four locations after consolidating the two session checks into one helper). No change to audio capture, DSP, source selection, stop or callback semantics. No rules were removed or disabled globally.
- Configured the JDK auxiliary classpath for all PMD tasks and HTML/XML reports for both main and test SpotBugs tasks. Jenkins archives test analyzer reports as well; its dashboards and gate still focus on production analysis reports.
- All application Java sources compiled for API-signature checking using Java 21, cached Log4j 2.25.5 and JavaFX signature-only jars. All 23 headless unit tests passed using cached JUnit 5.12.1 and Platform 1.12.1. All 12 isolated report-verifier tests passed. Direct SpotBugs 4.10.2 analysis of those compiled classes reported 0 bugs / 0 errors / 0 missing classes (19 main and four test classes). Direct PMD 7.29.0 analysis of main and test sources with the agreed rules yielded 0 unsuppressed violations / 0 errors for both. These are supplementary compatibility checks, not a production Java 25 Gradle build. Run the regular build, quality verifier and Settings/About/audio start-stop/exit smoke tests on apollo before accepting the new baseline.

## 26 December 2026 — About window size alignment

- Matched Picondo's source layout: 500 × 400 preferred artwork area, 500 × 460 minimum stage. Removed the oversized root preference; retained the original 562 × 562 Sonoro PNG and gold edge colour, with proportional top-centred background fit and unchanged bottom-aligned metadata. No image resampling, distortion or replacement.
- Added a resource regression test for the layout dimensions and proportional scaling. All 24 headless application tests passed using the Java 21 compatibility compilation with JavaFX API signatures and cached JUnit 5.12.1. Direct SpotBugs 4.10.2 and PMD 7.29.0 reported zero unsuppressed findings and no analyzer errors for both main and test code in that environment. Actual Java 25 application sizing, text separation, and the light/dark and locale appearance still need visual verification on apollo.

## 27 December 2026 — platform-specific rolling application logs

- Added LogPathUtils, early initialization before the first Main logger, and a Log4j console/rolling-file configuration using the Picondo platform locations. The existing Windows GUI launcher still writes JVM stderr to the hidden .sonoro directory. The active log is sonoro.log; daily and 10 MB rollover and seven-day expiry on rollover use the configured log directory, not a fixed archive path. Startup, shutdown and capture lifecycle/error messages are logged without per-frame output. No new dependencies, native launcher, packaging or preference changes.
- Six platform path-resolution tests added. All 30 headless application tests passed with Java 21, JavaFX signature-only jars, cached Log4j 2.25.5 and JUnit 5.12.1. An isolated real Log4j smoke test created the active file, rolled an 11 MB log, deleted an aged Sonoro archive and preserved an unrelated aged file. Both direct SpotBugs 4.10.2 and PMD 7.29.0 main/test analyses reported zero findings and no analyzer errors. These are supplementary checks; the normal Java 25/Log4j 2.25.6 Gradle build, daily rollover over a real date boundary, GUI and installed Windows/Linux package smoke tests remain to be performed.
- Confirmed that the obsolete top-level native/release-output directory was used by the original packaging script; the current build uses native/appimage/release-output/Sonoro, like Picondo. Documented safe removal of obsolete generated runtime output.
