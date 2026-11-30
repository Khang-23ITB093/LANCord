package edu.vku.lancord.client.ui.v2.dialogs;

import edu.vku.lancord.client.ui.v2.app.BackendProvider;
import edu.vku.lancord.client.ui.v2.components.IconButton;
import edu.vku.lancord.client.ui.v2.components.OtpInput;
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
 * Đổi mật khẩu 2 bước: xác nhận mật khẩu hiện tại → server gửi mã qua email → nhập mã + mật khẩu mới.
 */
public class ChangePasswordDialogController implements Initializable, Disposable {

    @FXML private IconButton backBtn;
    @FXML private PasswordField currentPasswordField;
    @FXML private PasswordField newPasswordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private Label errorLabel;
    @FXML private OtpInput otpInput;
    @FXML private Button cancelBtn;
    @FXML private Button saveBtn;

    private boolean codeRequested;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        backBtn.setIcon("chevron-left", 18.0);
        backBtn.setOnAction(e -> popBack());
        cancelBtn.setOnAction(e -> popBack());
        saveBtn.setOnAction(e -> handleSave());
    }

    private void handleSave() {
        String current = currentPasswordField.getText() == null ? "" : currentPasswordField.getText();
        String newPassword = newPasswordField.getText() == null ? "" : newPasswordField.getText();
        String confirm = confirmPasswordField.getText() == null ? "" : confirmPasswordField.getText();

        if (current.isEmpty() || newPassword.isEmpty()) {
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

        if (!codeRequested) {
            requestCode(current);
            return;
        }

        String code = otpInput.getCode();
        if (code == null || code.trim().length() != 6) {
            otpInput.setError("Enter the 6-digit verification code");
            return;
        }
        verifyCode(current, code.trim(), newPassword);
    }

    private void requestCode(String currentPassword) {
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
        saveBtn.setDisable(true);
        BackendProvider.profile().requestPasswordChange(currentPassword, masked -> {
            saveBtn.setDisable(false);
            codeRequested = true;
            saveBtn.setText("Confirm change");
            otpInput.setVisible(true);
            otpInput.setManaged(true);
            otpInput.clear();
            ToastLayer.show(Toast.Kind.INFO, "Verification code",
                    "A 6-digit code was sent to " + masked);
        }, err -> {
            saveBtn.setDisable(false);
            showError(err);
        });
    }

    private void verifyCode(String currentPassword, String code, String newPassword) {
        saveBtn.setDisable(true);
        BackendProvider.profile().changePassword(currentPassword, code, newPassword, ok -> {
            saveBtn.setDisable(false);
            ToastLayer.show(Toast.Kind.SUCCESS, "Password updated", "Your password has been changed");
            popBack();
        }, err -> {
            saveBtn.setDisable(false);
            otpInput.setError(true);
            showError(err);
            ToastLayer.show(Toast.Kind.ERROR, "Change password", err);
        });
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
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
