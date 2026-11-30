package edu.vku.lancord.client.ui.v2.overlays;

import edu.vku.lancord.client.ui.v2.components.AvatarView;
import edu.vku.lancord.client.ui.v2.components.IconButton;
import edu.vku.lancord.client.ui.v2.components.Toast;
import edu.vku.lancord.client.ui.v2.components.ToastLayer;
import edu.vku.lancord.client.ui.v2.media.MediaEngine;
import edu.vku.lancord.client.ui.v2.router.Disposable;
import edu.vku.lancord.client.ui.v2.router.Route;
import edu.vku.lancord.client.ui.v2.router.ViewRouter;
import edu.vku.lancord.client.ui.v2.state.AppState;
import edu.vku.lancord.common.model.User;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.util.Duration;

import java.net.URL;
import java.util.ResourceBundle;

public class CallWindow implements Initializable, Disposable {
    private static final long REMOTE_FRAME_TIMEOUT_MS = 3500L;

    @FXML private Label titleLabel;
    @FXML private Label statusDot;
    @FXML private Label timerLabel;
    @FXML private IconButton minimizeBtn;
    @FXML private IconButton closeBtn;

    @FXML private StackPane videoStage;
    @FXML private ImageView remoteVideoView;
    @FXML private VBox remotePlaceholder;
    @FXML private AvatarView remoteAvatar;
    @FXML private Label remoteNameLabel;
    @FXML private Label qualityLabel;

    @FXML private StackPane pipBox;
    @FXML private ImageView selfVideoView;
    @FXML private VBox pipPlaceholder;
    @FXML private AvatarView selfAvatar;

    @FXML private ToggleButton micBtn;
    @FXML private ToggleButton camBtn;
    @FXML private ToggleButton shareBtn;
    @FXML private Button endCallBtn;

    private Timeline timer;
    private Runnable onMinimize;
    private Runnable onClose;
    private long lastRemoteFrameAtMs;

    public void setOnMinimize(Runnable onMinimize) {
        this.onMinimize = onMinimize;
    }

    public void setOnClose(Runnable onClose) {
        this.onClose = onClose;
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        minimizeBtn.setIcon("minus", 16.0, Color.web("#9CA3AF"));
        closeBtn.setIcon("x", 16.0, Color.web("#9CA3AF"));

        selfAvatar.setSize(AvatarView.Size.SM);
        User me = AppState.getInstance().getCurrentUser();
        selfAvatar.setUser(me != null ? me.getId() : 0, me != null ? me.getDisplayName() : "You", me != null ? me.getAvatarPath() : null);

        if (videoStage != null && remoteVideoView != null) {
            remoteVideoView.fitWidthProperty().bind(videoStage.widthProperty());
            remoteVideoView.fitHeightProperty().bind(videoStage.heightProperty());
        }

        MediaEngine media = MediaEngine.get();
        media.setRemoteFrameListener(this::onRemoteFrame);
        media.setLocalFrameListener(this::onLocalFrame);
        media.setCallStateChangedListener(this::refreshState);

        refreshState();
        startTimer();

        endCallBtn.setOnAction(e -> handleEndCall());
        closeBtn.setOnAction(e -> handleEndCall());
        minimizeBtn.setOnAction(e -> {
            ToastLayer.show(Toast.Kind.INFO, "Call Minimized", "Call is continuing in background");
            if (onMinimize != null) {
                onMinimize.run();
            } else if (ViewRouter.getMainRouter() != null && ViewRouter.getMainRouter().getCurrentRoute() == Route.CALL_WINDOW) {
                ViewRouter.getMainRouter().pop();
            }
        });

        micBtn.setOnAction(e -> {
            media.toggleMic();
            boolean on = !media.isMicMuted();
            micBtn.setSelected(on);
            ToastLayer.show(Toast.Kind.INFO, "Microphone", on ? "Mic unmuted" : "Mic muted");
        });

        camBtn.setOnAction(e -> {
            media.toggleCam();
            boolean on = media.isCamEnabled();
            camBtn.setSelected(on);
            shareBtn.setSelected(media.isSharingScreen());
            if (!on) {
                resetSelfPreview();
            }
            if (media.isActive()) {
                ToastLayer.show(Toast.Kind.INFO, "Camera", on ? "Camera turned on" : "Camera turned off");
            }
        });

        shareBtn.setOnAction(e -> {
            media.toggleScreenShare();
            boolean on = media.isSharingScreen();
            shareBtn.setSelected(on);
            camBtn.setSelected(media.isCamEnabled());
            if (!on) {
                resetSelfPreview();
            }
            if (media.isActive()) {
                ToastLayer.show(Toast.Kind.INFO, "Screen Sharing", on ? "Screen sharing started" : "Screen sharing stopped");
            }
        });
    }

    public void refreshState() {
        MediaEngine media = MediaEngine.get();
        String peerName = media.getPeerName();

        titleLabel.setText(peerName);
        remoteAvatar.setSize(AvatarView.Size.XL);
        remoteAvatar.setUser(media.getPeerUserId(), peerName, null);
        remoteAvatar.setShowStatus(true);
        remoteAvatar.setOnline(true);

        boolean connected = media.isActive();
        if (connected) {
            remoteNameLabel.setText(peerName + " (LIVE)");
            if (statusDot != null) {
                statusDot.setStyle("-fx-text-fill: #10B981; -fx-font-size: 10px;");
            }
            if (qualityLabel != null) {
                qualityLabel.setText(media.isVideoCall() || media.isSharingScreen()
                        ? "720p · 30fps · Low-latency LAN"
                        : "Voice call · Low-latency LAN");
            }
        } else {
            remoteNameLabel.setText(peerName);
            if (statusDot != null) {
                statusDot.setStyle("-fx-text-fill: #F59E0B; -fx-font-size: 10px;");
            }
            if (qualityLabel != null) {
                qualityLabel.setText("Calling… waiting for answer");
            }
        }

        micBtn.setSelected(!media.isMicMuted());
        camBtn.setSelected(media.isCamEnabled());
        shareBtn.setSelected(media.isSharingScreen());

        if (!media.isCamEnabled() && !media.isSharingScreen()) {
            resetSelfPreview();
        }
        updateTimerLabel();
    }

    private void onRemoteFrame(Image image) {
        if (remoteVideoView == null || remotePlaceholder == null || image == null) {
            return;
        }
        lastRemoteFrameAtMs = System.currentTimeMillis();
        remoteVideoView.setImage(image);
        if (!remoteVideoView.isVisible()) {
            remoteVideoView.setVisible(true);
            remoteVideoView.setManaged(true);
            remotePlaceholder.setVisible(false);
            remotePlaceholder.setManaged(false);
        }
    }

    private void onLocalFrame(Image image) {
        if (selfVideoView == null || pipPlaceholder == null || image == null) {
            return;
        }
        if (!MediaEngine.get().isCamEnabled() && !MediaEngine.get().isSharingScreen()) {
            return;
        }
        selfVideoView.setImage(image);
        if (!selfVideoView.isVisible()) {
            selfVideoView.setVisible(true);
            selfVideoView.setManaged(true);
            pipPlaceholder.setVisible(false);
            pipPlaceholder.setManaged(false);
        }
    }

    private void resetRemotePreview() {
        if (remoteVideoView != null) {
            remoteVideoView.setImage(null);
            remoteVideoView.setVisible(false);
            remoteVideoView.setManaged(false);
        }
        if (remotePlaceholder != null) {
            remotePlaceholder.setVisible(true);
            remotePlaceholder.setManaged(true);
        }
    }

    private void resetSelfPreview() {
        if (selfVideoView != null) {
            selfVideoView.setImage(null);
            selfVideoView.setVisible(false);
            selfVideoView.setManaged(false);
        }
        if (pipPlaceholder != null) {
            pipPlaceholder.setVisible(true);
            pipPlaceholder.setManaged(true);
        }
    }

    private void startTimer() {
        updateTimerLabel();
        timer = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            updateTimerLabel();
            if (remoteVideoView != null && remoteVideoView.isVisible()
                    && lastRemoteFrameAtMs > 0
                    && System.currentTimeMillis() - lastRemoteFrameAtMs > REMOTE_FRAME_TIMEOUT_MS) {
                resetRemotePreview();
            }
        }));
        timer.setCycleCount(Animation.INDEFINITE);
        timer.play();
    }

    private void updateTimerLabel() {
        MediaEngine media = MediaEngine.get();
        if (!media.isActive()) {
            timerLabel.setText("Calling…");
            return;
        }
        long start = media.getCallStartTimeMs();
        long elapsedSec = start > 0 ? Math.max(0, (System.currentTimeMillis() - start) / 1000) : 0;
        timerLabel.setText(String.format("%02d:%02d", elapsedSec / 60, elapsedSec % 60));
    }

    private void handleEndCall() {
        String elapsed = timerLabel.getText();
        boolean wasActive = MediaEngine.get().isActive();
        MediaEngine.get().end();
        ToastLayer.show(Toast.Kind.INFO, "Call Ended", wasActive ? "Call ended (" + elapsed + ")" : "Call cancelled");
        if (onClose != null) {
            onClose.run();
        } else if (ViewRouter.getMainRouter() != null && ViewRouter.getMainRouter().getCurrentRoute() == Route.CALL_WINDOW) {
            ViewRouter.getMainRouter().pop();
        }
    }

    @Override
    public void onDispose() {
        if (timer != null) {
            timer.stop();
            timer = null;
        }
        MediaEngine media = MediaEngine.get();
        media.setRemoteFrameListener(null);
        media.setLocalFrameListener(null);
        media.setCallStateChangedListener(null);
    }
}
