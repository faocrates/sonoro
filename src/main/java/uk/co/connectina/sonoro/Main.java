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

import javafx.application.Application;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.scene.Scene;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.layout.*;
import javafx.stage.Stage;

import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.Line;
import javax.sound.sampled.Mixer;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;
import java.util.Locale;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class Main extends Application {

    public static final ObservableList<Image> ICONS = FXCollections.observableArrayList(
        new Image(Main.class.getResourceAsStream("/image/sonoro-256.png")),
        new Image(Main.class.getResourceAsStream("/image/sonoro-128.png")),
        new Image(Main.class.getResourceAsStream("/image/sonoro-64.png")),
        new Image(Main.class.getResourceAsStream("/image/sonoro-48.png")),
        new Image(Main.class.getResourceAsStream("/image/sonoro-32.png")),
        new Image(Main.class.getResourceAsStream("/image/sonoro-16.png")));
    private static final double HISTORY_WINDOW_SECONDS = 30.0;

    private BorderPane rootPane;
    private MainController mainController;
    private final Label snr = new Label("-- dB");
    private final Label noise = new Label("Noise: -- dBFS");
    private final Label signal = new Label("Signal: -- dBFS");
    private final Label status = new Label("Stopped");
    private final Label duration = new Label("Signal duration: 00:00");
    private final Label maximum = new Label("Maximum SNR: -- dB");
    private final Label minimum = new Label("Minimum SNR: -- dB");
    private final Label average = new Label("Average SNR: -- dB");

    private LineChart<Number, Number> history;
    private LineChart<Number, Number> spectrum;
    private final XYChart.Series<Number, Number> historySeries = new XYChart.Series<>();
    private final XYChart.Series<Number, Number> spectrumSeries = new XYChart.Series<>();
    private AudioWorker worker;
    private NumberAxis historyTimeAxis;
    private long historyFrameCount;
    private long signalStartFrame = -1;
    private long measurementFrames;
    private double snrSum;
    private double minimumSnr = Double.POSITIVE_INFINITY;
    private double maximumSnr = Double.NEGATIVE_INFINITY;
    private static Stage mainStage;
    private static final Logger LOGGER = LogManager.getLogger();
    private static final Properties BUILD_INFO = loadBuildInfo();
    public static final String APP_DATE = BUILD_INFO.getProperty("app.date", "unknown");
    public static final String APP_BUILD = BUILD_INFO.getProperty("app.build", "0");
    public static final String APP_VERSION = BUILD_INFO.getProperty("app.version", "unknown");

    private static Properties loadBuildInfo() {
        Properties properties = new Properties();
        try (InputStream input = Main.class.getResourceAsStream("/version.properties")) {
            if (input != null) {
                properties.load(input);
            } else {
                LOGGER.warn("Build information resource not found: version.properties");
            }
        } catch (IOException e) {
            LOGGER.warn("Unable to read build information", e);
        }
        return properties;
    }
    public final static String JAVAFX_VERSION = "25.3";

    public static Stage getStage() {
        return mainStage;
    }

    @Override
    public void start(Stage stage) {
        stage.getIcons().addAll(ICONS);
        String strongStyle = "-fx-font-weight:bold;";
        snr.setStyle("-fx-font-size:46px;-fx-font-weight:bold;");
        maximum.setStyle(strongStyle);
        minimum.setStyle(strongStyle);
        average.setStyle(strongStyle);
        Label titleLabel = new Label("Audio SNR");
        titleLabel.setStyle("-fx-font-size:16px;-fx-font-weight:bold;");

        VBox meter = new VBox(8,
                titleLabel, snr, duration, noise, signal, status,
                maximum, minimum, average,
                new Label("Reference bandwidth: 2500 Hz"),
                new Label("Measurement band: 100–2600 Hz"));
        meter.setPadding(new Insets(15));
        meter.setPrefWidth(330);
        meter.setMinWidth(250);

        NumberAxis timeAxis = new NumberAxis(0, HISTORY_WINDOW_SECONDS, 5);
        NumberAxis snrAxis = new NumberAxis(-40, 50, 10);
        timeAxis.setLabel("Time (seconds)");
        timeAxis.setAutoRanging(false);
        historyTimeAxis = timeAxis;
        snrAxis.setLabel("SNR (dB)");
        history = new LineChart<>(timeAxis, snrAxis);
        history.setTitle("SNR history");
        history.setAnimated(false);
        history.setCreateSymbols(false);
        history.setLegendVisible(false);
        history.getData().add(historySeries);

        NumberAxis frequencyAxis = new NumberAxis(0, 4000, 500);
        NumberAxis psdAxis = new NumberAxis(-130, 0, 10);
        frequencyAxis.setLabel("Audio frequency (Hz)");
        psdAxis.setLabel("PSD (dBFS/Hz)");
        spectrum = new LineChart<>(frequencyAxis, psdAxis);
        spectrum.setTitle("Input spectrum");
        spectrum.setAnimated(false);
        spectrum.setCreateSymbols(false);
        spectrum.setLegendVisible(false);
        spectrum.getData().add(spectrumSeries);

        VBox charts = new VBox(5, history, spectrum);
        VBox.setVgrow(history, Priority.ALWAYS);
        VBox.setVgrow(spectrum, Priority.ALWAYS);
        charts.setMinWidth(420);

        SplitPane content = new SplitPane(meter, charts);
        content.setOrientation(Orientation.HORIZONTAL);
        content.setDividerPositions(0.27);
        content.setMinWidth(650);

        FXMLLoader loader = new FXMLLoader(Main.class.getResource("/fxml/main.fxml"));
        try {
            rootPane = loader.load();
        } catch (IOException e) {
            LOGGER.error("FXML loading failed.", e);
            throw new RuntimeException(e);
        }
        mainController = loader.getController();
        mainController.setMain(this);

        mainController.getMainPane().setCenter(content);
        stage.setScene(new Scene(rootPane, 1250, 800));
        stage.setTitle("Sonoro");
        mainStage = stage;

        stage.show();
    }

    void onResetAction() {
        resetMeasurementState();
        historyFrameCount = 0;
        historySeries.getData().clear();
        spectrumSeries.getData().clear();
        historyTimeAxis.setLowerBound(0);
        historyTimeAxis.setUpperBound(HISTORY_WINDOW_SECONDS);
        status.setText("Reset — allow approximately 8 seconds to establish the noise reference");
    }

    void onStopAction() {
        if (worker != null) worker.shutdown();
        status.setText("Stopped");
    }

    void onStartAction(String inputSource) {
            resetMeasurementState();
            historyFrameCount = 0;
            historySeries.getData().clear();
            spectrumSeries.getData().clear();
            historyTimeAxis.setLowerBound(0);
            historyTimeAxis.setUpperBound(HISTORY_WINDOW_SECONDS);
            worker = new AudioWorker(inputSource, this);
            worker.start();

    }

    private void resetMeasurementState() {
        signalStartFrame = -1;
        measurementFrames = 0;
        snrSum = 0.0;
        minimumSnr = Double.POSITIVE_INFINITY;
        maximumSnr = Double.NEGATIVE_INFINITY;
        snr.setText("-- dB");
        duration.setText("Signal duration: 00:00");
        minimum.setText("Minimum SNR: -- dB");
        maximum.setText("Maximum SNR: -- dB");
        average.setText("Average SNR: -- dB");
        noise.setText("Noise: -- dBFS");
        signal.setText("Signal: -- dBFS");
    }

    void onRefreshAction(ComboBox<String> input) {
        input.getItems().clear();
        for (Mixer.Info mixerInfo : AudioSystem.getMixerInfo()) {
            try {
                Mixer mixer = AudioSystem.getMixer(mixerInfo);
                for (Line.Info lineInfo : mixer.getTargetLineInfo()) {
                    if (lineInfo instanceof DataLine.Info) {
                        input.getItems().add(mixerInfo.getName());
                        break;
                    }
                }
            } catch (Exception ignored) {
                // Ignore unavailable audio devices while enumerating inputs.
            }
        }
        if (!input.getItems().isEmpty()) input.getSelectionModel().selectFirst();
    }

    void update(SnrEngine.Result result, int ignored) {
        Platform.runLater(() -> {
            long frame = result.frameNumber();
            boolean detected = result.signalDetected();

            snr.setText(detected ? String.format(Locale.ROOT, "%+.1f dB", result.snr()) : "— dB");
            noise.setText(String.format(Locale.ROOT, "Noise: %.1f dBFS | VAD excess: %.1f dB",
                    result.noiseDb(), result.excessDb()));
            signal.setText(String.format(Locale.ROOT, "Signal: %s | VAD: %s | flatness %.2f",
                    detected ? String.format(Locale.ROOT, "%.1f dBFS", result.signalDb()) : "—",
                    result.voice() ? "VOICE" : "NO VOICE", result.spectralFlatness()));
            status.setText(result.ready() ? ""
                    : "Establishing noise reference (approximately 8 seconds)…");

            updateMeasurementStatistics(result, frame, detected);
            updateHistory(result);

            spectrumSeries.getData().clear();
            double[] spectrumData = result.spectrum();
            for (int bin = 1; bin < spectrumData.length; bin++) {
                double frequency = bin * Dsp.binHz();
                if (frequency <= 4000) {
                    spectrumSeries.getData().add(new XYChart.Data<>(frequency, spectrumData[bin]));
                }
            }
        });
    }

    private void updateMeasurementStatistics(SnrEngine.Result result, long frame, boolean detected) {
        if (!detected) {
            signalStartFrame = -1;
            measurementFrames = 0;
            snrSum = 0.0;
            minimumSnr = Double.POSITIVE_INFINITY;
            maximumSnr = Double.NEGATIVE_INFINITY;
            duration.setText("Signal duration: 00:00");
            maximum.setText("Maximum SNR: -- dB");
            minimum.setText("Minimum SNR: -- dB");
            average.setText("Average SNR: -- dB");
            return;
        }

        if (signalStartFrame < 0) signalStartFrame = frame;
        double value = result.snr();
        measurementFrames++;
        snrSum += value;
        minimumSnr = Math.min(minimumSnr, value);
        maximumSnr = Math.max(maximumSnr, value);

        long elapsedFrames = Math.max(1, frame - signalStartFrame + 1);
        long elapsedSeconds = Math.round(elapsedFrames * Dsp.HOP_SIZE / (double) Dsp.SAMPLE_RATE);
        duration.setText("Signal duration: " + String.format(Locale.ROOT, "%02d:%02d",
                elapsedSeconds / 60, elapsedSeconds % 60));
        maximum.setText(String.format(Locale.ROOT, "Maximum SNR: %+.1f dB", maximumSnr));
        minimum.setText(String.format(Locale.ROOT, "Minimum SNR: %+.1f dB", minimumSnr));
        average.setText(String.format(Locale.ROOT, "Average SNR: %+.1f dB", snrSum / measurementFrames));
    }

    private void updateHistory(SnrEngine.Result result) {
        double elapsedSeconds = historyFrameCount++ * Dsp.HOP_SIZE / (double) Dsp.SAMPLE_RATE;
        double frameSeconds = Dsp.HOP_SIZE / (double) Dsp.SAMPLE_RATE;
        double chartTime = Math.min(elapsedSeconds, HISTORY_WINDOW_SECONDS);
        if (elapsedSeconds > HISTORY_WINDOW_SECONDS) {
            for (XYChart.Data<Number, Number> point : historySeries.getData()) {
                point.setXValue(point.getXValue().doubleValue() - frameSeconds);
            }
        }
        historySeries.getData().add(new XYChart.Data<>(chartTime,
                result.signalDetected() ? result.snr() : Double.NaN));
        while (!historySeries.getData().isEmpty()
                && historySeries.getData().get(0).getXValue().doubleValue() < 0.0) {
            historySeries.getData().remove(0);
        }
    }

    void error(String message) {
        Platform.runLater(() -> status.setText("Error: " + message));
    }

    public static void showErrorDialog(String message) {
        showErrorDialog(null, message);
    }

    public static void showErrorDialog(String header, String message) {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.ERROR);

            alert.setTitle("Error");
            alert.setHeaderText(header != null ? header : "Error");
            alert.setContentText(message);

            alert.showAndWait();
        });
    }

    @Override
    public void stop() {
        if (worker != null) worker.shutdown();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
