package edu.uic.cs342.client;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;

public class LobbyController implements ClientNetworkListener {

    private final SceneNavigator navigator;

    @FXML private StackPane signalBadge;
    @FXML private Region signalBar1, signalBar2, signalBar3;
    @FXML private Label signalLabel;

    @FXML private Label playerNameLabel;
    @FXML private Button startButton;
    @FXML private ListView<String> playersListView;
    @FXML private Label errorLabel;

    public LobbyController(SceneNavigator navigator) {
        this.navigator = navigator;
    }

    @FXML
    private void initialize() {
        render(navigator.getGameState());
    }

    @FXML
    private void handleStart() {
        if (navigator.getGameState().isConnected()) {
            navigator.getNetworkClient().sendStartGame();
            navigator.showGameScreen();
        }
    }

    @FXML
    private void handleDisconnect() {
        navigator.getNetworkClient().disconnect();
        navigator.showConnectionScreen();
    }

    @Override
    public void onPlayersUpdated(ClientGameState state) {
        playersListView.getItems().setAll(state.getConnectedPlayers());
    }

    @Override
    public void onStateUpdated(ClientGameState state) {
        render(state);
    }

    @Override
    public void onError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    @Override
    public void onDisconnected(String reason) {
        render(navigator.getGameState());
        errorLabel.setText("Disconnected: " + reason);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void render(ClientGameState state) {
        playerNameLabel.setText(state.getPlayerName());
        playersListView.getItems().setAll(state.getConnectedPlayers());
        startButton.setDisable(!state.isConnected());
        ConnectionController.applySignalStyle(
                signalBadge, signalBar1, signalBar2, signalBar3, signalLabel,
                state.isConnected() ? ConnectionController.SignalState.CONNECTED : ConnectionController.SignalState.DISCONNECTED);
    }
}