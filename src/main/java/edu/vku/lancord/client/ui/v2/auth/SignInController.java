package edu.vku.lancord.client.ui.v2.auth;

import edu.vku.lancord.client.ui.v2.app.AppBootstrap;
import edu.vku.lancord.client.ui.v2.app.BackendProvider;
import edu.vku.lancord.client.ui.v2.app.ConnectionManager;
import edu.vku.lancord.client.ui.v2.app.ServerConfig;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.util.ResourceBundle;

/**
 * Đăng nhập thật: mở TCP tới server (IP/port trong "Server settings"), gửi LOGIN,
 * chờ LOGIN_RESP rồi mới chuyển sang AppShell.
 */
public class SignInController implements Initializable {

    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Hyperlink forgotLink;
    @FXML private CheckBox rememberCheck;
    @FXML private Button signInBtn;
    @FXML private Button createAccountLink;
    @FXML private Hyperlink serverSettingsToggle;
    @FXML private VBox serverSettingsBox;
    @FXML private TextField serverIpField;
    @FXML private TextField serverPortField;
    @FXML private Label formError;

    private boolean settingsExpanded;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        serverIpField.setText(ServerConfig.getHost());
        serverPortField.setText(String.valueOf(ServerConfig.getPort()));

        String remembered = ServerConfig.getRememberedUser();
        if (!remembered.isBlank()) {
            usernameField.setText(remembered);
            rememberCheck.setSelected(true);
        }

        serverSettingsToggle.setOnAction(e -> toggleServerSettings());
        forgotLink.setOnAction(e -> openResetPassword());
        createAccountLink.setOnAction(e -> openSignUp());

        signInBtn.setOnAction(e -> handleSignIn());
        usernameField.setOnAction(e -> passwordField.requestFocus());
        passwordField.setOnAction(e -> handleSignIn());

        usernameField.textProperty().addListener((obs, oldVal, newVal) -> hideError());
        passwordField.textProperty().addListener((obs, oldVal, newVal) -> hideError());
        serverIpField.textProperty().addListener((obs, oldVal, newVal) -> hideError());
        serverPortField.textProperty().addListener((obs, oldVal, newVal) -> hideError());
    }

    private void toggleServerSettings() {
        settingsExpanded = !settingsExpanded;
        serverSettingsBox.setVisible(settingsExpanded);
        serverSettingsBox.setManaged(settingsExpanded);
        serverSettingsToggle.setText((settingsExpanded ? "▾ " : "▸ ") + "Server settings");
    }

    private void openResetPassword() {
        if (AuthShellController.getInstance() != null) {
            AuthShellController.getInstance().showResetPassword();
        }
    }

    private void openSignUp() {
        if (AuthShellController.getInstance() != null) {
            AuthShellController.getInstance().showSignUp();
        }
    }

    private void handleSignIn() {
        String username = usernameField.getText() == null ? "" : usernameField.getText().trim();
        String password = passwordField.getText() == null ? "" : passwordField.getText();
        String host = serverIpField.getText() == null ? "" : serverIpField.getText().trim();
        int port = ServerConfig.parsePort(serverPortField.getText());

        if (username.isEmpty()) {
            showError("Username is required");
            usernameField.requestFocus();
            return;
        }
        if (password.isEmpty()) {
            showError("Password is required");
            passwordField.requestFocus();
            return;
        }
        if (host.isEmpty()) {
            showError("Server IP is required");
            serverIpField.requestFocus();
            return;
        }
        if (port < 0) {
            showError("Port must be a number between 1024 and 65535");
            serverPortField.requestFocus();
            return;
        }

        ServerConfig.setHost(host);
        ServerConfig.setPort(port);
        if (rememberCheck.isSelected()) {
            ServerConfig.rememberUser(username);
        }

        setBusy(true);
        ConnectionManager.connectAsync(host, port,
                () -> BackendProvider.session().signIn(username, password,
                        ok -> {
                            setBusy(false);
                            hideError();
                            AppBootstrap.showApp();
                        },
                        err -> {
                            setBusy(false);
                            showError(err == null ? "Sign in failed" : err);
                        }),
                err -> {
                    setBusy(false);
                    showError(err == null ? "Cannot reach server" : err);
                });
    }

    private void setBusy(boolean busy) {
        signInBtn.setDisable(busy);
        createAccountLink.setDisable(busy);
        signInBtn.setText(busy ? "Connecting…" : "Sign in");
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
