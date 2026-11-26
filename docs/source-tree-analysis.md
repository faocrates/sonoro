# Source tree analysis

| Location | Responsibility |
|---|---|
| src/main/java/uk/co/connectina/sonoro/Main.java | JavaFX lifecycle, stage, chart/meter, statistics, mixer discovery |
| MainController.java (same package) | FXML toolbar/menu actions |
| AboutController.java | About, system metadata, credits, license |
| AudioWorker.java | Audio capture, normalization, overlap and engine dispatch |
| SnrEngine.java | Stateful noise estimation, dual gates, SNR |
| Dsp.java / FFT.java | Numerical primitives and FFT |
| WavReader.java | WAV conversion for regression fixtures |
| Calibration.java | Preferences offset helper, currently unused |
| src/main/resources/fxml | Main and About views |
| src/main/resources/image, icon, LICENSE.html | Branding, control icons and license |
| src/test/java/.../SnrEngineTest.java | 14 automated tests |
| src/test/resources/audio/speech-like-10db-10sec.wav | Speech-like regression fixture |
| src/native | Linux/Windows launchers, native launcher C/resources, packaging scripts, AppStream and zsync metadata |
| build.gradle.kts / settings.gradle.kts / gradle/wrapper | Build and version configuration |
| Jenkinsfile | Checkout, build/test, archive and reports |
| README.md / LICENSE.md | Product instructions and license |
| build/ | Generated output included in archive; not authoritative source |

No module-info, server, database or web frontend is present. Root-relative paths except abbreviated same-package entries. Read code rather than compiled classes.
