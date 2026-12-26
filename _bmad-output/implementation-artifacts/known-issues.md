# Known issues and review candidates

Static review findings, not reproduced failures or committed backlog. Priority and fixes require owner confirmation.

| ID | Finding | Suggested verification |
|---|---|---|
| K01 | Main.onResetAction clears display only; worker-owned engine not reset, despite status claiming ~8s reference | Reset during active capture, check ready/frame count; decide reset contract |
| K02 | Mitigated in UI consistency change: shutdown closes line, UI ignores stopped/old session callbacks and gates restart until completion; device-specific close/unblock still unverified | Rapid stop/start, unplug and exit tests on actual devices |
| K03 | Addressed in code: worker completion/error restores stopped controls; hardware verification pending | Select unsupported/disconnected mixer and observe recovery |
| K04 | Settings now disables input selection/refresh during capture; duplicate mixer-name handling remains unchanged | Verify intended UX and duplicate mixer-name handling |
| K05 | Per-frame spectrum rebuild and queued UI updates may be costly under load | Profile FX queue, CPU and allocations before optimizing |
| K06 | Addressed in source: Unicode launcher now uses installed bundled javaw.exe and the common lib wildcard; JavaFX is linked. Installer builds a fresh EXE from source. | Compile on Windows and test actual installed native launch; not yet verified |
| K07 | Addressed: README uses AppImage or bin/sonoro rather than sonoro.sh | Verify package launch on Linux |
| K08 | Calibration helper unused; do not document as available feature | Decide retention/removal separately |
| K09 | README GPL-3.0 wording versus source v3-or-later notices | Owner clarifies intended SPDX expression; no license edit made |
| K10 | Chart SNR y-axis −40..50 while engine can reach +60 | Check display at extremes; decide axis policy |

K02–K04 implementation status updated for the 26 December UI consistency change; hardware and native-package tests remain pending.
