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
import org.w3c.dom.Element;
import javax.imageio.ImageIO;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.InputStream;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class UiResourcesTest {
    @Test
    void fxmlTranslationKeysResolveForEveryLanguage() throws Exception {
        var factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        for (String fxml : List.of("main", "settings", "about")) {
            try (InputStream stream = getClass().getResourceAsStream("/fxml/" + fxml + ".fxml")) {
                assertNotNull(stream, fxml);
                var document = factory.newDocumentBuilder().parse(stream);
                var elements = document.getElementsByTagName("*");
                for (int i = 0; i < elements.getLength(); i++) {
                    Element element = (Element) elements.item(i);
                    var attributes = element.getAttributes();
                    for (int j = 0; j < attributes.getLength(); j++) {
                        String value = attributes.item(j).getNodeValue();
                        if (value.startsWith("%")) {
                            String key = value.substring(1);
                            for (PreferUtils.Language language : PreferUtils.Language.values()) {
                                assertFalse(I18NUtils.forLocale(language.locale()).getString(key).isBlank(), key);
                            }
                        }
                    }
                }
            }
        }
    }

    @Test
    void themedToolbarAndDialogIconsExistHaveExpectedSizeAndContrast() throws Exception {
        for (String theme : List.of("light", "dark")) {
            for (String icon : List.of("play", "square", "rotate-ccw", "sliders-horizontal", "refresh-ccw")) {
                verifyIcon(theme, "medium", icon, 24);
            }
            for (String icon : List.of("check", "circle-x")) {
                verifyIcon(theme, "small", icon, 16);
            }
        }
        for (String css : List.of("dark_modena", "light_modena", "sonoro_dark", "about")) {
            assertNotNull(getClass().getResource("/theme/" + css + ".css"), css);
        }
    }

    @Test
    void settingsButtonHasLocalisedTextAndAboutArtworkMatchesBackground() throws Exception {
        var factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        try (InputStream stream = getClass().getResourceAsStream("/fxml/main.fxml")) {
            assertNotNull(stream);
            var elements = factory.newDocumentBuilder().parse(stream).getElementsByTagName("Button");
            Element settings = null;
            for (int i = 0; i < elements.getLength(); i++) {
                Element element = (Element) elements.item(i);
                if ("settingsButton".equals(element.getAttributeNS("http://javafx.com/fxml/1", "id"))) {
                    settings = element;
                    break;
                }
            }
            assertNotNull(settings);
            assertEquals("%app.menu.settings", settings.getAttribute("text"));
        }
        try (InputStream stream = getClass().getResourceAsStream("/image/sonoro-about.png")) {
            assertNotNull(stream);
            var artwork = ImageIO.read(stream);
            int gold = 0xffe5c059;
            assertEquals(gold, artwork.getRGB(0, 0));
            assertEquals(gold, artwork.getRGB(artwork.getWidth() - 1, 0));
            assertEquals(gold, artwork.getRGB(0, artwork.getHeight() - 1));
            assertEquals(gold, artwork.getRGB(artwork.getWidth() - 1, artwork.getHeight() - 1));
        }
    }

    @Test
    void aboutUsesPicondoArtworkDimensionsAndProportionalScaling() throws Exception {
        var factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        try (InputStream stream = getClass().getResourceAsStream("/fxml/about.fxml")) {
            assertNotNull(stream);
            var document = factory.newDocumentBuilder().parse(stream);
            assertFalse(document.getDocumentElement().hasAttribute("prefHeight"));
            var panes = document.getElementsByTagName("StackPane");
            Element artwork = null;
            for (int i = 0; i < panes.getLength(); i++) {
                Element pane = (Element) panes.item(i);
                if ("about-artwork".equals(pane.getAttribute("styleClass"))) {
                    artwork = pane;
                    break;
                }
            }
            assertNotNull(artwork);
            assertEquals("500.0", artwork.getAttribute("prefWidth"));
            assertEquals("400.0", artwork.getAttribute("prefHeight"));
        }
        try (InputStream stream = getClass().getResourceAsStream("/theme/about.css")) {
            assertNotNull(stream);
            String css = new String(stream.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            assertTrue(css.contains("-fx-background-size: contain;"));
            assertTrue(css.contains("-fx-background-position: center top;"));
        }
    }

    private void verifyIcon(String theme, String size, String name, int expectedSize) throws Exception {
        String path = "/image/" + theme + "/" + size + "/" + name + ".png";
        try (InputStream stream = getClass().getResourceAsStream(path)) {
            assertNotNull(stream, path);
            var image = ImageIO.read(stream);
            assertNotNull(image, path);
            assertEquals(expectedSize, image.getWidth(), path);
            assertEquals(expectedSize, image.getHeight(), path);
            long brightness = 0;
            int count = 0;
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    int pixel = image.getRGB(x, y);
                    if ((pixel >>> 24) >= 220) {
                        brightness += ((pixel >> 16) & 255) + ((pixel >> 8) & 255) + (pixel & 255);
                        count++;
                    }
                }
            }
            assertTrue(count > 0, path);
            double mean = brightness / (3.0 * count);
            assertTrue(theme.equals("dark") ? mean > 150 : mean < 100, path);
        }
    }
}
