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

import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Button;
import javafx.scene.image.ImageView;
import javafx.stage.Stage;

import java.util.List;
import java.util.prefs.BackingStoreException;

public class SettingsController {
    private Stage stage;
    private boolean running;
    private boolean applied;

    public boolean isApplied() { return applied; }

    @FXML private ComboBox<String> sourceCombo;
    @FXML private Button refreshButton;
    @FXML private CheckBox darkCheck;
    @FXML private ComboBox<PreferUtils.Language> langCombo;
    @FXML private Label sourceMessage;
    @FXML private Label sourceTitle;
    @FXML private Label languageTitle;
    @FXML private ImageView refreshImage;
    @FXML private ImageView okImage;
    @FXML private ImageView cancelImage;

    @FXML
    private void initialize() {
        sourceTitle.setLabelFor(sourceCombo);
        languageTitle.setLabelFor(langCombo);
        refreshImage.setImage(FXUtils.getMediumImage("refresh-ccw"));
        okImage.setImage(FXUtils.getSmallImage("check"));
        cancelImage.setImage(FXUtils.getSmallImage("circle-x"));
        darkCheck.setSelected(PreferUtils.getBool(PreferUtils.DARK_THEME));
        langCombo.getItems().setAll(PreferUtils.Language.values());
        langCombo.setValue(PreferUtils.getLanguage());
        sourceCombo.valueProperty().addListener((observable, oldValue, newValue) -> updateSourceMessage());
    }

    public void setStage(Stage stage, String source, boolean running) {
        this.stage = stage;
        this.running = running;
        refreshSources(source);
        sourceCombo.setDisable(running);
        refreshButton.setDisable(running);
        updateSourceMessage();
    }

    @FXML
    private void onRefreshAction() {
        refreshSources(sourceCombo.getValue());
    }

    private void refreshSources(String preferred) {
        List<String> sources = AudioSources.discover();
        sourceCombo.getItems().setAll(sources);
        String selected = PreferUtils.resolveAudioSource(preferred, sources);
        if (!selected.isBlank()) {
            // Show an unavailable saved source without substituting another one.
            if (!sources.contains(selected)) sourceCombo.getItems().add(selected);
            sourceCombo.setValue(selected);
        } else {
            sourceCombo.setValue(null);
        }
        availableSources = sources;
        updateSourceMessage();
    }

    private List<String> availableSources = List.of();

    private void updateSourceMessage() {
        String source = sourceCombo.getValue();
        String message = running ? I18NUtils.get("settings.audio.running")
                : source == null ? I18NUtils.get("settings.audio.none")
                : !availableSources.contains(source) ? I18NUtils.get("settings.audio.unavailable") : "";
        sourceMessage.setText(message);
    }

    @FXML
    private void onOKAction() {
        try {
            PreferUtils.storeSettings(sourceCombo.getValue(), darkCheck.isSelected(), langCombo.getValue());
            applied = true;
            stage.close();
        } catch (BackingStoreException | SecurityException | IllegalArgumentException e) {
            Main.showErrorDialog(stage, I18NUtils.get("settings.error_write_prefer"), e.getMessage());
        }
    }

    @FXML
    private void onCancelAction() {
        stage.close();
    }
}
