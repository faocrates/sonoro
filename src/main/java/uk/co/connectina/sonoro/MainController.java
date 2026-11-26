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

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Pane;
import javafx.stage.Modality;
import javafx.stage.Stage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;

public class MainController implements Initializable {

    private static final Logger LOGGER = LogManager.getLogger();
    private Main main;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        stopButton.setDisable(true);
    }

    public void onAboutAction() {
        Stage stage = new Stage();
        stage.getIcons().addAll(Main.ICONS);
        stage.initModality(Modality.WINDOW_MODAL);
        stage.initOwner(Main.getStage());
        Pane aboutPane;
        FXMLLoader loader = new FXMLLoader(Main.class.getResource("/fxml/about.fxml"));
        try {
            aboutPane = loader.load();
        } catch (IOException e) {
            LOGGER.error("FXML loading failed.", e);
            throw new RuntimeException(e);
        }

        stage.setTitle("About");
        stage.setScene(new Scene(aboutPane));
        stage.showAndWait();
    }

    public void setMain(Main main) {
        this.main = main;
        onRefreshAction();
    }

    public void onExitAction() {
        Platform.exit();
    }

    public void onRefreshAction() {
        main.onRefreshAction(sourceCombo);
    }

    public void onStartAction() {
        if (sourceCombo.getValue() != null) {
            main.onStartAction(sourceCombo.getValue());
            startButton.setDisable(true);
            stopButton.setDisable(false);
        }
    }

    public void onStopAction() {
        main.onStopAction();
        startButton.setDisable(false);
        stopButton.setDisable(true);
    }

    public void onResetAction() {
        main.onResetAction();
    }

    public BorderPane getMainPane() {
        return mainPane;
    }

    public BorderPane getRootPane() {
        return rootPane;
    }

    @FXML
    private Button refreshButton;
    @FXML
    private Button startButton;
    @FXML
    private Button stopButton;
    @FXML
    private Button resetButton;
    @FXML
    private Button aboutButton;
    @FXML
    private ComboBox<String> sourceCombo;
    @FXML
    private BorderPane mainPane;
    @FXML
    private BorderPane rootPane;

}
