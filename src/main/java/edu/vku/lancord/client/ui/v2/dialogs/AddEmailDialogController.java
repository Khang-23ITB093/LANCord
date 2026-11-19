package edu.vku.lancord.client.ui.v2.dialogs;

import edu.vku.lancord.client.ui.v2.app.BackendProvider;
import edu.vku.lancord.client.ui.v2.components.IconButton;
import edu.vku.lancord.client.ui.v2.components.OtpInput;
import edu.vku.lancord.client.ui.v2.components.Toast;
import edu.vku.lancord.client.ui.v2.components.ToastLayer;
import edu.vku.lancord.client.ui.v2.router.Disposable;
import edu.vku.lancord.client.ui.v2.router.ViewRouter;
import edu.vku.lancord.client.ui.v2.state.AppState;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.util.ResourceBundle;

/**
 * Thêm email: gửi mã thật qua server (SMTP hoặc dev-mode), xác thực bằng OTP.
 */
public class AddEmailDialogController implements Initializable, Disposable {

    @FXML private IconButton backBtn;
    @FXML private VBox stepEmailBox;
    @FXML private VBox stepOtpBox;
    @FXML private TextField emailField;
    @FXML private Label emailError;
    @FXML private Label otpInstructionLabel;
    @FXML private Button sendCodeBtn;
    @FXML private OtpInput otpInput;
    @FXML private Button verifyBtn;
    @FXML private Button cancelBtn;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        backBtn.setIcon("chevron-left", 18.0);
        backBtn.setOnAction(e -> popBack());
        cancelBtn.setOnAction(e -> popBack());

        sendCodeBtn.setOnAction(e -> sendCode());
        verifyBtn.setOnAction(e -> verifyCode());

        showStep(true);
    }

    private void sendCode() {
        String email = emailField.getText() != null ? emailField.getText().trim() : "";
        if (!isPlausibleEmail(email)) {
            emailError.setText("Enter a valid email address");
            emailError.setVisible(true);
            emailError.setManaged(true);
            return;
        }
        emailError.setVisible(false);
        emailError.setManaged(false);

        sendCodeBtn.setDisable(true);
        BackendProvider.profile().requestEmailBind(email,
                masked -> {
                    sendCodeBtn.setDisable(false);
                    otpInstructionLabel.setText("Enter the 6-digit code sent to " + masked);
                    showStep(false);
                    otpInput.clear();
                    ToastLayer.show(Toast.Kind.INFO, "Verification code", "Code sent to " + masked);
                },
                err -> {
                    sendCodeBtn.setDisable(false);
                    emailError.setText(err);
                    emailError.setVisible(true);
                    emailError.setManaged(true);
                });
    }

    private void verifyCode() {
        String code = otpInput.getCode();
        if (code == null || code.trim().length() != 6) {
            otpInput.setError("Enter the 6-digit code");
            return;
        }
        verifyBtn.setDisable(true);
        BackendProvider.profile().verifyEmailBind(code.trim(), profile -> {
            verifyBtn.setDisable(false);
            if (profile != null) {
                AppState.getInstance().setCurrentUser(profile);
            }
            ToastLayer.show(Toast.Kind.SUCCESS, "Email linked", "Email verified successfully");
            popBack();
        }, err -> {
            verifyBtn.setDisable(false);
            otpInput.setError(err);
        });
    }

    private void showStep(boolean emailStep) {
        stepEmailBox.setVisible(emailStep);
        stepEmailBox.setManaged(emailStep);
        stepOtpBox.setVisible(!emailStep);
        stepOtpBox.setManaged(!emailStep);
    }

    private boolean isPlausibleEmail(String email) {
        return email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$") && email.length() <= 190;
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
