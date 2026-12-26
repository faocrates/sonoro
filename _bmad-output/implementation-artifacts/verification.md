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
