package edu.uic.cs342.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class StubNetworkClient implements NetworkClient {

    private Consumer<String> onMessage = m -> { };
    private Consumer<String> onConnectionFailed = m -> { };
    private Consumer<String> onDisconnected = m -> { };

    private boolean connected;
    public String lastHost;
    public int lastPort;
    public String lastPlayerName;
    public final List<String> sentCommands = new ArrayList<>();

    @Override
    public void setOnMessage(Consumer<String> onMessage) {
        this.onMessage = onMessage;
    }

    @Override
    public void setOnConnectionFailed(Consumer<String> onConnectionFailed) {
        this.onConnectionFailed = onConnectionFailed;
    }

    @Override
    public void setOnDisconnected(Consumer<String> onDisconnected) {
        this.onDisconnected = onDisconnected;
    }

    @Override
    public void connect(String host, int port, String playerName) {
        this.lastHost = host;
        this.lastPort = port;
        this.lastPlayerName = playerName;
        this.connected = true;
        sentCommands.add("JOIN|" + playerName);
    }

    @Override
    public void sendBet(int ante, int pairPlus) {
        sentCommands.add("BET|" + ante + "|" + pairPlus);
    }

    @Override
    public void sendPlay() {
        sentCommands.add("PLAY");
    }

    @Override
    public void sendFold() {
        sentCommands.add("FOLD");
    }

    @Override
    public void sendNewRound() {
        sentCommands.add("NEW_ROUND");
    }

    @Override
    public void disconnect() {
        this.connected = false;
        sentCommands.add("QUIT");
    }

    @Override
    public boolean isConnected() {
        return connected;
    }

    public void simulateServerMessage(String line) {
        onMessage.accept(line);
    }

    public void simulateConnectionFailure(String reason) {
        this.connected = false;
        onConnectionFailed.accept(reason);
    }

    public void simulateUnexpectedDisconnect(String reason) {
        this.connected = false;
        onDisconnected.accept(reason);
    }

    @Override
    public void sendStartGame() {
        sentCommands.add("START_GAME");
    }

    @Override
    public void sendReturnLobby() {
        sentCommands.add("RETURN_LOBBY");
    }
}