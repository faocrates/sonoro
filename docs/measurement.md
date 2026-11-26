# Measurement algorithm

Source: Dsp.java, FFT.java, SnrEngine.java, AudioWorker.java and README. Audio-domain estimate, not calibrated RF power.

## Frame and power
16 kHz mono signed PCM16 LE normalized by 32768. 4096 samples = 256 ms; hop 2048 = 128 ms (7.8125 updates/s nominal), 50% overlap; FFT bin width 3.90625 Hz. Remove frame mean, Hann window, FFT. PSD = squared magnitude / (sample rate × sum of squared window weights); double non-DC/non-Nyquist bins. Integrate PSD × bin width over bins with centers in 100–2600 Hz. Reference bandwidth nominally 2500 Hz, no conversion to RF units. Flatness is geometric/arithmetic mean PSD ratio in 200–2600 Hz. Spectrum plotted through 4000 Hz, not entire measurement band alone.

## Noise model
60-frame bootstrap (~7.8 seconds elapsed with first full frame). Per-bin temporal median / ln(2) estimates mean of approximately exponential noise periodogram. Startup outlier mitigation compares median to local median of last frame (radius 4, exclude immediate neighbours); replace if >8× local median. This helps narrow carriers but cannot separate arbitrary continuous speech from noise. Quiet history maximum 60 frames; update from at least 8; blend robust estimate via EMA 0.20. Do not learn candidate signals into noise model. Adapt during eligible quiet frames or broadband rise.

## Detection
Excess dB = measured band power relative to prior noise estimate (not noise-subtracted SNR). Broadband rise: ≥6 of 8 equal bin groups increase by ≥3 dB; suppress signal and voice candidates and permit adaptation.

| Parameter | Voice | Measurement gate |
|---|---:|---:|
| On excess | 4.0 dB | 1.5 dB |
| Off excess | 1.8 dB | 0.8 dB |
| Confirm frames | 2 | 2 |
| Hangover | 0.60 s | 0.75 s |
| Spectral condition | flatness <0.97 or excess ≥10 dB | none |

Both gates have hysteresis; hangovers are rounded to hop counts. Tone/interference can trigger detection. Measurement gate deliberately permits weaker signals than VAD.

## SNR and display
Psignal = max(Pmeasured − Pnoise, 0); SNR = 10 log10(Psignal/Pnoise). Min power 1e−20; raw SNR clamped −20 to +60 dB; smoothed from −20 with alpha 0.28 when measurement gate active, 0.12 otherwise. dBFS diagnostics use normalized power, not S-meter readings. Common linear gain ideally cancels in the ratio, but clipping, AGC changes and noise reference mismatch do not. UI hides SNR when gate inactive, stores NaN in history. Statistics are arithmetic mean/min/max of smoothed dB values per detected period, not integrated linear SNR. Duration from frame count × hop / sample rate rounded to seconds. Calibration class is unused; no user-adjustable calibration in current UI.

## Operational interpretation
Establish baseline on unoccupied channel. Speech fluctuates; individual samples or final frame need not match integrated recording SNR. WSJT-X shares reference bandwidth convention only. Do not advertise laboratory accuracy or guaranteed speech identification.
