package edu.uic.cs342.client;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class SceneNavigator {

    private final Stage stage;
    private final NetworkClient networkClient;
    private final ClientGameState gameState;
    private final ServerMessageHandler messageHandler;

    public SceneNavigator(Stage stage, NetworkClient networkClient, ClientGameState gameState) {
        this.stage = stage;
        this.networkClient = networkClient;
        this.gameState = gameState;
        this.messageHandler = new ServerMessageHandler(gameState);

        this.networkClient.setOnMessage(messageHandler::handleRawMessage);
        this.networkClient.setOnConnectionFailed(messageHandler::handleConnectionFailed);
        this.networkClient.setOnDisconnected(messageHandler::handleDisconnected);
    }

    public NetworkClient getNetworkClient() { return networkClient; }
    public ClientGameState getGameState() { return gameState; }
    public ServerMessageHandler getMessageHandler() { return messageHandler; }

    public void showConnectionScreen() {
        loadScreen("connection.fxml", "Three Card Poker — Connect");
    }

    public void showGameScreen() {
        loadScreen("game.fxml", "Three Card Poker — Game");
    }

    public void showResultsScreen() {
        loadScreen("results.fxml", "Three Card Poker — Results");
    }

    public void showLobbyScreen() {
        loadScreen("lobby.fxml", "Three Card Poker — Lobby");
    }

    private void loadScreen(String resource, String title) {
        try {
            FXMLLoader loader = new FXMLLoader(ClientApp.class.getResource("/edu/uic/cs342/client/" + resource));
            loader.setControllerFactory(type -> {
                if (type == ConnectionController.class) return new ConnectionController(this);
                if (type == GameController.class) return new GameController(this);
                if (type == ResultsController.class) return new ResultsController(this);
                if (type == LobbyController.class) return new LobbyController(this);
                try {
                    return type.getDeclaredConstructor().newInstance();
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });

            Parent root = loader.load();
            Object controller = loader.getController();
            if (controller instanceof ClientNetworkListener listener) {
                messageHandler.setActiveListener(listener);
            }

            Scene scene = new Scene(root, 800, 580);
            scene.getStylesheets().add(ClientApp.class.getResource("/edu/uic/cs342/client/client.css").toExternalForm());
            stage.setTitle(title);
            stage.setScene(scene);
        } catch (IOException e) {
            throw new RuntimeException("Failed to load screen: " + resource, e);
        }
    }
}