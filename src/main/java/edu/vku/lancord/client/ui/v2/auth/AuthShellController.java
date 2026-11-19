package edu.vku.lancord.client.ui.v2.auth;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;

public class AuthShellController implements Initializable {
    private static AuthShellController currentInstance;

    public static AuthShellController getInstance() {
        return currentInstance;
    }

    @FXML private HBox authShellRoot;
    @FXML private VBox brandPanel;
    @FXML private StackPane formPanel;
    @FXML private StackPane cardHost;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        currentInstance = this;

        // Responsive behavior: hide brandPanel if window width < 1100px
        authShellRoot.widthProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                boolean showBrand = newVal.doubleValue() >= 1050;
                brandPanel.setVisible(showBrand);
                brandPanel.setManaged(showBrand);
            }
        });

        // Default: load SignIn form
        showSignIn();
    }

    private Object currentFormController;

    public Object getCurrentFormController() {
        return currentFormController;
    }

    public void loadForm(String fxmlPath) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            Node formNode = loader.load();
            currentFormController = loader.getController();
            cardHost.getChildren().setAll(formNode);
        } catch (IOException e) {
            System.err.println("Failed to load auth form: " + fxmlPath + " - " + e.getMessage());
        }
    }

    public void showSignIn() {
        loadForm("/edu/vku/lancord/client/ui/v2/auth/sign-in.fxml");
    }

    public void showSignUp() {
        loadForm("/edu/vku/lancord/client/ui/v2/auth/sign-up.fxml");
    }

    public void showResetPassword() {
        loadForm("/edu/vku/lancord/client/ui/v2/auth/reset-password.fxml");
    }
}
