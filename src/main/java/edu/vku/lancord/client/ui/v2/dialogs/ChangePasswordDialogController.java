package edu.vku.lancord.client.ui.v2.dialogs;

import edu.vku.lancord.client.ui.v2.app.BackendProvider;
import edu.vku.lancord.client.ui.v2.components.IconButton;
import edu.vku.lancord.client.ui.v2.components.Toast;
import edu.vku.lancord.client.ui.v2.components.ToastLayer;
import edu.vku.lancord.client.ui.v2.router.Disposable;
import edu.vku.lancord.client.ui.v2.router.ViewRouter;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;

import java.net.URL;
import java.util.ResourceBundle;

/**
 * Đổi mật khẩu trực tiếp: xác nhận mật khẩu hiện tại → nhập mật khẩu mới (không cần OTP email).
 */
public class ChangePasswordDialogController implements Initializable, Disposable {

    @FXML private IconButton backBtn;
    @FXML private PasswordField currentPasswordField;
    @FXML private PasswordField newPasswordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private Label errorLabel;
    @FXML private Button cancelBtn;
    @FXML private Button saveBtn;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        backBtn.setIcon("chevron-left", 18.0);
        backBtn.setOnAction(e -> popBack());
        cancelBtn.setOnAction(e -> popBack());
        saveBtn.setOnAction(e -> handleSave());

        currentPasswordField.textProperty().addListener((obs, ov, nv) -> hideError());
        newPasswordField.textProperty().addListener((obs, ov, nv) -> hideError());
        confirmPasswordField.textProperty().addListener((obs, ov, nv) -> hideError());
    }

    private void handleSave() {
        String current = currentPasswordField.getText() == null ? "" : currentPasswordField.getText();
        String newPassword = newPasswordField.getText() == null ? "" : newPasswordField.getText();
        String confirm = confirmPasswordField.getText() == null ? "" : confirmPasswordField.getText();

        if (current.isEmpty() || newPassword.isEmpty() || confirm.isEmpty()) {
            showError("Please fill in all password fields");
            return;
        }
        if (!newPassword.equals(confirm)) {
            showError("New passwords do not match");
            return;
        }
        if (newPassword.length() < 6) {
            showError("Password must be at least 6 characters");
            return;
        }
        if (newPassword.equals(current)) {
            showError("New password must be different from current password");
            return;
        }

        hideError();
        saveBtn.setDisable(true);
        BackendProvider.profile().changePassword(current, null, newPassword, ok -> {
            saveBtn.setDisable(false);
            ToastLayer.show(Toast.Kind.SUCCESS, "Password updated", "Your password has been changed");
            popBack();
        }, err -> {
            saveBtn.setDisable(false);
            showError(err);
            ToastLayer.show(Toast.Kind.ERROR, "Change password", err);
        });
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void hideError() {
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }

    private void popBack() {
        if (ViewRouter.getMainRouter() != null) {
            ViewRouter.getMainRouter().pop();
        }
    }

    @Override
    public void onDispose() {
        // Không giữ subscription.
    }
}
