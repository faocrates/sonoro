# Architecture decision record — retrospective

IDs assigned now; rationale reconstructed from code, README and collaboration, not original signed ADRs.

| ID | Decision | Rationale / consequence |
|---|---|---|
| ADR01 | Passive audio-domain measurement | Complements RST and avoids radio control; cannot infer RF calibration |
| ADR02 | 2500 Hz nominal reference | Common reporting convention, not WSJT-X algorithm equivalence |
| ADR03 | Pure Java FFT/PSD | Transparent auditable DSP, no external numerical dependency; maintain own tests |
| ADR04 | Robust median bootstrap and adaptive per-bin noise | Reject transient contamination; needs quiet startup and handles noise changes heuristically |
| ADR05 | Independent measurement and VAD gates | Preserve useful weak-signal reports without implying speech; two thresholds/hangovers |
| ADR06 | JavaFX + Java Sound | Desktop experience and familiar Java stack; OS audio/device differences require smoke tests |
| ADR07 | JavaFX thread separation | Blocking capture off UI thread; Platform.runLater delivery, lifecycle cleanup required |
| ADR08 | Explicit local JavaFX SDK, no plugin | Avoid deprecated Gradle task behaviour encountered during refactoring; platform SDK setup required |
| ADR09 | Separate application JAR staging and jlink runtime | Platform-independent build artifacts, native installers assembled separately |
| ADR10 | Generated version.properties | Single build-driven version/date/build source for About; package scripts still accept explicit release version |
| ADR11 | Open-source GPL | Preserve notices and credits; precise v3-only versus later expression needs owner clarification |
| ADR12 | Picondo-compatible UI conventions | Reuse Picondo's light/dark Modena styles, Ubuntu font family, themed toolbar/dialog icons and FXML/resource bundle conventions; retain Sonoro branding and small flat package structure. Theme switches live after OK; language is fixed until restart. |
| ADR13 | Audio and appearance preferences | Java Preferences, application-specific node uk.co.connectina.sonoro.Main. Audio source saved by mixer name; default to first available only without a saved choice; retain missing names rather than silently changing devices; disable source controls during capture. OK commits, Cancel/window close does not. |

Historical notes: early versions introduced PSD-based noise reference, WAV fixture and rolling history; current baseline supersedes earlier VAD-only display behaviour and older chart duration. Picondo integration discussions concerned separate CAT/audio coexistence and digital-mode exclusion; not requirements for standalone Sonoro.

## Native release consistency (26 December 2026)

The owner requested the Picondo-style native directory structure and shared packaging workflow. Preserve the same common release JARs across Linux/Windows using SHA256SUMS and the embedded release version, with platform-specific jlink/JavaFX runtimes. Packaging never rebuilds application JARs unless --rebuild is explicit. The Windows launcher is rebuilt from its C/resource source; the old native binary is not reused. No new application dependencies, DSP changes or signing/release-policy changes.
