# Source tree analysis

| Location | Responsibility |
|---|---|
| src/main/java/uk/co/connectina/sonoro/Main.java | JavaFX lifecycle, stage, chart/meter, statistics, worker session and exit |
| MainController.java (same package) | FXML toolbar/menu actions, settings application, capture button state |
| AboutController.java | About, system metadata, credits, license |
| SettingsController.java | Settings dialog, audio source refresh, theme and language, commit/cancel |
| LogPathUtils.java | Platform-specific application log path resolution and early log directory initialization |
| PreferUtils.java | Application preferences and supported language tags |
| I18NUtils.java | Active resource bundle, formatted translations |
| FXUtils.java | Localised FXML loading, theme and icon selection, fonts and dialog construction |
| AudioSources.java | Java Sound target-line mixer discovery |
| AudioWorker.java | Audio capture, normalization, overlap and engine dispatch |
| SnrEngine.java | Stateful noise estimation, dual gates, SNR |
| Dsp.java / FFT.java | Numerical primitives and FFT |
| WavReader.java | WAV conversion for regression fixtures |
| Calibration.java | Preferences offset helper, currently unused |
| src/main/resources/fxml | Main, Settings and About views |
| src/main/resources/image, theme, font, i18n, LICENSE.html | Branding (image/icon), theme-specific icons (image/light and image/dark), Picondo styles, chart extension, bundled fonts/licence, six language bundles and GPL licence |
| src/main/resources/log4j2.xml | Console and rolling per-user application log configuration |
| src/test/java/.../SnrEngineTest.java | 14 DSP regression tests; PreferUtilsTest, I18NUtilsTest and UiResourcesTest add ten UI-independent tests; LogPathUtilsTest adds six platform path tests |
| src/test/resources/audio/speech-like-10db-10sec.wav | Speech-like regression fixture |
| src/native | Linux/Windows launchers, native launcher C/resources and compiler script; shared release-libs JARs and SHA256SUMS; appimage/ and windows-installer/ platform builders; shared release verifier and native headless regression tests |
| build.gradle.kts / settings.gradle.kts / gradle/wrapper | Build and version configuration |
| Jenkinsfile | SSH checkout, build/test, quality gate, dashboards and archive |
| config/spotbugs/ and config/pmd/ | Focused Picondo-style reliability filters and rules |
| scripts/verify-quality-reports.py and scripts/test_verify_quality_reports.py | Report completeness validator and isolated regression fixtures |
| README.md / LICENSE.md | Product instructions and license |
| build/ | Generated output; not authoritative source |

No module-info, server, database or web frontend is present. Root-relative paths except abbreviated same-package entries. Read code rather than compiled classes.
