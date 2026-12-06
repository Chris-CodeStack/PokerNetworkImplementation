package edu.uic.cs342.client;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;

import java.util.List;
import java.util.stream.Collectors;

public class ResultsController implements ClientNetworkListener {

    private final SceneNavigator navigator;

    @FXML private StackPane signalBadge;
    @FXML private Region signalBar1, signalBar2, signalBar3;
    @FXML private Label signalLabel;

    @FXML private Label outcomeBanner;
    @FXML private Label summaryLabel;
    @FXML private Label playerHandLabel;
    @FXML private Label dealerHandLabel;
    @FXML private Label dealerQualifiedLabel;
    @FXML private Label antePlayPayoutLabel;
    @FXML private Label pairPlusPayoutLabel;
    @FXML private Label roundNetLabel;
    @FXML private Label totalWinningsLabel;
    @FXML private Label errorLabel;
    @FXML private Button newRoundButton;

    public ResultsController(SceneNavigator navigator) {
        this.navigator = navigator;
    }

    @FXML
    private void initialize() {
        ClientGameState state = navigator.getGameState();
        ConnectionController.applySignalStyle(
                signalBadge, signalBar1, signalBar2, signalBar3, signalLabel,
                state.isConnected() ? ConnectionController.SignalState.CONNECTED : ConnectionController.SignalState.DISCONNECTED);

        RoundResult result = state.getLastResult();
        if (result == null) {
            outcomeBanner.setText("No Round Results Yet");
            summaryLabel.setText("Complete a round to see your results.");
            return;
        }

        outcomeBanner.setText(result.outcome().replace('_', ' '));
        summaryLabel.setText(result.summary());
        playerHandLabel.setText(formatHand(result.playerCards()) + " (" + result.playerRank() + ")");
        dealerHandLabel.setText(formatHand(result.dealerCards()) + " (" + result.dealerRank() + ")");
        dealerQualifiedLabel.setText(result.dealerQualified() ? "Yes (Queen-high or better)" : "No");
        antePlayPayoutLabel.setText(signedMoney(result.antePlayNet()));
        pairPlusPayoutLabel.setText(signedMoney(result.pairPlusNet()));
        roundNetLabel.setText(signedMoney(result.roundNet()));
        totalWinningsLabel.setText(GameController.formatMoney(result.totalWinnings()));

        newRoundButton.setDisable(!state.isConnected() || !state.canProceed());
    }

    @FXML
    private void handleNewRound() {
        newRoundButton.setDisable(true);
        navigator.getNetworkClient().sendNewRound();
    }

    @FXML
    private void handleReturnToGame() {
        navigator.showGameScreen();
    }

    @FXML
    private void handleConnectionScreen() {
        navigator.getNetworkClient().disconnect();
        navigator.showConnectionScreen();
    }

    @Override
    public void onStateUpdated(ClientGameState state) {
        if (state.getStage() == RoundStage.WAITING_FOR_BET || state.getStage() == RoundStage.WAITING_FOR_OTHERS) {
            navigator.showGameScreen();
        }
    }

    @Override
    public void onError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
        newRoundButton.setDisable(!navigator.getGameState().isConnected());
    }

    @Override
    public void onDisconnected(String reason) {
        ConnectionController.applySignalStyle(
                signalBadge, signalBar1, signalBar2, signalBar3, signalLabel,
                ConnectionController.SignalState.DISCONNECTED);
        errorLabel.setText("Disconnected: " + reason);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
        newRoundButton.setDisable(true);
    }

    private static String formatHand(List<String> codes) {
        return codes.stream().map(GameController::formatCardCode).collect(Collectors.joining("  "));
    }

    private static String signedMoney(int amount) {
        if (amount > 0) return "+$" + amount;
        if (amount < 0) return "-$" + (-amount);
        return "$0";
    }
}