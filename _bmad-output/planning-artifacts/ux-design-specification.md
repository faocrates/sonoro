# UX specification — current desktop experience

Main window 1250×800 initial size. FXML shell has File → Exit and Help → About menus, Start/Stop/Reset controls, Settings button with a localised label and sliders icon, and a read-only current source label. Settings is a modal, tabbed dialog (Audio and Customisation) with OK/Cancel. Source selector and Refresh are in Audio; Customisation has Dark theme (unchecked = light) and language (after restart). Theme changes live on OK; language does not change until restart. Horizontal SplitPane (divider 0.27) places meter on left and two vertically stacked charts on right. Prominent 46px SNR, duration, diagnostics, status and bold max/min/average. Labels show 2500 Hz reference and 100–2600 Hz measurement band. History axis 0–30 s, −40 to +50 dB; spectrum 0–4000 Hz, −130 to 0 dBFS/Hz. Charts are nonanimated, without point symbols/legend.

## Operator flow
1. Connect radio USB audio or suitable receive audio interface; ensure input available to OS.
2. Open Settings → Audio, choose input, refresh if necessary, click OK, and start while channel is quiet. The saved input is restored; if unavailable, select an available source or reconnect the saved one. Allow about 8 seconds.
3. Observe SNR during received signal, noting maximum for strongest part; VAD is separate diagnostic. No detected signal shows dash rather than zero.
4. Compare results only with consistent filter/AGC/audio settings and avoid clipping. Stop when finished. Restart on a quiet interval to rebuild reference.

## UI states
Stopped → starting/bootstrap → ready/no detected signal → detected (VOICE or NO VOICE) → ready/no signal. Errors appear in status. Start/stop buttons toggle; a failed capture returns controls to stopped once the worker finishes. Source editing is disabled during active/stopping capture. About is modal and displays the licence; its owl artwork fills the About tab on a matching gold background (without distortion or theme-coloured margins), with version and copyright information aligned at the bottom. Reset presently clears UI only, despite status suggesting noise-reference reset. Treat as known discrepancy, not intended functionality.
