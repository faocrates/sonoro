# Product brief

## Vision
Sonoro is an open-source desktop tool for amateur radio operators who want a quantitative complement to traditional RST reporting of received SSB voice. Inspired by digital-mode SNR reporting, it lets operators describe an estimated audio-domain SNR in dB, compare antennas and investigate propagation and receive conditions.

## Users and outcomes
- Everyday SSB operator: select the radio audio input, establish the noise reference, observe a live and maximum SNR during a transmission.
- Experimenter: compare setups under consistent receiver settings, observe noise and spectrum, understand variations during fading and speech pauses.
- Developer: maintain a transparent, deterministic measurement pipeline and reproducible tests without unnecessary dependencies.

## Boundaries
Not a calibrated RF S-meter, not a speech recognizer, not a digital-mode decoder, not a radio-control or logging tool. No guarantee of absolute accuracy or directly interchangeable WSJT-X readings. Receiver filtering, AGC, clipping, interference and propagation affect results. No telemetry or networking required for measurement. Standalone is the scope; potential Picondo embedding discussed previously is a separate project concern, not a current standalone feature.

## Success criteria
Reliable startup from a quiet interval, useful detection of weak signals, stable noise-only behaviour, gain-invariant estimates under ideal linear input scaling, clear display, responsive UI, and working Linux/Windows packages. No quantitative field accuracy target has been agreed.
