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

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/** Resolves and prepares per-user application logs before Log4j is initialised. */
public final class LogPathUtils {

    private static final String LOG_DIR_PROPERTY = "sonoro.log.dir";

    private LogPathUtils() {
    }

    public static Path getLogDirectory() {
        return resolveLogDirectory(System.getProperty("os.name"),
                Path.of(System.getProperty("user.home")),
                System.getenv("APPDATA"), System.getenv("XDG_DATA_HOME"));
    }

    static Path resolveLogDirectory(String osName, Path home, String appData, String xdgDataHome) {
        String os = osName.toLowerCase(Locale.ROOT);
        if (os.startsWith("windows")) {
            Path roaming = appData == null || appData.isBlank()
                    ? home.resolve("AppData/Roaming") : Path.of(appData);
            return roaming.resolve("Sonoro/logs");
        }
        if (os.startsWith("linux")) {
            Path data = xdgDataHome == null || xdgDataHome.isBlank()
                    ? home.resolve(".local/share") : Path.of(xdgDataHome);
            if (!data.isAbsolute()) data = home.resolve(".local/share");
            return data.resolve("sonoro/logs");
        }
        if (os.startsWith("mac") || os.startsWith("darwin")) {
            return home.resolve("Library/Logs/Sonoro");
        }
        return home.resolve(".sonoro/logs");
    }

    public static void initialiseLogPath() {
        String override = System.getProperty(LOG_DIR_PROPERTY);
        Path directory = override == null || override.isBlank()
                ? getLogDirectory() : Path.of(override);
        try {
            Files.createDirectories(directory.resolve("archive"));
        } catch (IOException e) {
            // Logging must not prevent the meter from starting.
            System.err.println("Cannot create Sonoro log directory " + directory + ": " + e);
            directory = Path.of(System.getProperty("user.home"), ".sonoro", "logs");
            try {
                Files.createDirectories(directory.resolve("archive"));
            } catch (IOException fallbackError) {
                System.err.println("Cannot create fallback Sonoro log directory "
                        + directory + ": " + fallbackError);
            }
        }
        System.setProperty(LOG_DIR_PROPERTY, directory.toAbsolutePath().toString());
    }
}
