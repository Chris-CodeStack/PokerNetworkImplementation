package edu.uic.cs342.server;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class ServerController implements ServerEventListener {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    @FXML private TextField portField;
    @FXML private Button startButton;
    @FXML private Button stopButton;
    @FXML private Label statusLabel;
    @FXML private Label clientCountLabel;
    @FXML private ListView<String> clientsList;
    @FXML private TextArea activityArea;

    private PokerServer server;

    @FXML
    private void initialize() {
        stopButton.setDisable(true);
        statusLabel.setText("Stopped");
    }

    @FXML
    private void handleStartServer() {
        int port;
        try {
            port = Integer.parseInt(portField.getText().trim());
            if (port < 1024 || port > 65535) {
                throw new IllegalArgumentException("Port must be between 1024 and 65535.");
            }
        } catch (IllegalArgumentException e) {
            onError("Invalid port: " + e.getMessage());
            return;
        }

        startButton.setDisable(true);
        portField.setDisable(true);
        statusLabel.setText("Starting...");
        server = new PokerServer(port, this);
        server.start();
    }

    @FXML
    private void handleStopServer() {
        if (server != null) {
            stopButton.setDisable(true);
            statusLabel.setText("Stopping...");
            server.stop();
        }
    }

    public void shutdownIfRunning() {
        if (server != null && server.isRunning()) {
            server.stop();
        }
    }

    @Override
    public void onServerStatusChanged(boolean running, int port) {
        Platform.runLater(() -> {
            statusLabel.setText(running ? "Running (Port " + port + ")" : "Stopped");
            startButton.setDisable(running);
            portField.setDisable(running);
            stopButton.setDisable(!running);
        });
    }

    @Override
    public void onClientListChanged(List<String> clientSummaries) {
        Platform.runLater(() -> {
            clientsList.getItems().setAll(clientSummaries);
            clientCountLabel.setText("Connected clients: " + clientSummaries.size());
        });
    }

    @Override
    public void onLog(String message) {
        appendLine("[INFO] " + message);
    }

    @Override
    public void onError(String errorMessage) {
        appendLine("[ERROR] " + errorMessage);
    }

    private void appendLine(String line) {
        String stamped = "[" + LocalTime.now().format(TIME_FMT) + "] " + line;
        Platform.runLater(() -> activityArea.appendText(stamped + System.lineSeparator()));
    }
}