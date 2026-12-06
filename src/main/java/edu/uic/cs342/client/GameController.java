package edu.uic.cs342.client;

import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.TranslateTransition;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;

import java.util.List;

public class GameController implements ClientNetworkListener {

    private static final int DEAL_MOVE_MS = 300;
    private static final int DEAL_STAGGER_MS = 100;
    private static final int FLIP_HALF_MS = 180;
    private static final int FLIP_STAGGER_MS = 220;

    private final SceneNavigator navigator;

    @FXML private StackPane signalBadge;
    @FXML private Region signalBar1, signalBar2, signalBar3;

    @FXML private Label playerInfoLabel;
    @FXML private Label connectionStatusLabel;
    @FXML private Label stageLabel;
    @FXML private Label winningsLabel;
    @FXML private Label wagersLabel;
    @FXML private Label feedbackLabel;
    @FXML private Label errorLabel;

    @FXML private Label seat1NameLabel, seat1BalanceLabel, seat1StatusLabel, seat1HandTitle;
    @FXML private Label seat2NameLabel, seat2BalanceLabel, seat2StatusLabel, seat2HandTitle;

    @FXML private StackPane dealerCard1, dealerCard2, dealerCard3;
    @FXML private StackPane playerCard1, playerCard2, playerCard3;
    @FXML private StackPane p2Card1, p2Card2, p2Card3;

    @FXML private TextField anteField;
    @FXML private TextField pairPlusField;
    @FXML private Button dealButton;
    @FXML private Button proceedButton;
    @FXML private Button playButton;
    @FXML private Button foldButton;
    @FXML private Button viewResultsButton;
    @FXML private Button returnLobbyButton;
    @FXML private Button disconnectButton;

    private StackPane[] dealerSlots;
    private StackPane[] seat1Slots;
    private StackPane[] seat2Slots;
    private boolean dealerRevealedThisRound = false;

    public GameController(SceneNavigator navigator) {
        this.navigator = navigator;
    }

    @FXML
    private void initialize() {
        dealerSlots = new StackPane[] { dealerCard1, dealerCard2, dealerCard3 };
        seat1Slots = new StackPane[] { playerCard1, playerCard2, playerCard3 };
        seat2Slots = new StackPane[] { p2Card1, p2Card2, p2Card3 };
        renderState(navigator.getGameState(), false);
    }

    @FXML
    private void handleDeal() {
        clearError();
        int ante;
        int pairPlus;
        try {
            ante = Integer.parseInt(anteField.getText().trim());
        } catch (NumberFormatException e) {
            showError("Ante must be a whole number between $5 and $25.");
            return;
        }
        String ppText = pairPlusField.getText().trim();
        if (ppText.isEmpty()) {
            pairPlus = 0;
        } else {
            try {
                pairPlus = Integer.parseInt(ppText);
            } catch (NumberFormatException e) {
                showError("Pair Plus must be blank, 0, or a whole number between $5 and $25.");
                return;
            }
        }

        if (ante < 5 || ante > 25) {
            showError("Ante must be between $5 and $25.");
            return;
        }
        if (pairPlus != 0 && (pairPlus < 5 || pairPlus > 25)) {
            showError("Pair Plus must be $0 or between $5 and $25.");
            return;
        }

        dealButton.setDisable(true);
        feedbackLabel.setText("Sending wagers to server...");
        navigator.getNetworkClient().sendBet(ante, pairPlus);
    }

    @FXML
    private void handlePlay() {
        clearError();
        playButton.setDisable(true);
        foldButton.setDisable(true);
        feedbackLabel.setText("Sending PLAY decision...");
        navigator.getNetworkClient().sendPlay();
    }

    @FXML
    private void handleFold() {
        clearError();
        playButton.setDisable(true);
        foldButton.setDisable(true);
        feedbackLabel.setText("Sending FOLD decision...");
        navigator.getNetworkClient().sendFold();
    }

    @FXML
    private void handleProceed() {
        clearError();
        proceedButton.setDisable(true);
        feedbackLabel.setText("Ready for next round...");
        navigator.getNetworkClient().sendNewRound();
    }

    @FXML
    private void handleViewResults() {
        navigator.showResultsScreen();
    }

    @FXML
    private void handleReturnLobby() {
        navigator.getNetworkClient().sendReturnLobby();
        navigator.showLobbyScreen();
    }

    @FXML
    private void handleDisconnect() {
        navigator.getNetworkClient().disconnect();
        navigator.showConnectionScreen();
    }

    @Override
    public void onStateUpdated(ClientGameState state) {
        if (state.getStage() == RoundStage.WAITING_FOR_BET) {
            dealerRevealedThisRound = false;
            winningsLabel.setStyle("");
        }
        renderState(state, false);
    }

    @Override
    public void onTableUpdated(ClientGameState state) {
        renderTableSeats(state);
    }

    @Override
    public void onCardsReceived(ClientGameState state) {
        StackPane[] mySlots = state.getMySeat() == 2 ? seat2Slots : seat1Slots;
        renderCardSlots(mySlots, state.getPlayerCards());
        animateDeal(mySlots);
    }

    @Override
    public void onResultReceived(ClientGameState state) {
        renderState(state, true);
        RoundResult result = state.getLastResult();
        if (result != null) {
            feedbackLabel.setText(result.summary()
                    + (state.canProceed()
                    ? " Press Proceed for the next round, or View Results."
                    : " You are out of money — click Return to Lobby."));
            pulseBalance(result.roundNet());
        }
    }

    @Override
    public void onReturnToLobby(ClientGameState state) {
        navigator.showLobbyScreen();
    }

    @Override
    public void onError(String message) {
        showError(message);
        renderButtons(navigator.getGameState());
    }

    @Override
    public void onDisconnected(String reason) {
        renderState(navigator.getGameState(), false);
        showError("Disconnected: " + reason);
    }

    private void renderState(ClientGameState state, boolean animateDealerFlip) {
        playerInfoLabel.setText("Player: " + state.getPlayerName() + " (ID " + state.getClientId() + ")");
        ConnectionController.applySignalStyle(
                signalBadge, signalBar1, signalBar2, signalBar3, connectionStatusLabel,
                state.isConnected() ? ConnectionController.SignalState.CONNECTED : ConnectionController.SignalState.DISCONNECTED);
        stageLabel.setText("Stage: " + state.getStage().name().replace('_', ' '));
        winningsLabel.setText("Your Balance: " + formatMoney(state.getTotalWinnings()));
        wagersLabel.setText("Ante: $" + state.getAnteBet()
                + "  |  Pair Plus: $" + state.getPairPlusBet()
                + "  |  Play: $" + state.getPlayBet());
        feedbackLabel.setText(state.getStatusMessage());

        renderTableSeats(state);

        if (state.getStage() == RoundStage.ROUND_OVER && state.getLastResult() != null) {
            if (animateDealerFlip && !dealerRevealedThisRound) {
                dealerRevealedThisRound = true;
                animateDealerReveal(state.getLastResult().dealerCards());
            } else {
                renderCardSlots(dealerSlots, state.getLastResult().dealerCards());
            }
        } else {
            dealerRevealedThisRound = false;
            renderDealerFaceDown();
        }

        renderButtons(state);
    }

    private void renderTableSeats(ClientGameState state) {
        boolean iAmSeat1 = state.getMySeat() != 2;
        seat1NameLabel.setText(state.getSeat1Name() + (iAmSeat1 ? " (You)" : ""));
        seat1BalanceLabel.setText("Total: " + formatMoney(state.getSeat1Balance()));
        seat1StatusLabel.setText(state.getSeat1Status());
        seat1HandTitle.setText(iAmSeat1 ? "YOUR HAND (P1)" : "PLAYER 1 HAND");

        seat2NameLabel.setText(state.getSeat2Name() + (!iAmSeat1 ? " (You)" : ""));
        seat2BalanceLabel.setText("Total: " + formatMoney(state.getSeat2Balance()));
        seat2StatusLabel.setText(state.getSeat2Status());
        seat2HandTitle.setText(!iAmSeat1 ? "YOUR HAND (P2)" : "PLAYER 2 HAND");

        List<String> s1Cards = !state.getSeat1Cards().isEmpty()
                ? state.getSeat1Cards()
                : (iAmSeat1 ? state.getPlayerCards() : List.of());
        List<String> s2Cards = !state.getSeat2Cards().isEmpty()
                ? state.getSeat2Cards()
                : (!iAmSeat1 ? state.getPlayerCards() : List.of());

        renderCardSlots(seat1Slots, s1Cards);
        renderCardSlots(seat2Slots, s2Cards);
    }

    private void renderButtons(ClientGameState state) {
        RoundStage stage = state.getStage();
        boolean canBet = state.isConnected() && stage == RoundStage.WAITING_FOR_BET;
        boolean canDecide = state.isConnected() && stage == RoundStage.DECISION;
        boolean roundOver = stage == RoundStage.ROUND_OVER;
        boolean canProceed = state.isConnected() && roundOver && state.canProceed();
        boolean hasResult = state.getLastResult() != null && roundOver;

        anteField.setDisable(!canBet);
        pairPlusField.setDisable(!canBet);
        dealButton.setDisable(!canBet);
        playButton.setDisable(!canDecide);
        foldButton.setDisable(!canDecide);
        proceedButton.setDisable(!canProceed);
        viewResultsButton.setDisable(!hasResult);
        returnLobbyButton.setDisable(!state.isConnected());
    }

    private void animateDeal(StackPane[] slots) {
        ParallelTransition all = new ParallelTransition();
        for (int i = 0; i < slots.length; i++) {
            StackPane slot = slots[i];
            slot.setOpacity(0);
            slot.setTranslateY(-90);

            TranslateTransition move = new TranslateTransition(Duration.millis(DEAL_MOVE_MS), slot);
            move.setToY(0);
            move.setInterpolator(Interpolator.EASE_OUT);

            FadeTransition fade = new FadeTransition(Duration.millis(DEAL_MOVE_MS), slot);
            fade.setToValue(1);

            ParallelTransition cardAnim = new ParallelTransition(move, fade);
            cardAnim.setDelay(Duration.millis(i * DEAL_STAGGER_MS));
            all.getChildren().add(cardAnim);
        }
        all.play();
    }

    private void animateDealerReveal(List<String> dealerCards) {
        ParallelTransition reveal = new ParallelTransition();
        for (int i = 0; i < dealerSlots.length && i < dealerCards.size(); i++) {
            StackPane slot = dealerSlots[i];
            String code = dealerCards.get(i);
            reveal.getChildren().add(flipCard(slot, code, i));
        }
        reveal.play();
    }

    private Animation flipCard(StackPane slot, String cardCode, int order) {
        ScaleTransition close = new ScaleTransition(Duration.millis(FLIP_HALF_MS), slot);
        close.setFromX(1);
        close.setToX(0);
        close.setOnFinished(e -> showSingleFaceUp(slot, cardCode));

        ScaleTransition open = new ScaleTransition(Duration.millis(FLIP_HALF_MS), slot);
        open.setFromX(0);
        open.setToX(1);

        SequentialTransition flip = new SequentialTransition(close, open);
        flip.setDelay(Duration.millis(order * FLIP_STAGGER_MS));
        return flip;
    }

    private void pulseBalance(int net) {
        if (net == 0) return;
        winningsLabel.setStyle(net > 0 ? "-fx-text-fill: #69f0ae;" : "-fx-text-fill: #ff8a80;");
        ScaleTransition pulse = new ScaleTransition(Duration.millis(260), winningsLabel);
        pulse.setToX(1.25);
        pulse.setToY(1.25);
        pulse.setAutoReverse(true);
        pulse.setCycleCount(2);
        pulse.play();
    }

    private void renderDealerFaceDown() {
        for (StackPane slot : dealerSlots) {
            showSingleFaceDown(slot);
        }
    }

    private void renderCardSlots(StackPane[] slots, List<String> cards) {
        for (int i = 0; i < slots.length; i++) {
            StackPane slot = slots[i];
            slot.setScaleX(1);
            slot.setOpacity(1);
            slot.setTranslateY(0);
            if (i < cards.size()) {
                String code = cards.get(i);
                if ("?".equals(code)) {
                    showSingleFaceDown(slot);
                } else {
                    showSingleFaceUp(slot, code);
                }
            } else {
                slot.getStyleClass().remove("card-hidden");
                slot.getChildren().setAll(new Label(""));
            }
        }
    }

    private void showSingleFaceUp(StackPane slot, String code) {
        slot.getStyleClass().remove("card-hidden");
        Label lbl = new Label(formatCardCode(code));
        lbl.getStyleClass().add("card-text");
        if (code.endsWith("H") || code.endsWith("D")) {
            lbl.getStyleClass().add("card-red");
        }
        slot.getChildren().setAll(lbl);
    }

    private void showSingleFaceDown(StackPane slot) {
        if (!slot.getStyleClass().contains("card-hidden")) {
            slot.getStyleClass().add("card-hidden");
        }
        Label lbl = new Label("?");
        lbl.getStyleClass().add("card-back-text");
        slot.getChildren().setAll(lbl);
    }

    static String formatCardCode(String code) {
        if (code == null || code.length() < 2) return "";
        String rank = code.substring(0, code.length() - 1);
        if ("T".equals(rank)) rank = "10";
        char suitChar = code.charAt(code.length() - 1);
        String suit = switch (suitChar) {
            case 'C' -> "♣";
            case 'D' -> "♦";
            case 'H' -> "♥";
            case 'S' -> "♠";
            default -> "";
        };
        return rank + suit;
    }

    static String formatMoney(int amount) {
        return amount < 0 ? "-$" + (-amount) : "$" + amount;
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