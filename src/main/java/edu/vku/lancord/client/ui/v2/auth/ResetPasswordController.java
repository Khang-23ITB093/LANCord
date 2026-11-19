package edu.vku.lancord.client.ui.v2.auth;

import edu.vku.lancord.client.ui.v2.components.OtpInput;
import edu.vku.lancord.client.ui.v2.components.Toast;
import edu.vku.lancord.client.ui.v2.app.BackendProvider;
import edu.vku.lancord.client.ui.v2.app.ConnectionManager;
import edu.vku.lancord.client.ui.v2.app.ServerConfig;
import edu.vku.lancord.client.ui.v2.components.ToastLayer;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.net.URL;
import java.util.ResourceBundle;

public class ResetPasswordController implements Initializable {
    private enum State { USERNAME, OTP, NEW_PASSWORD }

    @FXML private Hyperlink backBtn;
    @FXML private Label formError;

    // State 1
    @FXML private VBox stateUsernameBox;
    @FXML private TextField resetUsernameField;
    @FXML private Button sendCodeBtn;

    // State 2
    @FXML private VBox stateOtpBox;
    @FXML private Label maskedEmailLabel;
    @FXML private OtpInput otpInput;
    @FXML private Label countdownLabel;
    @FXML private Button verifyCodeBtn;
    @FXML private Hyperlink resendBtn;

    // State 3
    @FXML private VBox stateNewPasswordBox;
    @FXML private PasswordField newPasswordField;
    @FXML private PasswordField confirmNewPasswordField;
    @FXML private Button savePasswordBtn;

    private State currentState = State.USERNAME;
    private String verifiedUsername = "";
    private String verifiedCode = "";
    private Timeline countdownTimeline;
    private int secondsRemaining = 600; // 10 minutes

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        showState(State.USERNAME);

        backBtn.setOnAction(e -> handleBack());

        sendCodeBtn.setOnAction(e -> handleSendCode());
        resetUsernameField.setOnAction(e -> handleSendCode());

        otpInput.setOnComplete(code -> {
            verifyCodeBtn.setDisable(code.length() < 6);
        });

        verifyCodeBtn.setOnAction(e -> handleVerifyCode());

        savePasswordBtn.setOnAction(e -> handleSavePassword());
        confirmNewPasswordField.setOnAction(e -> handleSavePassword());

        resetUsernameField.textProperty().addListener((obs, oldVal, newVal) -> hideError());
        newPasswordField.textProperty().addListener((obs, oldVal, newVal) -> hideError());
        confirmNewPasswordField.textProperty().addListener((obs, oldVal, newVal) -> hideError());
    }

    private void handleBack() {
        if (currentState == State.NEW_PASSWORD) {
            showState(State.OTP);
        } else if (currentState == State.OTP) {
            showState(State.USERNAME);
        } else {
            if (AuthShellController.getInstance() != null) {
                AuthShellController.getInstance().showSignIn();
            }
        }
    }

    private void handleSendCode() {
        String username = resetUsernameField.getText().trim();
        if (username.isEmpty()) {
            showError("Please enter your username");
            return;
        }

        sendCodeBtn.setDisable(true);
        ConnectionManager.connectAsync(ServerConfig.getHost(), ServerConfig.getPort(),
            () -> BackendProvider.session().requestPasswordReset(username,
                maskedEmail -> {
                    sendCodeBtn.setDisable(false);
                    verifiedUsername = username;
                    maskedEmailLabel.setText("Sent to " + maskedEmail);
                    ToastLayer.show(Toast.Kind.INFO, "Code Sent", "Verification code sent to " + maskedEmail);
                    showState(State.OTP);
                    startCountdown();
                },
                err -> {
                    sendCodeBtn.setDisable(false);
                    showError(err);
                }),
            err -> {
                sendCodeBtn.setDisable(false);
                showError(err);
            }
        );
    }

    private void handleVerifyCode() {
        String code = otpInput.getCode();
        if (code == null || code.trim().length() != 6) {
            otpInput.setError(true);
            showError("Enter the 6-digit code from your email");
            return;
        }
        // Server kiểm tra mã ở bước cuối (FORGOT_PASSWORD_VERIFY) nên ở đây chỉ giữ mã lại.
        verifiedCode = code.trim();
        if (countdownTimeline != null) {
            countdownTimeline.stop();
        }
        ToastLayer.show(Toast.Kind.INFO, "Code captured", "Now choose a new password");
        showState(State.NEW_PASSWORD);
    }

    private void handleSavePassword() {
        String newPass = newPasswordField.getText();
        String confirm = confirmNewPasswordField.getText();

        if (newPass.length() < 6) {
            showError("Password must be at least 6 characters");
            return;
        }
        if (!newPass.equals(confirm)) {
            showError("Passwords do not match");
            return;
        }

        savePasswordBtn.setDisable(true);
        BackendProvider.session().verifyPasswordReset(verifiedUsername, verifiedCode, newPass,
            success -> {
                savePasswordBtn.setDisable(false);
                ToastLayer.show(Toast.Kind.SUCCESS, "Password Reset", "You can now sign in with your new password");
                if (AuthShellController.getInstance() != null) {
                    AuthShellController.getInstance().showSignIn();
                }
            },
            err -> {
                savePasswordBtn.setDisable(false);
                showError(err);
            }
        );
    }

    private void showState(State state) {
        this.currentState = state;
        hideError();
        stateUsernameBox.setVisible(state == State.USERNAME);
        stateUsernameBox.setManaged(state == State.USERNAME);

        stateOtpBox.setVisible(state == State.OTP);
        stateOtpBox.setManaged(state == State.OTP);

        stateNewPasswordBox.setVisible(state == State.NEW_PASSWORD);
        stateNewPasswordBox.setManaged(state == State.NEW_PASSWORD);

        backBtn.setText(state == State.USERNAME ? "← Back to Sign in" : "← Back");
    }

    private void startCountdown() {
        secondsRemaining = 600;
        if (countdownTimeline != null) {
            countdownTimeline.stop();
        }
        countdownTimeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            secondsRemaining--;
            int m = secondsRemaining / 60;
            int s = secondsRemaining % 60;
            countdownLabel.setText(String.format("Code expires in %02d:%02d", m, s));
            if (secondsRemaining <= 0) {
                countdownTimeline.stop();
                verifyCodeBtn.setDisable(true);
                showError("Verification code has expired");
            }
        }));
        countdownTimeline.setCycleCount(Timeline.INDEFINITE);
        countdownTimeline.play();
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

    public void testSetStateOtp(String maskedEmail) {
        this.verifiedUsername = "khang";
        this.maskedEmailLabel.setText("Sent to " + (maskedEmail != null ? maskedEmail : "kh***@vku.udn.vn"));
        showState(State.OTP);
    }

    public void testSetStateNewPassword() {
        this.verifiedUsername = "khang";
        this.verifiedCode = "123456";
        showState(State.NEW_PASSWORD);
    }
}
