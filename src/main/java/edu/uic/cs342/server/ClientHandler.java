package edu.uic.cs342.server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;

public class ClientHandler implements Runnable {

    private final String clientId;
    private final Socket socket;
    private final GameCoordinator coordinator;
    private final ServerEventListener listener;
    private final AtomicBoolean closed = new AtomicBoolean(false);
    private PrintWriter out;

    public ClientHandler(String clientId, Socket socket, GameCoordinator coordinator, ServerEventListener listener) {
        this.clientId = clientId;
        this.socket = socket;
        this.coordinator = coordinator;
        this.listener = listener;
    }

    public String getClientId() {
        return clientId;
    }

    @Override
    public void run() {
        String disconnectReason = "Connection closed";
        try (BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter writer = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true)) {

            this.out = writer;
            String line;
            while (!closed.get() && (line = in.readLine()) != null) {
                if (handleMessage(line.trim())) {
                    disconnectReason = "Client quit";
                    break;
                }
            }
        } catch (IOException e) {
            if (!closed.get()) {
                disconnectReason = "Network error: " + e.getMessage();
                listener.onError("Client [" + clientId + "] I/O error: " + e.getMessage());
            } else {
                disconnectReason = "Server shutdown";
            }
        } finally {
            closeSocketQuietly();
            coordinator.handleDisconnect(clientId, disconnectReason);
        }
    }

    private boolean handleMessage(String line) {
        if (line.isEmpty()) {
            sendLine("ERROR|Empty message received.");
            return false;
        }

        String[] parts = line.split("\\|", -1);
        String command = parts[0].toUpperCase();

        try {
            switch (command) {
                case "JOIN" -> {
                    if (parts.length < 2) {
                        sendLine("ERROR|Malformed JOIN command. Expected JOIN|<name>.");
                    } else {
                        coordinator.handleJoin(this, parts[1]);
                    }
                }
                case "BET" -> {
                    if (parts.length < 3) {
                        sendLine("ERROR|Malformed BET command. Expected BET|<ante>|<pairPlus>.");
                    } else {
                        coordinator.handleBet(this, parts[1], parts[2]);
                    }
                }
                case "PLAY" -> coordinator.handlePlay(this);
                case "FOLD" -> coordinator.handleFold(this);
                case "NEW_ROUND" -> coordinator.handleNewRound(this);
                case "START_GAME" -> coordinator.handleStartGame(this);
                case "RETURN_LOBBY" -> coordinator.handleReturnLobby(this);
                case "QUIT" -> {
                    sendLine("GOODBYE|Disconnected from server.");
                    return true;
                }
                default -> {
                    listener.onError("Malformed command from [" + clientId + "]: " + line);
                    sendLine("ERROR|Unknown command: " + command);
                }
            }
        } catch (Exception e) {
            listener.onError("Error processing command from [" + clientId + "]: " + e.getMessage());
            sendLine("ERROR|Server could not process request.");
        }
        return false;
    }

    public synchronized void sendLine(String message) {
        if (out != null && !closed.get()) {
            out.println(message);
        }
    }

    public void shutdown(String reason) {
        if (closed.compareAndSet(false, true)) {
            sendLine("GOODBYE|" + reason);
            closeSocketQuietly();
        }
    }

    private void closeSocketQuietly() {
        closed.set(true);
        try {
            if (!socket.isClosed()) {
                socket.close();
            }
        } catch (IOException ignored) { }
    }
}