package edu.uic.cs342.server;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.net.URL;

public class ServerApp extends Application {

    private ServerController controller;

    @Override
    public void start(Stage stage) throws Exception {
        URL url = ServerApp.class.getResource("/edu/uic/cs342/server/server.fxml");
        FXMLLoader loader = new FXMLLoader(url);
        Parent root = loader.load();
        controller = loader.getController();

        Scene scene = new Scene(root, 820, 560);
        scene.getStylesheets().add(ServerApp.class.getResource("/edu/uic/cs342/server/server.css").toExternalForm());
        stage.setTitle("CS 342 — Three Card Poker Server");
        stage.setScene(scene);
        stage.setOnCloseRequest(e -> controller.shutdownIfRunning());
        stage.show();
    }

    @Override
    public void stop() {
        if (controller != null) {
            controller.shutdownIfRunning();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}