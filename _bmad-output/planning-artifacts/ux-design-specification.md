# UX specification — current desktop experience

Main window 1250×800 initial size. FXML shell provides source selection, refresh/start/stop/reset/about actions. Horizontal SplitPane (divider 0.27) places meter on left and two vertically stacked charts on right. Prominent 46px SNR, duration, diagnostics, status and bold max/min/average. Labels show 2500 Hz reference and 100–2600 Hz measurement band. History axis 0–30 s, −40 to +50 dB; spectrum 0–4000 Hz, −130 to 0 dBFS/Hz. Charts are nonanimated, without point symbols/legend.

## Operator flow
1. Connect radio USB audio or suitable receive audio interface; ensure input available to OS.
2. Choose input, refresh if necessary, start while channel is quiet. Allow about 8 seconds.
3. Observe SNR during received signal, noting maximum for strongest part; VAD is separate diagnostic. No detected signal shows dash rather than zero.
4. Compare results only with consistent filter/AGC/audio settings and avoid clipping. Stop when finished. Restart on a quiet interval to rebuild reference.

## UI states
Stopped → starting/bootstrap → ready/no detected signal → detected (VOICE or NO VOICE) → ready/no signal. Errors appear in status. Start/stop buttons toggle; asynchronous failure does not currently restore buttons automatically. About is modal and displays license. Reset presently clears UI only, despite status suggesting noise-reference reset. Treat as known discrepancy, not intended functionality.
