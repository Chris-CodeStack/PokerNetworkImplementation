package edu.uic.cs342.client;

import java.util.function.Consumer;

public interface NetworkClient {
    void setOnMessage(Consumer<String> onMessage);
    void setOnConnectionFailed(Consumer<String> onConnectionFailed);
    void setOnDisconnected(Consumer<String> onDisconnected);

    void connect(String host, int port, String playerName);
    void sendBet(int ante, int pairPlus);
    void sendPlay();
    void sendFold();
    void sendNewRound();
    void disconnect();
    boolean isConnected();
    void sendStartGame();
    void sendReturnLobby();
}