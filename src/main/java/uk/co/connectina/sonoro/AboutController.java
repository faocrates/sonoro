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

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.web.WebView;
import javafx.stage.Stage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.awt.*;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class AboutController implements Initializable {

    private static final Logger LOGGER = LogManager.getLogger();

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        nameVersionLabel.setText(String.format("%s %s", "Sonoro", Main.APP_VERSION));
        showLicence();

        int year = java.time.Year.now().getValue();
        String yearText = year > 2026 ? "2026-" + year : "2026";
        copyLabel.setText(I18NUtils.format("about.copyright", yearText));

        releaseDateLabel.setText(I18NUtils.format("about.build", Main.APP_DATE, Main.APP_BUILD));

        attriTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        nameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        aboutColumn.setCellValueFactory(new PropertyValueFactory<>("about"));

        sysTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        sysNameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        sysValueColumn.setCellValueFactory(new PropertyValueFactory<>("value"));

        // Custom cell factory for hyperlink in name column
        nameColumn.setCellFactory(col -> new TableCell<>() {

            private final Hyperlink link = new Hyperlink();

            {
                link.setOnAction(e -> {
                    Attribution attri = getTableRow().getItem();
                    if (attri != null) goToBrowserLink(attri.getLink());
                });
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    link.setText(item);
                    setGraphic(link);
                }
            }
        });

        attriTable.setItems(prepareAttributions());
        sysTable.setItems(prepareSystems());
    }

    private void showLicence() {
        try (InputStream eulaStream = getClass().getResourceAsStream("/LICENSE.html")) {

            if (eulaStream != null) {
                String eula = new String(eulaStream.readAllBytes(), StandardCharsets.UTF_8);
                if (PreferUtils.getBool(PreferUtils.DARK_THEME)) {
                    eula = eula.replace("</head>", "<style>body{background:#1e1e2e;color:#cdd6f4;}"
                            + "a{color:#89b4fa;}</style></head>");
                }
                licView.getEngine().loadContent(eula);
            }
        } catch (IOException e) {
            LOGGER.error(e.getMessage(), e);
        }
    }
    public ObservableList<Attribution> prepareAttributions() {
        ObservableList<Attribution> attris = FXCollections.observableArrayList();

        attris.addAll(new Attribution("Catppuccin", I18NUtils.get("about.credit.theme"), "https://catppuccin.com/"),
                new Attribution("Flaticon", I18NUtils.get("about.credit.owl"), "https://www.flaticon.com/free-icon/owl_616617"),
                new Attribution("Flaticon", I18NUtils.get("about.credit.vibration"), "https://www.flaticon.com/free-icon/music_13943483"),
                new Attribution("Lucide", I18NUtils.get("about.credit.icons"), "https://lucide.dev"),
                new Attribution("Ubuntu", I18NUtils.get("about.credit.font"), "https://ubuntu.com/legal/font-licence"),
                new Attribution("Java", I18NUtils.get("about.credit.java"), "https://www.graalvm.org/"),
                new Attribution("JavaFX", I18NUtils.get("about.credit.javafx"), "https://openjfx.io/"),
                new Attribution("Log4J2", I18NUtils.get("about.credit.log"), "https://github.com/apache/logging-log4j2")
                );

        return attris;
    }

    public ObservableList<System> prepareSystems() {
        java.util.List<String> keys = new ArrayList<>();
        Collections.addAll(keys,
                "java.home",
                "java.vendor",
                "java.vendor.version",
                "java.version",
                "java.version.date",
                "javafx.version",
                "os.arch",
                "os.name",
                "os.version",
                "sonoro.memory.heap.total",
                "sonoro.memory.heap.used",
                "sonoro.version",
                "user.country",
                "user.home",
                "user.language",
                "user.name",
                "user.timezone");

        ObservableList<System> systems = FXCollections.observableArrayList();

        Properties properties = java.lang.System.getProperties();

        for (String key : keys) {
            String value = null;
            if (key.equals("javafx.version")) {
                value = java.lang.System.getProperty("javafx.version", Main.JAVAFX_VERSION);
            } else if (key.equals("sonoro.memory.heap.used")) {
                value = getUsedMemory();
            } else if (key.equals("sonoro.memory.heap.total")) {
                value = getTotalMemory();
            } else if (key.equals("sonoro.version")) {
                value = Main.APP_VERSION;
            } else {
                value = properties.getProperty(key);
            }

            if (value != null) {
                systems.add(new System(key, value));
            }
        }

        return systems;
    }

    private void goToBrowserLink(String linkUrl) {
        Thread.startVirtualThread(() -> {
            if (Desktop.isDesktopSupported()) {
                try {
                    Desktop.getDesktop().browse(new URI(linkUrl));
                } catch (IOException | URISyntaxException ex) {
                    LOGGER.error(ex.getMessage(), ex);
                }
            }
        });
    }

    private static String getUsedMemory() {
        String value;
        Runtime rt = Runtime.getRuntime();

        long total = rt.totalMemory();   // bytes the JVM has allocated
        long free  = rt.freeMemory();    // bytes unused inside the allocated heap
        long used  = total - free;       // actual used memory

        double usedMB = used / (1024.0 * 1024.0);

        value = String.format("%,.1fMB", usedMB);
        return value;
    }

    private static String getTotalMemory() {
        String value;
        Runtime rt = Runtime.getRuntime();

        long total = rt.totalMemory();   // bytes the JVM has allocated

        double totalMB = total / (1024.0 * 1024.0);

        value = String.format("%,.1fMB", totalMB);
        return value;
    }

    public void setStage(Stage stage) {
        stage.setMinWidth(500);
        stage.setMinHeight(460);
    }

    public static class System {

        private StringProperty name;
        private StringProperty value;

        public System() {
            this.name = new SimpleStringProperty("");
            this.value = new SimpleStringProperty("");
        }

        public System(String name, String value) {
            this.name = new SimpleStringProperty(name);
            this.value = new SimpleStringProperty(value);
        }

        public StringProperty nameProperty() { return name; }
        public StringProperty valueProperty() { return value; }

        public String getName() {
            return name.get();
        }

        public String getValue() {
            return value.get();
        }
    }

    public static class Attribution {

        private StringProperty name;
        private StringProperty about;
        private StringProperty link;

        public Attribution() {
            this.name = new SimpleStringProperty("");
            this.about = new SimpleStringProperty("");
            this.link = new SimpleStringProperty("");
        }

        public Attribution(String name, String about, String link) {
            this.name = new SimpleStringProperty(name);
            this.about = new SimpleStringProperty(about);
            this.link = new SimpleStringProperty(link);
        }

        public StringProperty nameProperty() { return name; }
        public StringProperty aboutProperty() { return about; }
        public StringProperty linkProperty() { return link; }

        public String getLink() {
            return link.get();
        }

        public String getName() {
            return name.get();
        }

        public String getAbout() {
            return about.get();
        }
    }

    @FXML
    private WebView licView;
    @FXML
    private TableColumn<Attribution, String> nameColumn;
    @FXML
    private TableColumn<Attribution, String> aboutColumn;
    @FXML
    private TableView<Attribution> attriTable;
    @FXML
    private TableColumn<System, String> sysNameColumn;
    @FXML
    private TableColumn<System, String> sysValueColumn;
    @FXML
    private TableView<System> sysTable;
    @FXML
    private Label nameVersionLabel;
    @FXML
    private Label copyLabel;
    @FXML
    private Label releaseDateLabel;
}
