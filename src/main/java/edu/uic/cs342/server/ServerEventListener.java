package edu.uic.cs342.server;

import java.util.List;

public interface ServerEventListener {
    void onServerStatusChanged(boolean running, int port);
    void onClientListChanged(List<String> clientSummaries);
    void onLog(String message);
    void onError(String errorMessage);
}