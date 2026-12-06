package edu.uic.cs342.client;

import javafx.application.Application;
import javafx.stage.Stage;

public class ClientApp extends Application {

    private NetworkClient networkClient;

    @Override
    public void start(Stage stage) {
        networkClient = new TcpClient();
        ClientGameState state = new ClientGameState();
        SceneNavigator navigator = new SceneNavigator(stage, networkClient, state);
        navigator.showConnectionScreen();
        stage.setOnCloseRequest(e -> networkClient.disconnect());
        stage.show();
    }

    @Override
    public void stop() {
        if (networkClient != null) {
            networkClient.disconnect();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}