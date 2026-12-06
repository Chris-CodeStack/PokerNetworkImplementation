package edu.uic.cs342.server;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Collections;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

public class PokerServer {

    private final int port;
    private final ServerEventListener listener;
    private final ClientRegistry registry = new ClientRegistry();
    private final GameCoordinator coordinator;

    private final AtomicBoolean running = new AtomicBoolean(false);
    private ServerSocket serverSocket;
    private Thread acceptThread;
    private ExecutorService clientPool;

    public PokerServer(int port, ServerEventListener listener) {
        this.port = port;
        this.listener = listener;
        this.coordinator = new GameCoordinator(registry, listener);
    }

    public int getPort() {
        return port;
    }

    public boolean isRunning() {
        return running.get();
    }

    public void start() {
        if (!running.compareAndSet(false, true)) {
            return;
        }

        clientPool = Executors.newCachedThreadPool();
        acceptThread = new Thread(this::acceptLoop, "poker-server-accept");
        acceptThread.setDaemon(true);
        acceptThread.start();
    }

    private void acceptLoop() {
        try (ServerSocket ss = new ServerSocket(port)) {
            this.serverSocket = ss;
            listener.onServerStatusChanged(true, port);
            listener.onLog("Server started on port " + port + ".");

            while (running.get()) {
                Socket socket = ss.accept();
                String clientId = registry.nextClientId();
                ClientHandler handler = new ClientHandler(clientId, socket, coordinator, listener);
                clientPool.submit(handler);
            }
        } catch (IOException e) {
            if (running.get()) {
                listener.onError("Server socket error on port " + port + ": " + e.getMessage());
            }
        } finally {
            running.set(false);
            registry.disconnectAll("Server stopped.");
            if (clientPool != null) {
                clientPool.shutdownNow();
            }
            listener.onClientListChanged(Collections.emptyList());
            listener.onServerStatusChanged(false, port);
            listener.onLog("Server stopped.");
        }
    }

    public void stop() {
        if (!running.compareAndSet(true, false)) {
            return;
        }
        Thread stopper = new Thread(() -> {
            registry.disconnectAll("Server shutting down.");
            try {
                if (serverSocket != null && !serverSocket.isClosed()) {
                    serverSocket.close();
                }
            } catch (IOException e) {
                listener.onError("Error closing server socket: " + e.getMessage());
            }
        }, "poker-server-stop");
        stopper.setDaemon(true);
        stopper.start();
    }
}