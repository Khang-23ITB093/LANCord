package edu.vku.lancord.client.ui.v2.overlays;

import edu.vku.lancord.client.ui.v2.components.AvatarView;
import edu.vku.lancord.client.ui.v2.components.IconButton;
import edu.vku.lancord.client.ui.v2.components.Toast;
import edu.vku.lancord.client.ui.v2.components.ToastLayer;
import edu.vku.lancord.client.ui.v2.router.Disposable;
import edu.vku.lancord.client.ui.v2.router.ViewRouter;
import edu.vku.lancord.client.ui.v2.state.AppState;
import edu.vku.lancord.common.model.User;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.paint.Color;

import java.net.URL;
import java.util.ResourceBundle;

public class CallWindow implements Initializable, Disposable {
    @FXML private Label titleLabel;
    @FXML private Label timerLabel;
    @FXML private IconButton minimizeBtn;
    @FXML private IconButton closeBtn;

    @FXML private AvatarView remoteAvatar;
    @FXML private Label remoteNameLabel;
    @FXML private AvatarView selfAvatar;

    @FXML private ToggleButton micBtn;
    @FXML private ToggleButton camBtn;
    @FXML private ToggleButton shareBtn;
    @FXML private Button endCallBtn;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        minimizeBtn.setIcon("minus", 16.0, Color.web("#9CA3AF"));
        closeBtn.setIcon("x", 16.0, Color.web("#9CA3AF"));

        remoteAvatar.setSize(AvatarView.Size.XL);
        remoteAvatar.setUser("Alice Nguyen", null);
        remoteAvatar.setShowStatus(true);
        remoteAvatar.setOnline(true);

        selfAvatar.setSize(AvatarView.Size.SM);
        User me = AppState.getInstance().getCurrentUser();
        selfAvatar.setUser(me != null ? me.getDisplayName() : "Khang Vo", null);

        endCallBtn.setOnAction(e -> handleEndCall());
        closeBtn.setOnAction(e -> handleEndCall());
        minimizeBtn.setOnAction(e -> {
            ToastLayer.show(Toast.Kind.INFO, "Call Minimized", "Call is continuing in background");
            if (ViewRouter.getMainRouter() != null) ViewRouter.getMainRouter().pop();
        });

        micBtn.setOnAction(e -> {
            boolean on = micBtn.isSelected();
            ToastLayer.show(Toast.Kind.INFO, "Microphone", on ? "Mic unmuted" : "Mic muted");
        });

        camBtn.setOnAction(e -> {
            boolean on = camBtn.isSelected();
            ToastLayer.show(Toast.Kind.INFO, "Camera", on ? "Camera turned on" : "Camera turned off");
        });

        shareBtn.setOnAction(e -> {
            boolean on = shareBtn.isSelected();
            ToastLayer.show(Toast.Kind.INFO, "Screen Sharing", on ? "Screen sharing started" : "Screen sharing stopped");
        });
    }

    private void handleEndCall() {
        ToastLayer.show(Toast.Kind.INFO, "Call Ended", "Call ended (04:12)");
        if (ViewRouter.getMainRouter() != null) {
            ViewRouter.getMainRouter().pop();
        }
    }

    @Override
    public void onDispose() {
        // Cleanup resources
    }
}
