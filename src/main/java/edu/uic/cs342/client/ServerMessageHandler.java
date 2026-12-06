package edu.uic.cs342.client;

import javafx.application.Platform;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class ServerMessageHandler {

    private final ClientGameState state;
    private volatile ClientNetworkListener activeListener;

    public ServerMessageHandler(ClientGameState state) {
        this.state = state;
    }

    public void setActiveListener(ClientNetworkListener listener) {
        this.activeListener = listener;
    }

    public void handleRawMessage(String rawLine) {
        if (rawLine == null || rawLine.isBlank()) return;
        String[] parts = rawLine.split("\\|", -1);
        String type = parts[0].toUpperCase();

        Platform.runLater(() -> {
            ClientNetworkListener listener = activeListener;
            switch (type) {
                case "WELCOME" -> {
                    if (parts.length >= 4) {
                        state.setClientId(parts[1]);
                        state.setPlayerName(parts[2]);
                        state.setTotalWinnings(parseInt(parts[3]));
                        state.setConnected(true);
                        state.setLastError("");
                        if (listener != null) listener.onWelcome(state);
                    }
                }
                case "CARDS" -> {
                    if (parts.length >= 2) {
                        state.setPlayerCards(parseCards(parts[1]));
                        if (listener != null) listener.onCardsReceived(state);
                    }
                }
                case "STATE" -> {
                    if (parts.length >= 7) {
                        RoundStage stage = parseStage(parts[1]);
                        state.setStage(stage);
                        state.setAnteBet(parseInt(parts[2]));
                        state.setPairPlusBet(parseInt(parts[3]));
                        state.setPlayBet(parseInt(parts[4]));
                        state.setTotalWinnings(parseInt(parts[5]));
                        state.setStatusMessage(parts[6]);
                        state.setLastError("");
                        if (stage == RoundStage.WAITING_FOR_BET) {
                            state.setPlayerCards(Collections.emptyList());
                        }
                        if (listener != null) listener.onStateUpdated(state);
                    }
                }
                case "RESULT" -> {
                    if (parts.length >= 12) {
                        RoundResult result = new RoundResult(
                                parts[1],
                                parseCards(parts[2]),
                                parts[3],
                                parseCards(parts[4]),
                                parts[5],
                                Boolean.parseBoolean(parts[6]),
                                parseInt(parts[7]),
                                parseInt(parts[8]),
                                parseInt(parts[9]),
                                parseInt(parts[10]),
                                parts[11]
                        );
                        state.setLastResult(result);
                        state.setTotalWinnings(result.totalWinnings());
                        state.setStage(RoundStage.ROUND_OVER);
                        if (listener != null) listener.onResultReceived(state);
                    }
                }
                case "ERROR" -> {
                    String err = parts.length >= 2 ? parts[1] : "Unknown server error.";
                    state.setLastError(err);
                    if (listener != null) listener.onError(err);
                }
                case "GOODBYE" -> {
                    String reason = parts.length >= 2 && !parts[1].isBlank() ? parts[1] : "Disconnected by server.";
                    state.resetDisconnected(reason);
                    if (listener != null) listener.onDisconnected(reason);
                }
                case "PLAYERS" -> {
                    List<String> players = parts.length >= 2 && !parts[1].isBlank()
                            ? Arrays.asList(parts[1].split(","))
                            : Collections.emptyList();
                    state.setConnectedPlayers(players);
                    if (listener != null) listener.onPlayersUpdated(state);
                }
                case "TABLE" -> {
                    if (parts.length >= 11) {
                        state.setSeat1Name(parts[1]);
                        state.setSeat1Balance(parseInt(parts[2]));
                        state.setSeat1Status(parts[3]);
                        state.setSeat1Cards(parseCards(parts[4]));

                        state.setSeat2Name(parts[5]);
                        state.setSeat2Balance(parseInt(parts[6]));
                        state.setSeat2Status(parts[7]);
                        state.setSeat2Cards(parseCards(parts[8]));

                        state.setMySeat(parseInt(parts[9]));
                        state.setOtherPlayerBroke(Boolean.parseBoolean(parts[10]));
                        if (listener != null) listener.onTableUpdated(state);
                    }
                }
                case "LOBBY" -> {
                    if (parts.length >= 2) {
                        state.setStatusMessage(parts[1]);
                    }
                    if (listener != null) listener.onReturnToLobby(state);
                }
                default -> {
                    String err = "Unrecognized message from server: " + type;
                    state.setLastError(err);
                    if (listener != null) listener.onError(err);
                }
            }
        });
    }

    public void handleConnectionFailed(String reason) {
        Platform.runLater(() -> {
            state.resetDisconnected(reason);
            state.setLastError(reason);
            ClientNetworkListener listener = activeListener;
            if (listener != null) listener.onConnectionFailed(reason);
        });
    }

    public void handleDisconnected(String reason) {
        Platform.runLater(() -> {
            state.resetDisconnected(reason);
            ClientNetworkListener listener = activeListener;
            if (listener != null) listener.onDisconnected(reason);
        });
    }

    private static List<String> parseCards(String csv) {
        if (csv == null || csv.isBlank()) return Collections.emptyList();
        return Arrays.asList(csv.split(","));
    }

    private static int parseInt(String value) {
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static RoundStage parseStage(String value) {
        try {
            return RoundStage.valueOf(value.trim());
        } catch (IllegalArgumentException e) {
            return RoundStage.WAITING_FOR_BET;
        }
    }
}