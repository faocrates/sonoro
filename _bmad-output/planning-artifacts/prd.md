# Product requirements — retrospective baseline

IDs are assigned for future traceability, not historical tickets. Implemented unless qualified below.

| ID | Requirement | Acceptance / evidence |
|---|---|---|
| FR01 | Enumerate and refresh capture inputs | Settings Audio tab lists available target-line mixers; first selected only when no saved choice; preserve missing saved choice and disable Start until available |
| FR02 | Start/stop passive capture | AudioWorker uses TargetDataLine; no transmit/output path; buttons change state |
| FR03 | Establish noise reference | Approximately 8 seconds; ready flag false during bootstrap |
| FR04 | Estimate audio SNR | Subtract estimated band noise from measured power; use 2500 Hz reference; finite/clamped estimate |
| FR05 | Detect signal independently of voice | Weak signal may display SNR while NO VOICE; no display without signal gate |
| FR06 | Display current SNR and diagnostics | Live dB, noise and signal dBFS, VAD excess, flatness, status |
| FR07 | Track signal period | Duration and min/max/mean reset once signal gate closes |
| FR08 | Plot history | Rolling 30 seconds; no-signal points NaN |
| FR09 | Plot input spectrum | PSD dBFS/Hz, through 4000 Hz |
| FR10 | Reset display | Clears charts and statistics; engine reset is not wired (see known issues) |
| FR11 | About and licensing | Version/date/build, system and attribution information, license WebView |
| FR12 | Distribute standalone desktop packages | Linux x86_64 AppImage with zsync; Windows x86_64 installer |
| FR13 | Picondo-consistent application shell | File → Exit, Help → About, Settings toolbar icon, Picondo light/dark theme and contrasting icons |
| FR14 | Persist audio and customisation settings | Settings OK writes Java Preferences; Cancel/window close discard; dark theme changes immediately after OK, language changes after restart |
| FR15 | Six UI languages | English, Greek, Italian, German, Spanish and French; localised FXML and live measurement/status strings. Licence and JVM property names remain original technical text. |

## Non-functional requirements
- NFR01: measurement works locally without network or radio control.
- NFR02: UI stays responsive during capture; cleanup on stop/exit. Validate on actual devices; lifecycle edge cases remain unverified.
- NFR03: numerical robustness: finite noise-only results, gain invariance, bounded noise history, rejection of invalid frames.
- NFR04: maintainability: small Java codebase, separated DSP functions, automated regression tests, reproducible versioned build procedure.
- NFR05: explain measurement limitations and maintain license/attribution.

No committed roadmap, performance SLA or hardware compatibility matrix is present in the supplied baseline.
