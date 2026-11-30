package edu.vku.lancord.client.ui.v2.overlays;

import edu.vku.lancord.client.ui.v2.components.AvatarView;
import edu.vku.lancord.client.ui.v2.components.Toast;
import edu.vku.lancord.client.ui.v2.components.ToastLayer;
import edu.vku.lancord.client.ui.v2.router.Disposable;
import edu.vku.lancord.client.ui.v2.router.Route;
import edu.vku.lancord.client.ui.v2.router.ViewRouter;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.Label;

import java.net.URL;
import java.util.ResourceBundle;

public class IncomingCallOverlay implements Initializable, Disposable {
    @FXML private AvatarView callerAvatar;
    @FXML private Label callerName;
    @FXML private Label callTypeLabel;
    @FXML private Button declineBtn;
    @FXML private Button acceptBtn;

    private Runnable acceptHandler;
    private Runnable declineHandler;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        callerAvatar.setSize(AvatarView.Size.XL);
        callerAvatar.setUser("Alice Nguyen", null);

        declineBtn.setOnAction(e -> {
            ToastLayer.show(Toast.Kind.INFO, "Call Ended", "Call declined");
            if (declineHandler != null) declineHandler.run();
            else if (ViewRouter.getMainRouter() != null) ViewRouter.getMainRouter().pop();
        });

        acceptBtn.setOnAction(e -> {
            String caller = callerName.getText() == null ? "Caller" : callerName.getText();
            ToastLayer.show(Toast.Kind.SUCCESS, "Call Accepted", "Connecting with " + caller + "…");
            if (acceptHandler != null) acceptHandler.run();
            else if (ViewRouter.getMainRouter() != null) ViewRouter.getMainRouter().navigate(Route.CALL_WINDOW, null);
        });
    }

    public void setCaller(String name, String avatarPath, boolean isVideo, Runnable onAccept, Runnable onDecline) {
        setCaller(0, name, avatarPath, isVideo, onAccept, onDecline);
    }

    public void setCaller(int callerId, String name, String avatarPath, boolean isVideo, Runnable onAccept, Runnable onDecline) {
        callerName.setText(name);
        callerAvatar.setUser(callerId, name, avatarPath);
        callTypeLabel.setText(isVideo ? "Incoming video call" : "Incoming voice call");
        this.acceptHandler = onAccept;
        this.declineHandler = onDecline;
    }

    @Override
    public void onDispose() {
        // Cleanup if needed
    }
}
