/*
 Sonoro - A software tool for estimating the audio-band signal-to-noise ratio of live receiver audio.
 Copyright (C) 2026  Dr Christos Bohoris

 This program is free software: you can redistribute it and/or modify
 it under the terms of the GNU General Public License as published by
 the Free Software Foundation, either version 3 of the License, or
 any later version.

 This program is distributed in the hope that it will be useful,
 but WITHOUT ANY WARRANTY; without even the implied warranty of
 MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 GNU General Public License for more details.

 You should have received a copy of the GNU General Public License
 along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package uk.co.connectina.sonoro;

import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Mixer;
import javax.sound.sampled.DataLine;
import java.util.ArrayList;
import java.util.List;

final class AudioSources {
    private AudioSources() {}

    static List<String> discover() {
        List<String> sources = new ArrayList<>();
        for (Mixer.Info info : AudioSystem.getMixerInfo()) {
            try {
                Mixer mixer = AudioSystem.getMixer(info); // NOPMD - provider-owned mixer; enumeration does not open it.
                for (var line : mixer.getTargetLineInfo()) {
                    if (line instanceof DataLine.Info) {
                        if (!sources.contains(info.getName())) sources.add(info.getName());
                        break;
                    }
                }
            } catch (Exception ignored) {
                // A mixer may disappear while enumerating devices.
            }
        }
        return sources;
    }
}
