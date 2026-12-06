package edu.uic.cs342.server;

import edu.uic.cs342.server.model.PlayerSession;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class ClientRegistry {

    private final AtomicInteger idGenerator = new AtomicInteger(101);
    private final ConcurrentHashMap<String, ClientHandler> handlers = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, PlayerSession> sessions = new ConcurrentHashMap<>();
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();

    public String nextClientId() {
        return String.valueOf(idGenerator.getAndIncrement());
    }

    public PlayerSession register(String clientId, String playerName, ClientHandler handler) {
        lock.writeLock().lock();
        try {
            PlayerSession session = new PlayerSession(clientId, playerName);
            handlers.put(clientId, handler);
            sessions.put(clientId, session);
            return session;
        } finally {
            lock.writeLock().unlock();
        }
    }

    public PlayerSession remove(String clientId) {
        lock.writeLock().lock();
        try {
            handlers.remove(clientId);
            return sessions.remove(clientId);
        } finally {
            lock.writeLock().unlock();
        }
    }

    public PlayerSession getSession(String clientId) {
        lock.readLock().lock();
        try {
            return sessions.get(clientId);
        } finally {
            lock.readLock().unlock();
        }
    }

    public int count() {
        lock.readLock().lock();
        try {
            return handlers.size();
        } finally {
            lock.readLock().unlock();
        }
    }

    public List<String> snapshotClientSummaries() {
        lock.readLock().lock();
        try {
            List<String> list = new ArrayList<>(sessions.size());
            for (PlayerSession session : sessions.values()) {
                synchronized (session) {
                    list.add(session.summaryLabel());
                }
            }
            list.sort(String::compareTo);
            return list;
        } finally {
            lock.readLock().unlock();
        }
    }

    public void disconnectAll(String reason) {
        List<ClientHandler> snapshot;
        lock.writeLock().lock();
        try {
            snapshot = new ArrayList<>(handlers.values());
            handlers.clear();
            sessions.clear();
        } finally {
            lock.writeLock().unlock();
        }
        for (ClientHandler handler : snapshot) {
            handler.shutdown(reason);
        }
    }

    public List<String> snapshotPlayerNames() {
        lock.readLock().lock();
        try {
            List<String> names = new ArrayList<>(sessions.size());
            for (PlayerSession session : sessions.values()) {
                synchronized (session) {
                    names.add(session.getPlayerName());
                }
            }
            names.sort(String.CASE_INSENSITIVE_ORDER);
            return names;
        } finally {
            lock.readLock().unlock();
        }
    }

    public void broadcastLine(String message) {
        List<ClientHandler> snapshot;
        lock.readLock().lock();
        try {
            snapshot = new ArrayList<>(handlers.values());
        } finally {
            lock.readLock().unlock();
        }
        for (ClientHandler handler : snapshot) {
            handler.sendLine(message);
        }
    }

    public ClientHandler getHandler(String clientId) {
        lock.readLock().lock();
        try {
            return handlers.get(clientId);
        } finally {
            lock.readLock().unlock();
        }
    }

    public List<PlayerSession> getAllSessions() {
        lock.readLock().lock();
        try {
            return new ArrayList<>(sessions.values());
        } finally {
            lock.readLock().unlock();
        }
    }
}