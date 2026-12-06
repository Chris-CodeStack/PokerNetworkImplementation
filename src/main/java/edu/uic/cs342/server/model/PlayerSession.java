package edu.uic.cs342.server.model;

import java.util.ArrayList;

public class PlayerSession {

    public static final int STARTING_BANKROLL = 100;
    public static final int MIN_ROUND_COST = 10; // $5 Ante + $5 Play

    public enum Stage { WAITING_FOR_BET, WAITING_FOR_OTHERS, DECISION, ROUND_OVER }

    private final String clientId;
    private String playerName;

    private boolean inGame = false;
    private boolean inCurrentRound = false;
    private boolean betPlaced = false;
    private boolean decided = false;
    private boolean folded = false;
    private boolean proceedReady = false;

    private Stage stage = Stage.WAITING_FOR_BET;
    private ArrayList<Card> playerHand = new ArrayList<>();
    private int anteBet;
    private int pairPlusBet;
    private int playBet;
    private int totalWinnings;

    public PlayerSession(String clientId, String playerName) {
        this.clientId = clientId;
        this.playerName = playerName;
    }

    public String getClientId() { return clientId; }
    public String getPlayerName() { return playerName; }
    public void setPlayerName(String playerName) { this.playerName = playerName; }

    public boolean isInGame() { return inGame; }
    public void setInGame(boolean inGame) { this.inGame = inGame; }

    public boolean isInCurrentRound() { return inCurrentRound; }
    public void setInCurrentRound(boolean inCurrentRound) { this.inCurrentRound = inCurrentRound; }

    public boolean isBetPlaced() { return betPlaced; }
    public void setBetPlaced(boolean betPlaced) { this.betPlaced = betPlaced; }

    public boolean isDecided() { return decided; }
    public void setDecided(boolean decided) { this.decided = decided; }

    public boolean isFolded() { return folded; }
    public void setFolded(boolean folded) { this.folded = folded; }

    public boolean isProceedReady() { return proceedReady; }
    public void setProceedReady(boolean proceedReady) { this.proceedReady = proceedReady; }

    public Stage getStage() { return stage; }
    public void setStage(Stage stage) { this.stage = stage; }

    public ArrayList<Card> getPlayerHand() { return playerHand; }
    public void setPlayerHand(ArrayList<Card> playerHand) { this.playerHand = playerHand; }

    public int getAnteBet() { return anteBet; }
    public void setAnteBet(int anteBet) { this.anteBet = anteBet; }

    public int getPairPlusBet() { return pairPlusBet; }
    public void setPairPlusBet(int pairPlusBet) { this.pairPlusBet = pairPlusBet; }

    public int getPlayBet() { return playBet; }
    public void setPlayBet(int playBet) { this.playBet = playBet; }

    public int getTotalWinnings() { return totalWinnings; }
    public void addWinnings(int delta) { this.totalWinnings += delta; }

    public int getBalance() {
        return STARTING_BANKROLL + totalWinnings;
    }

    public boolean canAffordMinRound() {
        return getBalance() >= MIN_ROUND_COST;
    }

    public void resetForNewRound() {
        playerHand = new ArrayList<>();
        anteBet = 0;
        pairPlusBet = 0;
        playBet = 0;
        betPlaced = false;
        decided = false;
        folded = false;
        proceedReady = false;
        inCurrentRound = false;
        stage = Stage.WAITING_FOR_BET;
    }

    public String summaryLabel() {
        String loc = inGame ? "Table" : "Lobby";
        return "[" + clientId + "] " + playerName + " (" + loc + ", $" + getBalance() + ")";
    }
}