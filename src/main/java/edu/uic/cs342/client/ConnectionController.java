package edu.uic.cs342.client;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;

public class ConnectionController implements ClientNetworkListener {

    private final SceneNavigator navigator;

    @FXML private StackPane signalBadge;
    @FXML private Region signalBar1, signalBar2, signalBar3;
    @FXML private Label signalLabel;

    @FXML private TextField hostField;
    @FXML private TextField portField;
    @FXML private TextField playerNameField;
    @FXML private Button connectButton;
    @FXML private Label statusLabel;
    @FXML private Label errorLabel;

    public ConnectionController(SceneNavigator navigator) {
        this.navigator = navigator;
    }

    @FXML
    private void initialize() {
        ClientGameState state = navigator.getGameState();
        if (!state.getPlayerName().isBlank()) {
            playerNameField.setText(state.getPlayerName());
        }
        statusLabel.setText(state.getStatusMessage());
        if (!state.getLastError().isBlank()) {
            showError(state.getLastError());
        }
        updateSignal(state.isConnected() ? SignalState.CONNECTED : SignalState.DISCONNECTED);
        connectButton.setDisable(state.isConnected());
    }

    @FXML
    private void handleConnect() {
        clearError();
        String host = hostField.getText().trim();
        String portText = portField.getText().trim();
        String playerName = playerNameField.getText().trim();

        if (host.isEmpty()) {
            showError("Server host is required.");
            return;
        }
        int port;
        try {
            port = Integer.parseInt(portText);
            if (port < 1024 || port > 65535) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException e) {
            showError("Port must be a number between 1024 and 65535.");
            return;
        }
        if (playerName.isEmpty()) {
            showError("Please enter a player name.");
            return;
        }

        connectButton.setDisable(true);
        updateSignal(SignalState.CONNECTING);
        statusLabel.setText("Connecting to " + host + ":" + port + "...");
        navigator.getNetworkClient().connect(host, port, playerName);
    }

    @Override
    public void onWelcome(ClientGameState state) {
        navigator.showLobbyScreen();
    }

    @Override
    public void onConnectionFailed(String reason) {
        updateSignal(SignalState.DISCONNECTED);
        connectButton.setDisable(false);
        statusLabel.setText("Connection failed");
        showError(reason);
    }

    @Override
    public void onDisconnected(String reason) {
        updateSignal(SignalState.DISCONNECTED);
        connectButton.setDisable(false);
        statusLabel.setText(reason);
    }

    @Override
    public void onError(String message) {
        connectButton.setDisable(false);
        showError(message);
    }

    enum SignalState { DISCONNECTED, CONNECTING, CONNECTED }

    static void applySignalStyle(StackPane badge, Region b1, Region b2, Region b3, Label label, SignalState state) {
        badge.getStyleClass().removeAll("signal-disconnected", "signal-connecting", "signal-connected");
        b1.getStyleClass().remove("signal-bar-dim");
        b2.getStyleClass().remove("signal-bar-dim");
        b3.getStyleClass().remove("signal-bar-dim");

        switch (state) {
            case CONNECTED -> {
                badge.getStyleClass().add("signal-connected");
                if (label != null) label.setText("Connected");
            }
            case CONNECTING -> {
                badge.getStyleClass().add("signal-connecting");
                b2.getStyleClass().add("signal-bar-dim");
                b3.getStyleClass().add("signal-bar-dim");
                if (label != null) label.setText("Connecting...");
            }
            case DISCONNECTED -> {
                badge.getStyleClass().add("signal-disconnected");
                b1.getStyleClass().add("signal-bar-dim");
                b2.getStyleClass().add("signal-bar-dim");
                b3.getStyleClass().add("signal-bar-dim");
                if (label != null) label.setText("Offline");
            }
        }
    }

    private void updateSignal(SignalState state) {
        applySignalStyle(signalBadge, signalBar1, signalBar2, signalBar3, signalLabel, state);
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void clearError() {
        errorLabel.setText("");
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }
}