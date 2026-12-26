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
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.util.List;

public class MainController {
    private static final Logger LOGGER = LogManager.getLogger();
    private Main main;
    private String inputSource;
    private boolean running;
    private boolean stopping;

    @FXML private Button startButton;
    @FXML private Button stopButton;
    @FXML private Button settingsButton;
    @FXML private ImageView startImage;
    @FXML private ImageView stopImage;
    @FXML private ImageView resetImage;
    @FXML private ImageView settingsImage;
    @FXML private Label sourceLabel;
    @FXML private BorderPane mainPane;
    @FXML private BorderPane rootPane;

    @FXML
    private void initialize() {
        setupImages();
        stopButton.setDisable(true);
    }

    private void setupImages() {
        startImage.setImage(FXUtils.getMediumImage("play"));
        stopImage.setImage(FXUtils.getMediumImage("square"));
        resetImage.setImage(FXUtils.getMediumImage("rotate-ccw"));
        settingsImage.setImage(FXUtils.getMediumImage("sliders-horizontal"));
    }

    public void setMain(Main main) {
        this.main = main;
        applyPreferences();
    }

    private void applyPreferences() {
        List<String> available = AudioSources.discover();
        if (!running) inputSource = PreferUtils.resolveAudioSource(PreferUtils.getAudioSource(), available);
        updateSourceState(available);
    }

    private void updateSourceState(List<String> available) {
        boolean present = inputSource != null && available.contains(inputSource);
        String name = inputSource == null || inputSource.isBlank() ? I18NUtils.get("settings.audio.none")
                : inputSource + (present || running ? "" : " — " + I18NUtils.get("settings.audio.unavailable"));
        sourceLabel.setText(I18NUtils.format("main.source", name));
        sourceLabel.getTooltip().setText(sourceLabel.getText());
        startButton.setDisable(running || !present);
        stopButton.setDisable(!running || stopping);
    }

    @FXML
    private void onSettingsAction() {
        try {
            FXMLLoader loader = FXUtils.loadFXML("settings");
            Stage stage = FXUtils.createDialog(main.getStage(), loader.getRoot(), I18NUtils.get("settings.title"));
            SettingsController controller = loader.getController();
            controller.setStage(stage, inputSource, running);
            stage.setMinWidth(540);
            stage.showAndWait();
            if (controller.isApplied()) {
                FXUtils.applyTheme(rootPane.getScene());
                setupImages();
                applyPreferences();
            }
        } catch (IOException e) {
            LOGGER.error("FXML loading failed.", e);
            Main.showErrorDialog(main.getStage(), I18NUtils.get("app.fxml_load_error"), e.getMessage());
        }
    }

    @FXML
    private void onAboutAction() {
        try {
            FXMLLoader loader = FXUtils.loadFXML("about");
            Stage stage = FXUtils.createDialog(main.getStage(), loader.getRoot(), I18NUtils.get("about.about"));
            ((AboutController) loader.getController()).setStage(stage);
            stage.showAndWait();
        } catch (IOException e) {
            LOGGER.error("FXML loading failed.", e);
            Main.showErrorDialog(main.getStage(), I18NUtils.get("app.fxml_load_error"), e.getMessage());
        }
    }

    @FXML
    private void onExitAction() {
        main.handleCloseRequest();
    }

    @FXML
    private void onStartAction() {
        List<String> available = AudioSources.discover();
        if (!running && available.contains(inputSource)) {
            main.onStartAction(inputSource);
            running = true;
        }
        updateSourceState(available);
    }

    @FXML
    private void onStopAction() {
        stopping = true;
        stopButton.setDisable(true);
        main.onStopAction();
    }

    void onCaptureStopped() {
        running = false;
        stopping = false;
        updateSourceState(AudioSources.discover());
    }

    @FXML
    private void onResetAction() {
        main.onResetAction();
    }

    public BorderPane getMainPane() { return mainPane; }
}
