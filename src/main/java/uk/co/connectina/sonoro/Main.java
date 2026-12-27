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

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;
import java.util.Locale;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class Main extends Application {

    private static final Logger LOGGER = initialiseLogger();

    private static Logger initialiseLogger() {
        LogPathUtils.initialiseLogPath();
        return LogManager.getLogger(Main.class);
    }

    public static final ObservableList<Image> ICONS = FXCollections.observableArrayList(
        new Image(Main.class.getResourceAsStream("/image/icon/sonoro-256.png")),
        new Image(Main.class.getResourceAsStream("/image/icon/sonoro-128.png")),
        new Image(Main.class.getResourceAsStream("/image/icon/sonoro-64.png")),
        new Image(Main.class.getResourceAsStream("/image/icon/sonoro-48.png")),
        new Image(Main.class.getResourceAsStream("/image/icon/sonoro-32.png")),
        new Image(Main.class.getResourceAsStream("/image/icon/sonoro-16.png")));
    private static final double HISTORY_WINDOW_SECONDS = 30.0;

    private BorderPane rootPane;
    private MainController mainController;
    private final Label snr = new Label();
    private final Label noise = new Label();
    private final Label signal = new Label();
    private final Label status = new Label();
    private final Label duration = new Label();
    private final Label maximum = new Label();
    private final Label minimum = new Label();
    private final Label average = new Label();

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
    private Stage mainStage;
    private boolean closing;
    private boolean stopping;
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

    public Stage getStage() {
        return mainStage;
    }

    @Override
    public void init() {
        LOGGER.info("Sonoro {} (build {}-{}) starting", APP_VERSION, APP_DATE, APP_BUILD);
        Locale locale = PreferUtils.getLanguage().locale();
        Locale.setDefault(locale);
        I18NUtils.initialise(locale);
    }

    @Override
    public void start(Stage stage) {
        mainStage = stage;
        FXUtils.loadFonts();
        stage.getIcons().addAll(ICONS);
        resetMeasurementState();
        status.setText(I18NUtils.get("main.stopped"));
        for (Label label : new Label[]{duration, noise, signal, status, maximum, minimum, average}) {
            label.setWrapText(true);
            label.setMaxWidth(Double.MAX_VALUE);
        }
        String strongStyle = "-fx-font-weight:bold;";
        snr.setStyle("-fx-font-size:46px;-fx-font-weight:bold;");
        maximum.setStyle(strongStyle);
        minimum.setStyle(strongStyle);
        average.setStyle(strongStyle);
        Label titleLabel = new Label(I18NUtils.get("meter.title"));
        titleLabel.setStyle("-fx-font-size:16px;-fx-font-weight:bold;");

        Label reference = new Label(I18NUtils.get("meter.reference"));
        reference.setWrapText(true);
        Label band = new Label(I18NUtils.get("meter.band"));
        band.setWrapText(true);
        VBox meter = new VBox(8, titleLabel, snr, duration, noise, signal, status,
                maximum, minimum, average, reference, band);
        meter.setPadding(new Insets(15));
        meter.setPrefWidth(330);
        meter.setMinWidth(250);

        NumberAxis timeAxis = new NumberAxis(0, HISTORY_WINDOW_SECONDS, 5);
        NumberAxis snrAxis = new NumberAxis(-40, 50, 10);
        timeAxis.setLabel(I18NUtils.get("chart.time"));
        timeAxis.setAutoRanging(false);
        historyTimeAxis = timeAxis;
        snrAxis.setLabel(I18NUtils.get("chart.snr"));
        history = new LineChart<>(timeAxis, snrAxis);
        history.setTitle(I18NUtils.get("chart.history"));
        history.setAnimated(false);
        history.setCreateSymbols(false);
        history.setLegendVisible(false);
        history.getData().add(historySeries);

        NumberAxis frequencyAxis = new NumberAxis(0, 4000, 500);
        NumberAxis psdAxis = new NumberAxis(-130, 0, 10);
        frequencyAxis.setLabel(I18NUtils.get("chart.frequency"));
        psdAxis.setLabel(I18NUtils.get("chart.psd"));
        spectrum = new LineChart<>(frequencyAxis, psdAxis);
        spectrum.setTitle(I18NUtils.get("chart.spectrum"));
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

        FXMLLoader loader;
        try {
            loader = FXUtils.loadFXML("main");
            rootPane = loader.getRoot();
        } catch (IOException e) {
            LOGGER.error("FXML loading failed.", e);
            throw new RuntimeException(e);
        }
        mainController = loader.getController();
        mainController.setMain(this);

        mainController.getMainPane().setCenter(content);
        stage.setScene(new Scene(rootPane, 1250, 800));
        stage.setTitle("Sonoro");
        stage.setMinWidth(760);
        stage.setMinHeight(520);
        FXUtils.applyTheme(stage.getScene());
        stage.setOnCloseRequest(event -> {
            event.consume();
            handleCloseRequest();
        });
        stage.show();
    }

    void onResetAction() {
        resetMeasurementState();
        historyFrameCount = 0;
        historySeries.getData().clear();
        spectrumSeries.getData().clear();
        historyTimeAxis.setLowerBound(0);
        historyTimeAxis.setUpperBound(HISTORY_WINDOW_SECONDS);
        status.setText(I18NUtils.get("main.reset_status"));
    }

    void onStopAction() {
        if (worker == null || stopping) return;
        stopping = true;
        status.setText(I18NUtils.get("main.stopped"));
        worker.shutdown();
    }

    void onStartAction(String inputSource) {
        if (worker != null || closing) return;
        resetMeasurementState();
        historyFrameCount = 0;
        historySeries.getData().clear();
        spectrumSeries.getData().clear();
        historyTimeAxis.setLowerBound(0);
        historyTimeAxis.setUpperBound(HISTORY_WINDOW_SECONDS);
        status.setText(I18NUtils.get("main.establishing"));
        LOGGER.info("Starting audio capture");
        worker = new AudioWorker(inputSource, this);
        worker.start();
    }

    private void stopCapture() {
        AudioWorker current = worker;
        worker = null; // Ignore callbacks already queued by the old session.
        if (current != null) current.shutdown();
    }

    private void resetMeasurementState() {
        signalStartFrame = -1;
        measurementFrames = 0;
        snrSum = 0.0;
        minimumSnr = Double.POSITIVE_INFINITY;
        maximumSnr = Double.NEGATIVE_INFINITY;
        snr.setText("-- dB");
        duration.setText(I18NUtils.format("meter.duration", "00:00"));
        minimum.setText(I18NUtils.format("meter.minimum", "--"));
        maximum.setText(I18NUtils.format("meter.maximum", "--"));
        average.setText(I18NUtils.format("meter.average", "--"));
        noise.setText(I18NUtils.format("meter.noise", "--"));
        signal.setText(I18NUtils.format("meter.signal", "-- dBFS"));
    }

    private boolean isCurrentWorker(AudioWorker source) {
        return worker == source; // NOPMD - capture sessions must match by identity, not value.
    }

    void update(AudioWorker source, SnrEngine.Result result) {
        Platform.runLater(() -> {
            if (closing || stopping || !isCurrentWorker(source)) return;
            long frame = result.frameNumber();
            boolean detected = result.signalDetected();

            snr.setText(detected ? String.format(Locale.ROOT, "%+.1f dB", result.snr()) : "— dB");
            noise.setText(I18NUtils.format("meter.noise_live",
                    result.noiseDb(), result.excessDb()));
            signal.setText(I18NUtils.format("meter.signal_live",
                    detected ? String.format(Locale.ROOT, "%.1f dBFS", result.signalDb()) : "—",
                    I18NUtils.get(result.voice() ? "meter.voice" : "meter.no_voice"), result.spectralFlatness()));
            status.setText(result.ready() ? ""
                    : I18NUtils.get("main.establishing"));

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
            duration.setText(I18NUtils.format("meter.duration", "00:00"));
            maximum.setText(I18NUtils.format("meter.maximum", "--"));
            minimum.setText(I18NUtils.format("meter.minimum", "--"));
            average.setText(I18NUtils.format("meter.average", "--"));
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
        duration.setText(I18NUtils.format("meter.duration", String.format(Locale.ROOT, "%02d:%02d",
                elapsedSeconds / 60, elapsedSeconds % 60)));
        maximum.setText(I18NUtils.format("meter.maximum", String.format(Locale.ROOT, "%+.1f", maximumSnr)));
        minimum.setText(I18NUtils.format("meter.minimum", String.format(Locale.ROOT, "%+.1f", minimumSnr)));
        average.setText(I18NUtils.format("meter.average", String.format(Locale.ROOT, "%+.1f", snrSum / measurementFrames)));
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

    void captureFinished(AudioWorker source, String error) {
        Platform.runLater(() -> {
            if (closing || !isCurrentWorker(source)) return;
            worker = null;
            stopping = false;
            mainController.onCaptureStopped();
            if (error == null) {
                LOGGER.info("Audio capture stopped");
            } else {
                LOGGER.error("Audio capture failed: {}", error);
            }
            status.setText(error == null ? I18NUtils.get("main.stopped")
                    : I18NUtils.format("main.error", error));
        });
    }

    public static void showErrorDialog(Stage owner, String header, String message) {
        Runnable show = () -> {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            if (owner != null) alert.initOwner(owner);
            alert.setTitle(I18NUtils.get("window.error"));
            alert.setHeaderText(header != null ? header : I18NUtils.get("window.error"));
            alert.setContentText(message);
            FXUtils.applyTheme(alert.getDialogPane());
            alert.showAndWait();
        };
        if (Platform.isFxApplicationThread()) show.run(); else Platform.runLater(show);
    }

    public void handleCloseRequest() {
        if (closing) return;
        closing = true;
        Platform.exit();
    }

    @Override
    public void stop() {
        closing = true;
        stopCapture();
        LOGGER.info("Sonoro stopped");
    }

    public static void main(String[] args) {
        launch(args);
    }
}
