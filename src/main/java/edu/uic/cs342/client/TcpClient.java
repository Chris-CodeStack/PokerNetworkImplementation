package edu.uic.cs342.client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

public class TcpClient implements NetworkClient {

    private static final int CONNECT_TIMEOUT_MS = 4000;

    private final ExecutorService writeExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "poker-client-writer");
        t.setDaemon(true);
        return t;
    });

    private final AtomicBoolean connected = new AtomicBoolean(false);
    private volatile Socket socket;
    private volatile PrintWriter out;

    private volatile Consumer<String> onMessage = msg -> { };
    private volatile Consumer<String> onConnectionFailed = msg -> { };
    private volatile Consumer<String> onDisconnected = msg -> { };

    @Override
    public void setOnMessage(Consumer<String> onMessage) {
        this.onMessage = onMessage != null ? onMessage : msg -> { };
    }

    @Override
    public void setOnConnectionFailed(Consumer<String> onConnectionFailed) {
        this.onConnectionFailed = onConnectionFailed != null ? onConnectionFailed : msg -> { };
    }

    @Override
    public void setOnDisconnected(Consumer<String> onDisconnected) {
        this.onDisconnected = onDisconnected != null ? onDisconnected : msg -> { };
    }

    @Override
    public void connect(String host, int port, String playerName) {
        Thread connectThread = new Thread(() -> {
            closeSocketQuietly();
            try {
                Socket s = new Socket();
                s.connect(new InetSocketAddress(host, port), CONNECT_TIMEOUT_MS);
                this.socket = s;
                this.out = new PrintWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8), true);
                this.connected.set(true);

                sendRaw("JOIN|" + sanitize(playerName));
                listenLoop(s);
            } catch (IOException e) {
                connected.set(false);
                onConnectionFailed.accept("Could not connect to " + host + ":" + port + " (" + e.getMessage() + ")");
            }
        }, "poker-client-listener");
        connectThread.setDaemon(true);
        connectThread.start();
    }

    private void listenLoop(Socket s) {
        String disconnectReason = "Disconnected from server.";
        try (BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while (connected.get() && (line = in.readLine()) != null) {
                onMessage.accept(line);
                if (line.startsWith("GOODBYE")) {
                    String[] parts = line.split("\\|", 2);
                    disconnectReason = parts.length > 1 && !parts[1].isBlank() ? parts[1] : "Server closed connection.";
                    break;
                }
            }
        } catch (IOException e) {
            if (connected.get()) {
                disconnectReason = "Lost connection to server: " + e.getMessage();
            }
        } finally {
            boolean wasConnected = connected.getAndSet(false);
            closeSocketQuietly();
            if (wasConnected) {
                onDisconnected.accept(disconnectReason);
            }
        }
    }

    @Override
    public void sendBet(int ante, int pairPlus) {
        sendRaw("BET|" + ante + "|" + pairPlus);
    }

    @Override
    public void sendPlay() {
        sendRaw("PLAY");
    }

    @Override
    public void sendFold() {
        sendRaw("FOLD");
    }

    @Override
    public void sendNewRound() {
        sendRaw("NEW_ROUND");
    }

    @Override
    public void disconnect() {
        if (!connected.getAndSet(false)) {
            closeSocketQuietly();
            return;
        }
        writeExecutor.submit(() -> {
            if (out != null) {
                out.println("QUIT");
            }
            closeSocketQuietly();
            onDisconnected.accept("Disconnected.");
        });
    }

    @Override
    public boolean isConnected() {
        return connected.get();
    }

    private void sendRaw(String line) {
        writeExecutor.submit(() -> {
            PrintWriter writer = this.out;
            if (writer != null && connected.get()) {
                writer.println(line);
            }
        });
    }

    private void closeSocketQuietly() {
        try {
            Socket s = this.socket;
            if (s != null && !s.isClosed()) {
                s.close();
            }
        } catch (IOException ignored) { }
    }

    private static String sanitize(String value) {
        if (value == null) return "";
        return value.replace("|", " ").replace("\r", "").replace("\n", " ").trim();
    }

    @Override
    public void sendStartGame() {
        sendRaw("START_GAME");
    }

    @Override
    public void sendReturnLobby() {
        sendRaw("RETURN_LOBBY");
    }
}