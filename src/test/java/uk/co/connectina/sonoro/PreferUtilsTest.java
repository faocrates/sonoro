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

import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.UUID;
import java.util.prefs.Preferences;

import static org.junit.jupiter.api.Assertions.*;

class PreferUtilsTest {

    @Test
    void supportedLanguagesAndFallback() {
        assertEquals(List.of("en-GB", "el-GR", "it-IT", "de-DE", "es-ES", "fr-FR"),
                java.util.Arrays.stream(PreferUtils.Language.values()).map(PreferUtils.Language::tag).toList());
        assertEquals(PreferUtils.Language.GREEK, PreferUtils.Language.fromTag("el-GR"));
        assertEquals(PreferUtils.Language.ENGLISH, PreferUtils.Language.fromTag("unknown"));
        assertEquals(PreferUtils.Language.ENGLISH, PreferUtils.Language.fromTag(null));
    }

    @Test
    void choosesFirstInputOnlyWhenNoPreferenceExists() {
        assertEquals("A", PreferUtils.resolveAudioSource("", List.of("A", "B")));
        assertEquals("B", PreferUtils.resolveAudioSource("B", List.of("A", "B")));
        assertEquals("Missing", PreferUtils.resolveAudioSource("Missing", List.of("A", "B")));
        assertEquals("Missing", PreferUtils.resolveAudioSource("Missing", List.of()));
        assertEquals("", PreferUtils.resolveAudioSource("", List.of()));
    }

    @Test
    void settingsRoundTripUsesIsolatedPreferencesNode() throws Exception {
        Preferences node = Preferences.userRoot().node("sonoro-tests/" + UUID.randomUUID());
        try {
            PreferUtils.storeSettings(node, "USB Audio", true, PreferUtils.Language.FRENCH);
            node.sync();
            assertEquals("USB Audio", node.get(PreferUtils.AUDIO_SOURCE, ""));
            assertTrue(node.getBoolean(PreferUtils.DARK_THEME, false));
            assertEquals("fr-FR", node.get(PreferUtils.LANG_TAG, ""));
            PreferUtils.storeSettings(node, null, false, PreferUtils.Language.ENGLISH);
            node.sync();
            assertEquals("", node.get(PreferUtils.AUDIO_SOURCE, "missing"));
            assertFalse(node.getBoolean(PreferUtils.DARK_THEME, true));
            assertEquals("en-GB", node.get(PreferUtils.LANG_TAG, ""));
        } finally {
            node.removeNode();
        }
    }
}
