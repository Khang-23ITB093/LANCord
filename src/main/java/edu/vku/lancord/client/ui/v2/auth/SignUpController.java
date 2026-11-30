package edu.vku.lancord.client.ui.v2.auth;

import edu.vku.lancord.client.ui.v2.app.BackendProvider;
import edu.vku.lancord.client.ui.v2.app.ConnectionManager;
import edu.vku.lancord.client.ui.v2.app.ServerConfig;
import edu.vku.lancord.client.ui.v2.components.Toast;
import edu.vku.lancord.client.ui.v2.components.ToastLayer;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;

import java.net.URL;
import java.util.ResourceBundle;

public class SignUpController implements Initializable {
    @FXML private TextField usernameField;
    @FXML private TextField displayNameField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmField;
    @FXML private CheckBox rulesCheck;
    @FXML private Button createBtn;
    @FXML private Hyperlink signInLink;
    @FXML private Label formError;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        rulesCheck.selectedProperty().addListener((obs, oldVal, newVal) -> {
            createBtn.setDisable(!newVal);
        });

        signInLink.setOnAction(e -> {
            if (AuthShellController.getInstance() != null) {
                AuthShellController.getInstance().showSignIn();
            }
        });

        createBtn.setOnAction(e -> handleSignUp());

        usernameField.textProperty().addListener((obs, oldVal, newVal) -> hideError());
        passwordField.textProperty().addListener((obs, oldVal, newVal) -> hideError());
        confirmField.textProperty().addListener((obs, oldVal, newVal) -> hideError());
    }

    private void handleSignUp() {
        String username = usernameField.getText().trim();
        String displayName = displayNameField.getText().trim();
        String password = passwordField.getText();
        String confirm = confirmField.getText();

//        if (username.length() < 3 || username.contains(" ")) {
//            showError("Username must be at least 3 characters with no spaces");
//            usernameField.requestFocus();
//            return;
//        }
//        if (password.length() < 6) {
//            showError("Password must be at least 6 characters");
//            passwordField.requestFocus();
//            return;
//        }
        if (!password.equals(confirm)) {
            showError("Passwords do not match");
            confirmField.requestFocus();
            return;
        }

        createBtn.setDisable(true);
        ConnectionManager.connectAsync(ServerConfig.getHost(), ServerConfig.getPort(),
            () -> BackendProvider.session().signUp(username, displayName.isEmpty() ? username : displayName, password,
                success -> {
                    createBtn.setDisable(false);
                    ToastLayer.show(Toast.Kind.SUCCESS, "Account Created", "You can now sign in as @" + username);
                    if (AuthShellController.getInstance() != null) {
                        AuthShellController.getInstance().showSignIn();
                    }
                },
                err -> {
                    createBtn.setDisable(false);
                    showError(err);
                }),
            err -> {
                createBtn.setDisable(false);
                showError(err);
            });
    }

    private void showError(String msg) {
        formError.setText(msg);
        formError.setVisible(true);
        formError.setManaged(true);
    }

    private void hideError() {
        formError.setVisible(false);
        formError.setManaged(false);
    }
}
