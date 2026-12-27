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
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LogPathUtilsTest {

    @TempDir
    Path home;

    @Test
    void windowsUsesRoamingAppData() {
        Path roaming = home.resolve("custom-roaming");
        assertEquals(roaming.resolve("Sonoro/logs"),
                LogPathUtils.resolveLogDirectory("Windows 11", home, roaming.toString(), null));
    }

    @Test
    void windowsFallsBackToProfileRoamingDirectory() {
        Path expected = home.resolve("AppData/Roaming/Sonoro/logs");
        assertEquals(expected, LogPathUtils.resolveLogDirectory("Windows 10", home, null, null));
        assertEquals(expected, LogPathUtils.resolveLogDirectory("Windows 10", home, " ", null));
    }

    @Test
    void linuxUsesXdgDataHome() {
        Path data = home.resolve("custom-data");
        assertEquals(data.resolve("sonoro/logs"),
                LogPathUtils.resolveLogDirectory("Linux", home, null, data.toString()));
    }

    @Test
    void linuxFallsBackToLocalShare() {
        Path expected = home.resolve(".local/share/sonoro/logs");
        assertEquals(expected, LogPathUtils.resolveLogDirectory("Linux", home, null, null));
        assertEquals(expected, LogPathUtils.resolveLogDirectory("Linux", home, null, ""));
        assertEquals(expected, LogPathUtils.resolveLogDirectory("Linux", home, null, "relative"));
    }

    @Test
    void macUsesLibraryLogs() {
        assertEquals(home.resolve("Library/Logs/Sonoro"),
                LogPathUtils.resolveLogDirectory("Mac OS X", home, null, null));
    }

    @Test
    void otherPlatformsUseHiddenSonoroDirectory() {
        assertEquals(home.resolve(".sonoro/logs"),
                LogPathUtils.resolveLogDirectory("Other", home, null, null));
    }
}
