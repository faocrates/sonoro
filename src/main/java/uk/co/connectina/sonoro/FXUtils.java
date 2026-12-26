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

import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.Parent;
import javafx.collections.ObservableList;
import javafx.scene.image.Image;
import javafx.scene.layout.Pane;
import javafx.scene.text.Font;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;

public final class FXUtils {
    private static final String DARK_CSS = resource("/theme/dark_modena.css");
    private static final String LIGHT_CSS = resource("/theme/light_modena.css");
    private static final String DARK_CHART_CSS = resource("/theme/sonoro_dark.css");

    private FXUtils() {}

    public static FXMLLoader loadFXML(String fxml) throws IOException {
        FXMLLoader loader = new FXMLLoader(Main.class.getResource("/fxml/" + fxml + ".fxml"), I18NUtils.getBundle());
        loader.load();
        return loader;
    }

    public static void loadFonts() {
        for (String name : new String[]{"Ubuntu-Regular", "Ubuntu-Bold", "UbuntuMono-Regular", "UbuntuMono-Bold"}) {
            try (InputStream stream = Main.class.getResourceAsStream("/font/" + name + ".ttf")) {
                if (stream != null) Font.loadFont(stream, 13);
            } catch (IOException e) {
                throw new IllegalStateException("Could not load bundled font " + name, e);
            }
        }
    }

    public static void applyTheme(Scene scene) {
        applyTheme(scene.getStylesheets());
    }

    public static void applyTheme(Parent parent) {
        applyTheme(parent.getStylesheets());
    }

    private static void applyTheme(ObservableList<String> stylesheets) {
        stylesheets.removeAll(DARK_CSS, LIGHT_CSS, DARK_CHART_CSS);
        if (PreferUtils.getBool(PreferUtils.DARK_THEME)) {
            stylesheets.addAll(DARK_CSS, DARK_CHART_CSS);
        } else {
            stylesheets.add(LIGHT_CSS);
        }
    }

    private static String resource(String path) {
        return Objects.requireNonNull(Main.class.getResource(path), path).toExternalForm();
    }

    private static Image getImage(String size, String image) {
        String theme = PreferUtils.getBool(PreferUtils.DARK_THEME) ? "dark" : "light";
        return new Image(resource("/image/" + theme + "/" + size + "/" + image + ".png"));
    }

    public static Image getMediumImage(String image) { return getImage("medium", image); }
    public static Image getSmallImage(String image) { return getImage("small", image); }

    public static Stage createDialog(Stage owner, Pane pane, String title) {
        Stage stage = new Stage();
        stage.getIcons().addAll(Main.ICONS);
        stage.initModality(Modality.WINDOW_MODAL);
        stage.initOwner(owner);
        stage.setTitle(title);
        stage.setScene(new Scene(pane));
        applyTheme(stage.getScene());
        return stage;
    }
}
