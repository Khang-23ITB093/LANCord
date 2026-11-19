package edu.vku.lancord.client.ui.v2.shell;

import edu.vku.lancord.client.ui.v2.components.Icon;
import edu.vku.lancord.client.ui.v2.components.Toast;
import edu.vku.lancord.client.ui.v2.components.ToastLayer;
import edu.vku.lancord.client.ui.v2.router.Disposable;
import edu.vku.lancord.client.ui.v2.router.Route;
import edu.vku.lancord.client.ui.v2.router.ViewRouter;
import edu.vku.lancord.client.ui.v2.shell.rail.RailController;
import edu.vku.lancord.client.ui.v2.shell.sidebar.SidebarController;
import edu.vku.lancord.client.ui.v2.state.AppState;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;

import java.net.URL;
import java.util.ResourceBundle;

public class AppShellController implements Initializable, Disposable {
    @FXML private HBox disconnectedBanner;
    @FXML private StackPane warningIconHost;
    @FXML private Button reconnectBtn;
    @FXML private HBox messageBanner;
    @FXML private StackPane infoIconHost;
    @FXML private javafx.scene.control.Label messageBannerLabel;
    @FXML private Button dismissBannerBtn;
    @FXML private StackPane contentHost;
    @FXML private ToastLayer toastLayer;

    @FXML private RailController railController;
    @FXML private SidebarController sidebarController;

    private ViewRouter router;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        warningIconHost.getChildren().setAll(Icon.of("alert-triangle", 16.0, Color.web("#DC2626")));

        disconnectedBanner.visibleProperty().bind(AppState.getInstance().disconnectedProperty());
        disconnectedBanner.managedProperty().bind(disconnectedBanner.visibleProperty());

        reconnectBtn.setOnAction(e -> {
            AppState.getInstance().setDisconnected(false);
            ToastLayer.show(Toast.Kind.SUCCESS, "Connected", "Reconnected to server");
        });

        infoIconHost.getChildren().setAll(Icon.of("bell", 16.0, Color.web("#0068FF")));

        AppState.getInstance().bannerMessageProperty().addListener((obs, oldVal, newVal) -> {
            boolean show = newVal != null && !newVal.trim().isEmpty();
            messageBanner.setVisible(show);
            messageBanner.setManaged(show);
            if (show) {
                messageBannerLabel.setText(newVal);
            }
        });
        dismissBannerBtn.setOnAction(e -> AppState.getInstance().setBannerMessage(null));

        router = new ViewRouter(contentHost);
        ViewRouter.setMainRouter(router);

        edu.vku.lancord.client.ui.v2.media.MediaEngine media = edu.vku.lancord.client.ui.v2.media.MediaEngine.get();
        media.bindBackend();
        media.setIncomingCallHandler(this::promptIncomingCall);

        contentHost.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene != null) {
                newScene.addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED, event -> {
                    if (event.isControlDown() && event.getCode() == javafx.scene.input.KeyCode.K) {
                        event.consume();
                        if (router != null) {
                            router.navigate(Route.SEARCH, null);
                        }
                    }
                });
            }
        });

        router.navigate(Route.WELCOME, null);
    }

    public ViewRouter getRouter() {
        return router;
    }

    /** Hỏi nhận/từ chối cuộc gọi đến. */
    private void promptIncomingCall(edu.vku.lancord.client.ui.v2.api.CallInvite invite) {
        javafx.scene.control.ButtonType acceptBtn =
                new javafx.scene.control.ButtonType("Accept", javafx.scene.control.ButtonBar.ButtonData.OK_DONE);
        javafx.scene.control.ButtonType declineBtn =
                new javafx.scene.control.ButtonType("Decline", javafx.scene.control.ButtonBar.ButtonData.CANCEL_CLOSE);
        javafx.scene.control.Alert alert = new javafx.scene.control.Alert(
                javafx.scene.control.Alert.AlertType.CONFIRMATION,
                invite.callerName + " is calling (" + (invite.video ? "video" : "voice") + ")",
                acceptBtn, declineBtn);
        alert.setTitle("Incoming call");
        alert.setHeaderText("Incoming call");
        alert.initOwner(contentHost.getScene() == null ? null : contentHost.getScene().getWindow());
        alert.showAndWait().ifPresent(result -> {
            if (result == acceptBtn) {
                edu.vku.lancord.client.ui.v2.media.MediaEngine.get().acceptCurrentInvite();
            } else {
                edu.vku.lancord.client.ui.v2.media.MediaEngine.get().rejectCurrentInvite();
            }
        });
    }

    public SidebarController getSidebarController() {
        return sidebarController;
    }

    public RailController getRailController() {
        return railController;
    }

    @Override
    public void onDispose() {
        // Clear router references
    }
}
