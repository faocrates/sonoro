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

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

/** Sonoro-specific preferences, following Picondo's PreferUtils conventions. */
public final class PreferUtils {
    public static final String DARK_THEME = "DARK_THEME";
    public static final String LANG_TAG = "LANG_TAG";
    public static final String AUDIO_SOURCE = "AUDIO_SOURCE";

    public enum Language {
        ENGLISH("English", "en-GB"), GREEK("Ελληνικά", "el-GR"),
        ITALIAN("Italiano", "it-IT"), GERMAN("Deutsch", "de-DE"),
        SPANISH("Español", "es-ES"), FRENCH("Français", "fr-FR");

        private final String name;
        private final String tag;

        Language(String name, String tag) {
            this.name = name;
            this.tag = tag;
        }

        public String tag() { return tag; }
        public Locale locale() { return Locale.forLanguageTag(tag); }
        @Override public String toString() { return name; }

        public static Language fromTag(String tag) {
            return Arrays.stream(values()).filter(language -> language.tag.equalsIgnoreCase(tag))
                    .findFirst().orElse(ENGLISH);
        }
    }

    private static final Preferences preferences = Preferences.userRoot().node(PreferUtils.class.getPackageName() + ".Main");

    private PreferUtils() {}

    public static String get(String key, String defaultValue) {
        return preferences.get(key, defaultValue);
    }

    public static boolean getBool(String key) {
        return preferences.getBoolean(key, false);
    }

    public static Language getLanguage() {
        return Language.fromTag(get(LANG_TAG, Language.ENGLISH.tag()));
    }

    public static String getAudioSource() {
        return get(AUDIO_SOURCE, "");
    }

    /**
     * Keep a saved but temporarily unavailable input rather than silently
     * recording from a different device. On first run preserve the old
     * default of the first available input.
     */
    static String resolveAudioSource(String preferred, List<String> available) {
        if (preferred != null && !preferred.isBlank()) return preferred;
        return available.isEmpty() ? "" : available.getFirst();
    }

    public static void persist() throws BackingStoreException {
        preferences.flush();
    }

    public static void storeSettings(String source, boolean dark, Language language) throws BackingStoreException {
        storeSettings(preferences, source, dark, language);
    }

    // Explicit node for isolated tests; never modify the user's preferences.
    static void storeSettings(Preferences node, String source, boolean dark, Language language)
            throws BackingStoreException {
        String oldSource = node.get(AUDIO_SOURCE, null);
        String oldTheme = node.get(DARK_THEME, null);
        String oldLanguage = node.get(LANG_TAG, null);
        try {
            node.put(AUDIO_SOURCE, source == null ? "" : source);
            node.putBoolean(DARK_THEME, dark);
            node.put(LANG_TAG, language.tag());
            node.flush();
        } catch (BackingStoreException failure) {
            restore(node, AUDIO_SOURCE, oldSource);
            restore(node, DARK_THEME, oldTheme);
            restore(node, LANG_TAG, oldLanguage);
            try {
                node.flush();
            } catch (BackingStoreException rollbackFailure) {
                failure.addSuppressed(rollbackFailure);
            }
            throw failure;
        }
    }

    private static void restore(Preferences node, String key, String value) {
        if (value == null) node.remove(key); else node.put(key, value);
    }
}
