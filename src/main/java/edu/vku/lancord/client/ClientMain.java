package edu.vku.lancord.client;

import atlantafx.base.theme.PrimerDark;
import edu.vku.lancord.client.ui.LoginController;
import edu.vku.lancord.client.ui.v2.app.AppBootstrap;
import edu.vku.lancord.client.ui.v2.app.ConnectionManager;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class ClientMain extends Application {

    private static Stage primaryStage;

    @Override
    public void start(Stage stage) throws IOException {
        primaryStage = stage;

        java.nio.file.Path baseDir = java.nio.file.Paths.get("client_downloads");
        if (!java.nio.file.Files.exists(baseDir)) {
            java.nio.file.Files.createDirectories(baseDir);
        }

        stage.setOnCloseRequest(event -> cleanup());

        if (isV2Requested()) {
            startV2(stage);
        } else {
            startV1(stage);
        }
    }

    private boolean isV2Requested() {
        if ("v2".equalsIgnoreCase(System.getProperty("lancord.ui"))) {
            return true;
        }
        if (getParameters() == null) {
            return false;
        }
        for (String arg : getParameters().getRaw()) {
            if ("--ui-v2".equalsIgnoreCase(arg) || "-Dlancord.ui=v2".equalsIgnoreCase(arg) || "v2".equalsIgnoreCase(arg)) {
                return true;
            }
        }
        return false;
    }

    private void startV1(Stage stage) {
        Application.setUserAgentStylesheet(new PrimerDark().getUserAgentStylesheet());
        switchScene("login.fxml", "LANCord - Login");
        stage.show();
    }

    /**
     * UI v2: luôn vào màn đăng nhập.
     */
    private void startV2(Stage stage) {
        AppBootstrap.boot(stage);
    }

    @Override
    public void stop() {
        cleanup();
    }

    private static void cleanup() {
        ConnectionManager.close();
        try {
            if (LoginController.connection != null) {
                LoginController.connection.close();
            }
        } catch (Exception e) {
            System.err.println("[ClientMain] Lỗi đóng kết nối v1: " + e.getMessage());
        }
        System.exit(0);
    }

    public static java.nio.file.Path getDownloadDir() {
        String username = "default";
        if (LoginController.currentUser != null && LoginController.currentUser.getUsername() != null) {
            String u = LoginController.currentUser.getUsername().trim();
            if (!u.isEmpty()) {
                username = u;
            }
        }
        java.nio.file.Path path = java.nio.file.Paths.get("client_downloads", username);
        if (!java.nio.file.Files.exists(path)) {
            try {
                java.nio.file.Files.createDirectories(path);
            } catch (IOException e) {
                System.err.println("Could not create download directory: " + e.getMessage());
            }
        }
        return path;
    }

    public static void switchScene(String fxml, String title) {
        try {
            FXMLLoader fxmlLoader = new FXMLLoader(ClientMain.class.getResource("/edu/vku/lancord/client/ui/" + fxml));
            Parent root = fxmlLoader.load();
            Scene scene = new Scene(root);
            primaryStage.setTitle(title);
            primaryStage.setScene(scene);
        } catch (IOException e) {
            System.err.println("Failed to load scene " + fxml + ": " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
