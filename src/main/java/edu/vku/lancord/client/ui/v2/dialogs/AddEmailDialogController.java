package edu.vku.lancord.client.ui.v2.dialogs;

import edu.vku.lancord.client.ui.v2.app.BackendProvider;
import edu.vku.lancord.client.ui.v2.components.IconButton;
import edu.vku.lancord.client.ui.v2.components.OtpInput;
import edu.vku.lancord.client.ui.v2.components.Toast;
import edu.vku.lancord.client.ui.v2.components.ToastLayer;
import edu.vku.lancord.client.ui.v2.router.Disposable;
import edu.vku.lancord.client.ui.v2.router.ViewRouter;
import edu.vku.lancord.client.ui.v2.state.AppState;
import edu.vku.lancord.common.model.ProfileView;
import edu.vku.lancord.common.model.User;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.net.URL;
import java.util.ResourceBundle;

/**
 * Thêm email: gửi mã thật qua server (SMTP hoặc dev-mode), xác thực bằng OTP.
 */
public class AddEmailDialogController implements Initializable, Disposable {

    @FXML private IconButton backBtn;
    @FXML private VBox stepEmailBox;
    @FXML private VBox stepOtpBox;
    @FXML private Label emailStepLabel;
    @FXML private TextField emailField;
    @FXML private Label emailError;
    @FXML private Label otpInstructionLabel;
    @FXML private Label expireLabel;
    @FXML private Hyperlink resendBtn;
    @FXML private Button sendCodeBtn;
    @FXML private OtpInput otpInput;
    @FXML private Label otpError;
    @FXML private Button verifyBtn;
    @FXML private Button cancelBtn;

    private String pendingEmail = "";
    private boolean verifyingCurrentEmail = false;
    private boolean onOtpStep = false;
    private Timeline expireTimeline;
    private Timeline resendTimeline;
    private int expireSeconds = 600;
    private int resendSeconds = 60;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        backBtn.setIcon("chevron-left", 18.0);
        backBtn.setOnAction(e -> handleBack());
        cancelBtn.setOnAction(e -> popBack());

        sendCodeBtn.setOnAction(e -> sendCode());
        verifyBtn.setOnAction(e -> verifyCode());
        verifyBtn.setDisable(true);
        otpInput.setOnChanged(code -> {
            hideOtpError();
            verifyBtn.setDisable(code == null || code.trim().length() != 6);
        });
        if (resendBtn != null) {
            resendBtn.setOnAction(e -> resendCode());
        }

        User me = AppState.getInstance().getCurrentUser();
        if (me instanceof ProfileView pv && pv.isEmailVerified()
                && pv.getEmail() != null && !pv.getEmail().isBlank()) {
            verifyingCurrentEmail = true;
            configureCurrentEmailStep(pv.getEmail());
        } else {
            configureNewEmailStep();
        }
        showStep(true);
    }

    private void configureCurrentEmailStep(String currentEmail) {
        if (emailStepLabel != null) {
            emailStepLabel.setText("Verify Current Email First *");
        }
        emailField.setText(maskLocal(currentEmail));
        emailField.setEditable(false);
        emailField.setDisable(true);
        sendCodeBtn.setText("Send code to current email");
        verifyBtn.setText("Verify Current Email");
    }

    private void configureNewEmailStep() {
        if (emailStepLabel != null) {
            emailStepLabel.setText("New Email Address *");
        }
        emailField.clear();
        emailField.setEditable(true);
        emailField.setDisable(false);
        sendCodeBtn.setText("Send verification code");
        verifyBtn.setText("Verify & Link Email");
    }

    private static String maskLocal(String email) {
        if (email == null || !email.contains("@")) return email == null ? "" : email;
        int at = email.indexOf('@');
        String local = email.substring(0, at);
        String domain = email.substring(at);
        return (local.length() <= 2 ? local.charAt(0) : local.substring(0, 2)) + "***" + domain;
    }

    private void handleBack() {
        if (onOtpStep) {
            stopTimers();
            hideOtpError();
            showStep(true);
        } else {
            popBack();
        }
    }

    private void sendCode() {
        if (verifyingCurrentEmail) {
            emailError.setVisible(false);
            emailError.setManaged(false);
            sendCodeBtn.setDisable(true);
            BackendProvider.profile().requestCurrentEmailVerification(
                    masked -> {
                        sendCodeBtn.setDisable(false);
                        otpInstructionLabel.setText("Enter the 6-digit code sent to your current email (" + masked + ")");
                        showStep(false);
                        otpInput.clear();
                        startCountdowns();
                        ToastLayer.show(Toast.Kind.INFO, "Verification code", "Code sent to " + masked);
                    },
                    err -> {
                        sendCodeBtn.setDisable(false);
                        emailError.setText(err);
                        emailError.setVisible(true);
                        emailError.setManaged(true);
                    });
            return;
        }

        String email = emailField.getText() != null ? emailField.getText().trim() : "";
        if (!isPlausibleEmail(email)) {
            emailError.setText("Enter a valid email address");
            emailError.setVisible(true);
            emailError.setManaged(true);
            return;
        }
        emailError.setVisible(false);
        emailError.setManaged(false);
        pendingEmail = email;

        sendCodeBtn.setDisable(true);
        BackendProvider.profile().requestEmailBind(email,
                masked -> {
                    sendCodeBtn.setDisable(false);
                    otpInstructionLabel.setText("Enter the 6-digit code sent to " + masked);
                    showStep(false);
                    otpInput.clear();
                    startCountdowns();
                    ToastLayer.show(Toast.Kind.INFO, "Verification code", "Code sent to " + masked);
                },
                err -> {
                    sendCodeBtn.setDisable(false);
                    emailError.setText(err);
                    emailError.setVisible(true);
                    emailError.setManaged(true);
                });
    }

    private void resendCode() {
        if (verifyingCurrentEmail) {
            resendBtn.setDisable(true);
            BackendProvider.profile().requestCurrentEmailVerification(
                    masked -> {
                        otpInput.clear();
                        startCountdowns();
                        ToastLayer.show(Toast.Kind.INFO, "Verification code", "New code sent to " + masked);
                    },
                    err -> {
                        resendBtn.setDisable(false);
                        otpInput.setError(err);
                    });
            return;
        }
        if (pendingEmail.isEmpty()) {
            return;
        }
        resendBtn.setDisable(true);
        BackendProvider.profile().requestEmailBind(pendingEmail,
                masked -> {
                    otpInput.clear();
                    startCountdowns();
                    ToastLayer.show(Toast.Kind.INFO, "Verification code", "New code sent to " + masked);
                },
                err -> {
                    resendBtn.setDisable(false);
                    otpInput.setError(err);
                });
    }

    private void verifyCode() {
        String code = otpInput.getCode();
        if (code == null || code.trim().length() != 6) {
            showOtpError("Enter the 6-digit code");
            return;
        }
        hideOtpError();
        verifyBtn.setDisable(true);

        if (verifyingCurrentEmail) {
            BackendProvider.profile().verifyCurrentEmailCode(code.trim(), () -> {
                verifyBtn.setDisable(false);
                stopTimers();
                verifyingCurrentEmail = false;
                configureNewEmailStep();
                showStep(true);
                ToastLayer.show(Toast.Kind.SUCCESS, "Confirmed", "Current email verified. Now enter your new email.");
            }, err -> {
                verifyBtn.setDisable(false);
                showOtpError(err);
                ToastLayer.show(Toast.Kind.ERROR, "Verification", err);
            });
            return;
        }

        BackendProvider.profile().verifyEmailBind(code.trim(), profile -> {
            verifyBtn.setDisable(false);
            stopTimers();
            if (profile != null) {
                AppState.getInstance().setCurrentUser(profile);
            }
            ToastLayer.show(Toast.Kind.SUCCESS, "Email linked", "Email verified successfully");
            popBack();
        }, err -> {
            verifyBtn.setDisable(false);
            showOtpError(err);
            ToastLayer.show(Toast.Kind.ERROR, "Verification", err);
        });
    }

    private void showOtpError(String message) {
        otpInput.setError(true);
        if (otpError != null) {
            otpError.setText(message != null ? message : "Invalid verification code");
            otpError.setVisible(true);
            otpError.setManaged(true);
        }
    }

    private void hideOtpError() {
        if (otpError != null) {
            otpError.setVisible(false);
            otpError.setManaged(false);
        }
    }

    private void startCountdowns() {
        stopTimers();
        expireSeconds = 600;
        resendSeconds = 60;
        if (expireLabel != null) {
            expireLabel.setText("Code expires in 10:00");
        }
        expireTimeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            expireSeconds--;
            if (expireLabel != null) {
                expireLabel.setText(String.format("Code expires in %02d:%02d",
                        Math.max(0, expireSeconds / 60), Math.max(0, expireSeconds % 60)));
            }
            if (expireSeconds <= 0) {
                expireTimeline.stop();
                otpInput.setError("Verification code has expired");
            }
        }));
        expireTimeline.setCycleCount(Timeline.INDEFINITE);
        expireTimeline.play();

        if (resendBtn != null) {
            resendBtn.setDisable(true);
            resendBtn.setText("Resend code (60s)");
            resendTimeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
                resendSeconds--;
                if (resendSeconds <= 0) {
                    resendTimeline.stop();
                    resendBtn.setText("Resend code");
                    resendBtn.setDisable(false);
                } else {
                    resendBtn.setText("Resend code (" + resendSeconds + "s)");
                }
            }));
            resendTimeline.setCycleCount(Timeline.INDEFINITE);
            resendTimeline.play();
        }
    }

    private void stopTimers() {
        if (expireTimeline != null) {
            expireTimeline.stop();
        }
        if (resendTimeline != null) {
            resendTimeline.stop();
        }
    }

    private void showStep(boolean emailStep) {
        onOtpStep = !emailStep;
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
        stopTimers();
    }
}
