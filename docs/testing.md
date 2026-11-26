# Test strategy

Run `./gradlew test jacocoTestReport` with JDK25/JavaFX SDK. Current suite: SnrEngineTest, 14 methods.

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
- Clean start, refresh/select real USB input, start quiet and wait ~8 s, weak and strong voice, pauses, background noise change and carrier; verify independent VAD and signal gate.
- Verify max/min/mean/duration, 30 s scrolling, spectrum bounds, reset and stop/start behaviour; compare with known issues rather than silently accepting discrepancies.
- Unplug/replug, unavailable mixer, rapid stop/start, close during capture, long run responsiveness and memory; ensure no ongoing capture after exit.
- Test Linux AppImage and Windows installer on clean systems, About/license rendering, version/date/build, icon, software rendering and update/uninstall where applicable.
- Field comparison at fixed receiver bandwidth/gain; avoid lab-accuracy claims. No automated GUI/packaging tests in archive.
