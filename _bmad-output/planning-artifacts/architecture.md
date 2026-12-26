# Architecture — existing implementation

## Context and data flow
```mermaid
flowchart LR
 R[Receiver audio] --> J[Java Sound mixer / TargetDataLine]
 J --> A[AudioWorker: PCM to normalized samples / overlap]
 A --> E[SnrEngine: noise, VAD, signal gate, SNR]
 E --> D[Dsp / FFT]
 D --> E
 E --> U[Main.update via Platform.runLater]
 U --> C[Meter / history / spectrum]
 W[WavReader: test fixture] --> E
```

Single-process desktop monolith, no service layer or persistent measurement store. `Main` owns stage, charts, worker and presentation statistics. `MainController` handles FXML actions, dialog orchestration and capture button state. `SettingsController` edits preferences; `AudioSources` discovers mixers; `PreferUtils` owns application-specific preferences. `FXUtils` loads common FXML, fonts, dialog styling and theme icons, `I18NUtils` owns the launch-time language bundle. `AboutController` handles metadata and license. Worker is daemon thread, creates new engine per start, reads PCM chunks, fills 4096 frame, processes clone and shifts 2048 samples. Finally closes capture line and notifies UI on completion; shutdown clears run flag and closes the line to unblock reads. UI retains running state until completion and rejects stale/stop-pending callbacks. JavaFX updates are posted asynchronously, not coalesced. Avoid introducing concurrency into stateful engine; one engine per stream.

## Technology choices
Java/JavaFX for portable desktop UI and existing development ecosystem; Java Sound for passive capture; in-house FFT and PSD for transparent measurement and dependency restraint; Gradle for build and dependency management; JUnit and JaCoCo for automated regression and coverage; Jenkins for build artifacts; platform-specific jlink runtimes plus AppImage/Inno Setup for distribution. JavaFX WebView renders About license; included web/media runtime modules are not evidence of internet-dependent measurement.

## Interfaces
`SnrEngine.process(double[])` returns package-private Result record: snr, noiseDb, signalDb, voice, signalDetected, spectralFlatness, excessDb, spectrum, noisePower, signalPower, ready, frameNumber. Reject null/empty and nonfinite copied samples; short frames zero-padded, long truncated. `reset()` clears engine state. `Dsp` provides window, PSD, integration, flatness and logarithmic conversions; FFT transforms arrays in place. `WavReader.readAll(Path)` converts to matching PCM format. Calibration preference helper exists but is not connected to measurement/UI. No public library ABI promised.

## Cross-cutting constraints
No secrets or remote service required. Local audio capture is user-selected; no recording/export implemented. Runtime dependency changes must be verified on both platforms including About and software rendering. Preserve source license notices; avoid adding network or recording without explicit product approval.
