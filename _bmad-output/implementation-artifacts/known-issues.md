# Known issues and review candidates

Static review findings, not reproduced failures or committed backlog. Priority and fixes require owner confirmation.

| ID | Finding | Suggested verification |
|---|---|---|
| K01 | Main.onResetAction clears display only; worker-owned engine not reset, despite status claiming ~8s reference | Reset during active capture, check ready/frame count; decide reset contract |
| K02 | AudioWorker.shutdown stops line but does not join or explicitly close to unblock read; old queued UI events can affect new session | Rapid stop/start and unplug tests; consider generation token and deterministic close |
| K03 | Asynchronous worker errors only update status; button state may remain running | Select unsupported/disconnected mixer and observe recovery |
| K04 | MainController can refresh source during capture; worker retains original device | Verify intended UX and duplicate mixer-name handling |
| K05 | Per-frame spectrum rebuild and queued UI updates may be costly under load | Profile FX queue, CPU and allocations before optimizing |
| K06 | Native C launcher command includes missing .jar suffix for log4j-core and old explicit JavaFX jars while jlink embeds modules | Verify actual binary provenance and launcher build path; installations historically worked |
| K07 | README Linux sonoro.sh path differs from current native launcher `sonoro` | Align user instructions with packaged layout |
| K08 | Calibration helper unused; do not document as available feature | Decide retention/removal separately |
| K09 | README GPL-3.0 wording versus source v3-or-later notices | Owner clarifies intended SPDX expression; no license edit made |
| K10 | Chart SNR y-axis −40..50 while engine can reach +60 | Check display at extremes; decide axis policy |

No source changes made as part of documentation.
