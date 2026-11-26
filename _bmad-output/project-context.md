# Project context — critical implementation rules

- Java 25, JavaFX 25.3 (declared by Main), Gradle wrapper 9.9.2, Kotlin DSL, Log4j 2.25.5, JUnit Jupiter 6.1.3, JaCoCo 0.8.15. Use local platform-specific JavaFX SDK, not an implicit new Gradle plugin.
- Package `uk.co.connectina.sonoro`; keep the DSP engine independent of JavaFX, audio devices and network access. No external DSP library is used.
- Passive receive-only application. No CAT, PTT, radio audio output or transmission. No server/database required.
- Preserve normalized signed PCM16 little-endian mono at 16 kHz, 4096 samples, 2048 hop, Hann window, one-sided PSD and 100–2600 Hz measurement band (2500 Hz nominal noise reference). See `../docs/measurement.md` for exact algorithm.
- Separate `voice` from `signalDetected`: display and statistics use the latter, not VAD. Do not equate VAD with speech recognition. Noise-only initialization approximately eight seconds; no absolute RF calibration or equivalence claim with WSJT-X.
- Keep audio capture/FFT off JavaFX application thread; mutate UI using `Platform.runLater`. Exit with `Platform.exit()` and clean up in `Application.stop()`.
- Preserve bounded rolling 30-second history, signal-period duration and min/max/arithmetic mean of displayed dB samples. Missing signal is not 0 dB.
- Test synthetic noise/tone, common gain invariance, weak signal gate, broadband noise steps, reset and WAV regression before changing DSP. Hardware and package smoke tests are separate.
- Preserve platform-independent release JARs separately from runtime/native libraries. WebView in About requires javafx.web; do not remove it based solely on meter UI inspection.
- Maintain GPL notices and third-party attribution. README says GPL-3.0; source headers permit v3 or later. Resolve precise SPDX expression with owner before changing license metadata.
- See `../docs/index.md` for navigation, and `implementation-artifacts/verification.md` for verification limits.
