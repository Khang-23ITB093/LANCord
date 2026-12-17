package edu.vku.lancord.client;

import edu.vku.lancord.client.ui.v2.app.AppBootstrap;
import edu.vku.lancord.client.ui.v2.app.ConnectionManager;
import javafx.application.Application;
import javafx.stage.Stage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class ClientMain extends Application {

    @Override
    public void start(Stage stage) throws IOException {
        Path baseDir = Paths.get("client_downloads");
        if (!Files.exists(baseDir)) {
            Files.createDirectories(baseDir);
        }

        System.setProperty("lancord.ui", "v2");
        AppBootstrap.boot(stage);
    }

    @Override
    public void stop() {
        ConnectionManager.close();
        System.exit(0);
    }

    public static void main(String[] args) {
        if (System.getProperty("java.net.preferIPv4Stack") == null) {
            System.setProperty("java.net.preferIPv4Stack", "true");
        }
        System.setProperty("lancord.ui", "v2");
        launch(args);
    }
}
