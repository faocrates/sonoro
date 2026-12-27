# Sonoro — Picondo UI consistency acceptance tests

## Build

On the Sonoro development environment (JDK 25, configured local JavaFX SDK, Gradle wrapper):

```bash
./gradlew clean build jacocoTestReport
./gradlew runSonoro
```

On Windows use `gradlew.bat` and set the existing Java/JavaFX environment first. No changes to the build or dependency versions were made.

## Manual UI and audio checks

| ID | Procedure | Expected |
|---|---|---|
| UI01 | Start with fresh Sonoro preferences (use an isolated preferences root, not a deletion of your regular settings). | English, light theme, first available audio input if one exists; Start disabled when no input is available. |
| UI02 | Inspect main menu and toolbar. | File → Exit; Help → About; Start, Stop, Reset and Settings buttons with localised labels and icons; current audio input is read-only; no main toolbar input selector or refresh. |
| UI03 | Open Settings → Audio. Select receiver input and click OK. Reopen Settings, restart Sonoro. | Exact selected name is restored, shown in read-only toolbar label, and used by next Start. |
| UI04 | Select a different input, then Cancel or close Settings with X. | Original input remains selected. |
| UI05 | Disconnect saved USB device, restart. Reconnect and go to Settings → Audio → Refresh, then OK. | Missing saved name remains visible; no silent substitution; Start unavailable until valid device present. Reconnected name becomes available. |
| UI06 | Settings → Customisation: tick Dark theme and click OK. | Main menu, toolbar, graphs (including plot/axes/traces), meter and icons change immediately; newly opened Settings and About use dark styling. Switch back and verify persistence after restart. |
| UI07 | Change dark checkbox, input and language, then Cancel. | No preference change; original theme and source remain; language unchanged after restart. |
| UI08 | For each language English, Ελληνικά, Italiano, Deutsch, Español, Français, select and save, then restart. | Menus, toolbar, Settings, About tabs, attribution descriptions, live labels/status and chart headings/axes translated; names of physical input devices and license text unchanged. Check longest translations at startup and minimum window size. Restore English when done. |
| UI09 | Help → About in both themes and multiple locales. | Sonoro uses Picondo’s 500 × 400 preferred About artwork area and 500 × 460 minimum window; its original square artwork is proportionally fitted over matching gold, with no dark/light-theme borders or distorted artwork, including when the window is resized. Version, build/date and copyright remain aligned at the bottom. Licence tab shows GPL text, credits link to relevant projects, system includes Sonoro/Java/JavaFX and memory but no Hamlib. No clipping or unthemed panel. |
| UI10 | Start real receiver audio while quiet, allow ~8 s, receive voice, stop. | Existing SNR calculations, VAD, duration and statistics, 30s history and spectrum unchanged; no audio output/transmission. |
| UI11 | Open Settings during measurement. | Source selection and Refresh disabled; theme and language remain editable. After Stop and worker completion source may be changed. |
| UI12 | Rapid Start/Stop/Start; optionally unplug input or choose device with unsupported format. | No stale updates in a new measurement; stop/start controls recover when worker completes or errors; no unexpected switch to another device. |
| UI13 | File → Exit with capture active; repeat using window close X. | Application exits, audio line released, no capture left active. Persisted settings survive next start. |
| UI14 | Build AppImage and Windows installer using existing scripts, launch on target systems. | Startup, fonts, themes, icons, WebView licence, audio capture and exit work without missing resources. |

## Verification on 26 December 2026

- **23/23 tests passed**, including all 14 original DSP tests and nine new preference, localisation and resource tests, using Java 21 and locally cached JUnit Jupiter/Platform 5.12.1/1.12.1, through the JUnit Launcher. No DSP or build configuration changes. This is a supplementary headless test run, not the production Gradle build.
- A compiler-only JavaFX API signature check succeeded against locally cached JavaFX class signatures (temporary class-version-header conversion to let Java 21 javac read JavaFX 25 API signatures). This does **not** prove runtime compatibility and no modified dependency was used at runtime or included.
- The normal Gradle wrapper run was attempted but the environment cannot download Gradle 9.9.2 (network unreachable); installed Java is 21 and cached JavaFX requires a newer JVM. The production JDK 25/JavaFX build, live visual inspection, audio hardware and Windows/Linux packaging tests are pending. Do not mark UI01–UI14 as passed based on the headless checks.
- Remaining pre-existing reset issue (K01): Reset clears the UI but does not reset the worker-owned noise engine. DSP and reset semantics were not modified by the consistency task.
