package edu.vku.lancord.client.ui.v2.shell;

import edu.vku.lancord.client.ui.v2.api.CallInvite;
import edu.vku.lancord.client.ui.v2.app.BackendProvider;
import edu.vku.lancord.client.ui.v2.components.Icon;
import edu.vku.lancord.common.model.GroupSummary;
import edu.vku.lancord.client.ui.v2.components.Toast;
import edu.vku.lancord.client.ui.v2.components.ToastLayer;
import edu.vku.lancord.client.ui.v2.media.MediaEngine;
import edu.vku.lancord.client.ui.v2.overlays.CallWindow;
import edu.vku.lancord.client.ui.v2.overlays.IncomingCallOverlay;
import edu.vku.lancord.client.ui.v2.router.Disposable;
import edu.vku.lancord.client.ui.v2.router.Route;
import edu.vku.lancord.client.ui.v2.router.ViewRouter;
import edu.vku.lancord.client.ui.v2.shell.rail.RailController;
import edu.vku.lancord.client.ui.v2.shell.sidebar.SidebarController;
import edu.vku.lancord.client.ui.v2.state.AppState;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;

import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;

public class AppShellController implements Initializable, Disposable {
    private static final String ACTIVE_CALL_BANNER_PREFIX = "Cuộc gọi đang diễn ra với ";

    @FXML private HBox disconnectedBanner;
    @FXML private StackPane warningIconHost;
    @FXML private Button reconnectBtn;
    @FXML private HBox messageBanner;
    @FXML private StackPane infoIconHost;
    @FXML private Label messageBannerLabel;
    @FXML private Button dismissBannerBtn;
    @FXML private StackPane contentHost;
    @FXML private StackPane overlayHost;
    @FXML private ToastLayer toastLayer;

    @FXML private RailController railController;
    @FXML private SidebarController sidebarController;

    private ViewRouter router;
    private Object activeOverlayController;
    private javafx.beans.value.ChangeListener<String> bannerMessageListener;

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

        bannerMessageListener = (obs, oldVal, newVal) -> {
            boolean show = newVal != null && !newVal.trim().isEmpty();
            messageBanner.setVisible(show);
            messageBanner.setManaged(show);
            if (show) {
                messageBannerLabel.setText(newVal);
            }
        };
        AppState.getInstance().bannerMessageProperty().addListener(bannerMessageListener);
        messageBanner.setOnMouseClicked(e -> {
            String msg = AppState.getInstance().getBannerMessage();
            if (msg != null && msg.startsWith(ACTIVE_CALL_BANNER_PREFIX) && MediaEngine.get().isInCallOrCalling()) {
                AppState.getInstance().setBannerMessage(null);
                showCallWindowOverlay();
            }
        });
        dismissBannerBtn.setOnAction(e -> {
            e.consume();
            AppState.getInstance().setBannerMessage(null);
        });

        router = new ViewRouter(contentHost);
        ViewRouter.setMainRouter(router);

        MediaEngine media = MediaEngine.get();
        media.bindBackend();
        media.setIncomingCallHandler(this::showIncomingCallOverlay);
        media.setShowCallWindowHandler(this::showCallWindowOverlay);
        media.setHideCallWindowHandler(this::hideOverlay);

        contentHost.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene != null) {
                newScene.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
                    if (event.isControlDown() && event.getCode() == KeyCode.K) {
                        event.consume();
                        if (router != null) {
                            router.navigate(Route.SEARCH, null);
                        }
                    }
                });
            }
        });

        router.navigate(Route.WELCOME, null);
        preloadInitialBadges();
    }

    private void preloadInitialBadges() {
        if (!BackendProvider.isReady()) {
            return;
        }
        BackendProvider.directory().listFriendRequests(reqs -> {
            // BackendMessageRouter đã tự cập nhật AppState.pendingFriendRequestCount và sets.
        });
        BackendProvider.directory().searchGroups("", false, groups -> {
            java.util.List<Integer> managedGroupIds = new java.util.ArrayList<>();
            for (GroupSummary g : groups) {
                if ("OWNER".equalsIgnoreCase(g.getMembership()) || "ADMIN".equalsIgnoreCase(g.getMembership())) {
                    managedGroupIds.add(g.getId());
                }
            }
            countGroupJoinRequestsSequentially(managedGroupIds, 0, 0);
        });
    }

    private void countGroupJoinRequestsSequentially(java.util.List<Integer> groupIds, int index, int acc) {
        if (index >= groupIds.size()) {
            AppState.getInstance().setPendingGroupJoinRequestCount(acc);
            return;
        }
        BackendProvider.groupAdmin().listJoinRequests(groupIds.get(index), list -> {
            int nextAcc = acc + (list == null ? 0 : list.size());
            countGroupJoinRequestsSequentially(groupIds, index + 1, nextAcc);
        });
    }

    public ViewRouter getRouter() {
        return router;
    }

    private void showIncomingCallOverlay(CallInvite invite) {
        if (invite == null || overlayHost == null) {
            return;
        }
        runOnFx(() -> {
            if (MediaEngine.get().isInCallOrCalling()) {
                MediaEngine.get().rejectInvite(invite);
                ToastLayer.show(Toast.Kind.INFO, "Busy", "Auto-declined call from " + invite.callerName);
                return;
            }
            try {
                disposeActiveOverlay();
                FXMLLoader loader = new FXMLLoader(getClass().getResource(Route.INCOMING_CALL.fxmlPath));
                Node node = loader.load();
                Object ctrl = loader.getController();
                if (ctrl instanceof IncomingCallOverlay overlay) {
                    overlay.setCaller(
                            invite.callerId,
                            invite.callerName,
                            null,
                            invite.video,
                            () -> {
                                hideOverlay();
                                MediaEngine.get().acceptCurrentInvite();
                            },
                            () -> {
                                hideOverlay();
                                MediaEngine.get().rejectCurrentInvite();
                            }
                    );
                }
                activeOverlayController = ctrl;
                overlayHost.getChildren().setAll(node);
                overlayHost.setVisible(true);
                overlayHost.setManaged(true);
            } catch (IOException e) {
                ToastLayer.show(Toast.Kind.ERROR, "Call UI", "Cannot open incoming call overlay: " + e.getMessage());
            }
        });
    }

    private void showCallWindowOverlay() {
        if (overlayHost == null) {
            return;
        }
        runOnFx(() -> {
            AppState.getInstance().setBannerMessage(null);
            if (activeOverlayController instanceof CallWindow existing && overlayHost.isVisible()) {
                existing.refreshState();
                return;
            }
            try {
                disposeActiveOverlay();
                FXMLLoader loader = new FXMLLoader(getClass().getResource(Route.CALL_WINDOW.fxmlPath));
                Node node = loader.load();
                Object ctrl = loader.getController();
                if (ctrl instanceof CallWindow cw) {
                    cw.setOnMinimize(() -> {
                        hideOverlay();
                        AppState.getInstance().setBannerMessage(
                                ACTIVE_CALL_BANNER_PREFIX + MediaEngine.get().getPeerName() + " — Nhấn để quay lại");
                    });
                    cw.setOnClose(this::hideOverlay);
                }
                activeOverlayController = ctrl;
                overlayHost.getChildren().setAll(node);
                overlayHost.setVisible(true);
                overlayHost.setManaged(true);
            } catch (IOException e) {
                ToastLayer.show(Toast.Kind.ERROR, "Call UI", "Cannot open call window: " + e.getMessage());
            }
        });
    }

    private void hideOverlay() {
        runOnFx(() -> {
            disposeActiveOverlay();
            if (overlayHost != null) {
                overlayHost.getChildren().clear();
                overlayHost.setVisible(false);
                overlayHost.setManaged(false);
            }
            if (!MediaEngine.get().isInCallOrCalling()) {
                String banner = AppState.getInstance().getBannerMessage();
                if (banner != null && banner.startsWith(ACTIVE_CALL_BANNER_PREFIX)) {
                    AppState.getInstance().setBannerMessage(null);
                }
            }
        });
    }

    private void disposeActiveOverlay() {
        if (activeOverlayController instanceof Disposable d) {
            try {
                d.onDispose();
            } catch (Exception e) {
                System.err.println("[AppShell] Lỗi đóng overlay: " + e.getMessage());
            }
        }
        activeOverlayController = null;
    }

    private static void runOnFx(Runnable action) {
        if (Platform.isFxApplicationThread()) {
            action.run();
        } else {
            Platform.runLater(action);
        }
    }

    public SidebarController getSidebarController() {
        return sidebarController;
    }

    public RailController getRailController() {
        return railController;
    }

    @Override
    public void onDispose() {
        if (bannerMessageListener != null) {
            AppState.getInstance().bannerMessageProperty().removeListener(bannerMessageListener);
            bannerMessageListener = null;
        }
        if (router != null) {
            router.disposeCurrent();
        }
        if (sidebarController != null) {
            sidebarController.onDispose();
        }
        disposeActiveOverlay();
        MediaEngine media = MediaEngine.get();
        if (media.isInCallOrCalling()) {
            media.end();
        }
        media.setIncomingCallHandler(null);
        media.setShowCallWindowHandler(null);
        media.setHideCallWindowHandler(null);
    }
}
