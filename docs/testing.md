# Test strategy

Run `./gradlew test jacocoTestReport` with JDK25/JavaFX SDK. Current suite: SnrEngineTest (14), PreferUtilsTest (3), I18NUtilsTest (3), UiResourcesTest (4), LogPathUtilsTest (6). The UI-independent tests validate preference round-trip, safe input fallback, language tags and complete bundles, dynamic formatting, FXML translation references, themed icon dimensions/contrast, stylesheet presence, the localised Settings label, About image edge colour and preferred artwork dimensions/scaling without launching JavaFX. LogPathUtilsTest covers Windows APPDATA and profile fallback, Linux XDG data and default fallback (including invalid relative paths), macOS and other platforms.

| Coverage | Existing test intent |
|---|---|
| Numerical accuracy | knownToneAndNoiseEventuallyGiveExpectedSnr; signalAndNoiseAtSeveralInputLevelsHaveSimilarSnr |
| Gain invariance | commonInputGainDoesNotChangeSnr |
| Dual gates | weakSignalCanHaveSnrWhileVadRemainsInactive; moderateWeakSignalCanActivateVadBelowTheOldThreshold; signalMeasurementHangoverBridgesBriefDips |
| Noise rejection | noiseOnlyDoesNotProducePersistentSignalMeasurement; noiseOnlyStaysFiniteAndDoesNotLatchSignalDetection |
| Adaptation | adaptsToAChangedNoiseLevelWithoutDeclaringVoice; noiseModelDoesNotRiseToFollowContinuousTone; startupWithContinuousToneDoesNotUseToneAsTheWholeNoiseFloor |
| Lifecycle/validation | resetClearsHistoryAndRequiresNewBootstrap; rejectsInvalidFrames |
| End-to-end DSP fixture | suppliedSpeechLikeWavRunsThroughLiveMeasurementPipeline |

WAV nominal 10 dB is integrated property; test broad sanity envelope, not proof of accuracy or per-frame target. Use deterministic synthetic inputs and test after bootstrap; avoid assertions on a single transient sample.

## Manual release checklist (proposed)
- Clean start, refresh/select real USB input in Settings → Audio, start quiet and wait ~8 s, weak and strong voice, pauses, background noise change and carrier; verify independent VAD and signal gate.
- Verify max/min/mean/duration, 30 s scrolling, spectrum bounds, reset and stop/start behaviour; compare with known issues rather than silently accepting discrepancies.
- Unplug/replug, unavailable mixer, rapid stop/start, close during capture, long run responsiveness and memory; ensure no ongoing capture after exit.
- Verify application log creation, startup/shutdown and capture messages in the platform-specific log directory. On Windows confirm that the JVM stderr file remains under the hidden .sonoro directory.
- Test Linux AppImage and Windows installer on clean systems, About/license rendering, version/date/build, icon, software rendering and update/uninstall where applicable.
- Field comparison at fixed receiver bandwidth/gain; avoid lab-accuracy claims. No automated live GUI/packaging tests in archive. See [Picondo UI consistency UAT](ui-consistency-uat.md) for detailed validation.

## Native packaging checks

Run `python3 src/native/tests/test-packaging.py` (Java source-file launcher required). These check staged release versions, SHA-256 integrity, exclusion of platform libraries, Linux launcher path/argument handling and a mocked AppImage workflow. For real native package validation follow [the release workflow](../src/native/new-build-process.md).

## Static analysis and report verification

Run `./gradlew clean build jacocoTestReport spotbugsMain pmdMain --no-daemon` and `python3 scripts/verify-quality-reports.py`. Review advisory findings using the same focused rules as Picondo. Do not treat a warning as a functional defect without investigation. The verifier fails on missing, malformed or incomplete reports, analyzer failures or missing classes, and failed/skipped required test suites, not on warning counts or a coverage percentage threshold. Its synthetic regression fixtures are run with `python3 scripts/test_verify_quality_reports.py`. See [development and release](development-guide.md) for the CI paths and analyzer versions.
