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
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Properties;
import java.util.ResourceBundle;

import static org.junit.jupiter.api.Assertions.*;

class I18NUtilsTest {
    private static Properties read(String suffix) throws Exception {
        Properties props = new Properties();
        try (InputStream stream = I18NUtilsTest.class.getResourceAsStream("/i18n/messages" + suffix + ".properties")) {
            assertNotNull(stream);
            try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                props.load(reader);
            }
        }
        return props;
    }

    @Test
    void everyLanguageHasExactlyTheSameNonemptyKeys() throws Exception {
        Properties english = read("");
        for (PreferUtils.Language language : PreferUtils.Language.values()) {
            String suffix = language == PreferUtils.Language.ENGLISH ? "" : "_" + language.locale().getLanguage();
            Properties translated = read(suffix);
            assertEquals(english.keySet(), translated.keySet(), language.tag());
            assertTrue(translated.values().stream().allMatch(value -> !value.toString().isBlank()));
            ResourceBundle bundle = I18NUtils.forLocale(language.locale());
            assertEquals(translated.getProperty("main.start"), bundle.getString("main.start"));
        }
    }

    @Test
    void translatedDynamicTextHasCompatibleFormatArguments() {
        for (PreferUtils.Language language : PreferUtils.Language.values()) {
            ResourceBundle bundle = I18NUtils.forLocale(language.locale());
            String noise = String.format(Locale.ROOT, bundle.getString("meter.noise_live"), -65.0, 3.5);
            assertTrue(noise.contains("-65.0") && noise.contains("3.5"));
            String signal = String.format(Locale.ROOT, bundle.getString("meter.signal_live"),
                    "-50.0 dBFS", bundle.getString("meter.voice"), 0.42);
            assertTrue(signal.contains("-50.0 dBFS") && signal.contains("0.42"));
            for (String key : new String[]{"meter.duration", "meter.minimum", "meter.maximum", "meter.average",
                    "meter.noise", "meter.signal", "main.source", "main.error", "about.copyright"}) {
                assertTrue(String.format(Locale.ROOT, bundle.getString(key), "VALUE").contains("VALUE"), key);
            }
            assertTrue(String.format(Locale.ROOT, bundle.getString("about.build"), "DATE", "BUILD").contains("BUILD"));
        }
    }

    @Test
    void unknownLocaleFallsBackToEnglish() {
        assertEquals("Start", I18NUtils.forLocale(Locale.JAPANESE).getString("main.start"));
    }
}
