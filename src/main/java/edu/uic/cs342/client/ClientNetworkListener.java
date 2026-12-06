package edu.uic.cs342.client;

public interface ClientNetworkListener {
    default void onWelcome(ClientGameState state) { }
    default void onStateUpdated(ClientGameState state) { }
    default void onCardsReceived(ClientGameState state) { }
    default void onResultReceived(ClientGameState state) { }
    default void onError(String message) { }
    default void onConnectionFailed(String reason) { }
    default void onDisconnected(String reason) { }
    default void onPlayersUpdated(ClientGameState state) { }
    default void onTableUpdated(ClientGameState state) { }
    default void onReturnToLobby(ClientGameState state) { }
}