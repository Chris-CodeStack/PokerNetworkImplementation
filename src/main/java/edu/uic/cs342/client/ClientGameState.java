package edu.uic.cs342.client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ClientGameState {
    private String clientId = "";
    private String playerName = "";
    private boolean connected = false;
    private RoundStage stage = RoundStage.DISCONNECTED;
    private List<String> playerCards = Collections.emptyList();
    private List<String> connectedPlayers = Collections.emptyList();
    private int anteBet;
    private int pairPlusBet;
    private int playBet;
    private int totalWinnings = 100;
    private boolean canProceed = true;
    private String statusMessage = "Not connected";
    private String lastError = "";
    private RoundResult lastResult;

    private int mySeat = 1;
    private boolean otherPlayerBroke = false;
    private String seat1Name = "Player 1";
    private int seat1Balance = 100;
    private String seat1Status = "";
    private List<String> seat1Cards = Collections.emptyList();

    private String seat2Name = "Waiting for Player 2";
    private int seat2Balance = 0;
    private String seat2Status = "Empty";
    private List<String> seat2Cards = Collections.emptyList();

    public void resetDisconnected(String reason) {
        connected = false;
        stage = RoundStage.DISCONNECTED;
        connectedPlayers = Collections.emptyList();
        statusMessage = reason;
    }

    public String getClientId() { return clientId; }
    public void setClientId(String clientId) { this.clientId = clientId; }

    public String getPlayerName() { return playerName; }
    public void setPlayerName(String playerName) { this.playerName = playerName; }

    public boolean isConnected() { return connected; }
    public void setConnected(boolean connected) { this.connected = connected; }

    public RoundStage getStage() { return stage; }
    public void setStage(RoundStage stage) { this.stage = stage; }

    public List<String> getPlayerCards() { return playerCards; }
    public void setPlayerCards(List<String> playerCards) {
        this.playerCards = new ArrayList<>(playerCards);
    }

    public List<String> getConnectedPlayers() { return connectedPlayers; }
    public void setConnectedPlayers(List<String> connectedPlayers) {
        this.connectedPlayers = new ArrayList<>(connectedPlayers);
    }

    public int getAnteBet() { return anteBet; }
    public void setAnteBet(int anteBet) { this.anteBet = anteBet; }

    public int getPairPlusBet() { return pairPlusBet; }
    public void setPairPlusBet(int pairPlusBet) { this.pairPlusBet = pairPlusBet; }

    public int getPlayBet() { return playBet; }
    public void setPlayBet(int playBet) { this.playBet = playBet; }

    public int getTotalWinnings() { return totalWinnings; }
    public void setTotalWinnings(int totalWinnings) { this.totalWinnings = totalWinnings; }

    public boolean canProceed() { return canProceed; }
    public void setCanProceed(boolean canProceed) { this.canProceed = canProceed; }

    public String getStatusMessage() { return statusMessage; }
    public void setStatusMessage(String statusMessage) { this.statusMessage = statusMessage; }

    public String getLastError() { return lastError; }
    public void setLastError(String lastError) { this.lastError = lastError; }

    public RoundResult getLastResult() { return lastResult; }
    public void setLastResult(RoundResult lastResult) { this.lastResult = lastResult; }

    public int getMySeat() { return mySeat; }
    public void setMySeat(int mySeat) { this.mySeat = mySeat; }

    public boolean isOtherPlayerBroke() { return otherPlayerBroke; }
    public void setOtherPlayerBroke(boolean otherPlayerBroke) { this.otherPlayerBroke = otherPlayerBroke; }

    public String getSeat1Name() { return seat1Name; }
    public void setSeat1Name(String seat1Name) { this.seat1Name = seat1Name; }

    public int getSeat1Balance() { return seat1Balance; }
    public void setSeat1Balance(int seat1Balance) { this.seat1Balance = seat1Balance; }

    public String getSeat1Status() { return seat1Status; }
    public void setSeat1Status(String seat1Status) { this.seat1Status = seat1Status; }

    public List<String> getSeat1Cards() { return seat1Cards; }
    public void setSeat1Cards(List<String> seat1Cards) { this.seat1Cards = new ArrayList<>(seat1Cards); }

    public String getSeat2Name() { return seat2Name; }
    public void setSeat2Name(String seat2Name) { this.seat2Name = seat2Name; }

    public int getSeat2Balance() { return seat2Balance; }
    public void setSeat2Balance(int seat2Balance) { this.seat2Balance = seat2Balance; }

    public String getSeat2Status() { return seat2Status; }
    public void setSeat2Status(String seat2Status) { this.seat2Status = seat2Status; }

    public List<String> getSeat2Cards() { return seat2Cards; }
    public void setSeat2Cards(List<String> seat2Cards) { this.seat2Cards = new ArrayList<>(seat2Cards); }
}