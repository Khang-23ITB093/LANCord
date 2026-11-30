package edu.vku.lancord.client.ui.v2.pages.notifications;

import edu.vku.lancord.client.ui.v2.components.EmptyState;
import edu.vku.lancord.client.ui.v2.components.NotificationRow;
import edu.vku.lancord.client.ui.v2.components.Toast;
import edu.vku.lancord.client.ui.v2.components.ToastLayer;
import edu.vku.lancord.client.ui.v2.router.Disposable;
import edu.vku.lancord.client.ui.v2.router.Route;
import edu.vku.lancord.client.ui.v2.router.ViewRouter;
import edu.vku.lancord.client.ui.v2.state.AppState;
import edu.vku.lancord.common.model.NotificationItem;
import javafx.collections.ListChangeListener;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.util.ResourceBundle;

/**
 * Trung tâm thông báo dựng từ sự kiện đẩy trong RAM (server chưa lưu notification).
 */
public class NotificationsController implements Initializable, Disposable {

    @FXML private Button markAllBtn;
    @FXML private VBox notificationList;
    @FXML private EmptyState emptyState;

    private ListChangeListener<NotificationItem> listener;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        markAllBtn.setOnAction(e -> markAllAsRead());
        listener = change -> render();
        AppState.getInstance().getNotifications().addListener(listener);
        render();
    }

    private void render() {
        notificationList.getChildren().clear();
        var items = AppState.getInstance().getNotifications();
        boolean empty = items.isEmpty();
        emptyState.setVisible(empty);
        emptyState.setManaged(empty);
        if (empty) {
            emptyState.setDetails("bell", "You're all caught up", "No new notifications right now.");
            return;
        }

        for (NotificationItem notification : items) {
            NotificationRow row = new NotificationRow();
            row.setNotification(notification, () -> openTarget(notification));
            notificationList.getChildren().add(row);
        }
    }

    private void openTarget(NotificationItem notification) {
        notification.setRead(true);
        AppState.getInstance().recomputeUnreadNotifications();
        ViewRouter router = ViewRouter.getMainRouter();
        if (router == null) {
            return;
        }
        String kind = notification.getKind() == null ? "" : notification.getKind().toUpperCase();
        if ("FRIEND_REQUEST".equals(kind)) {
            AppState.getInstance().setCurrentSection(edu.vku.lancord.client.ui.v2.state.NavSection.FRIENDS);
            router.navigate(Route.FRIENDS, null);
            javafx.application.Platform.runLater(() -> {
                if (router.getCurrentController() instanceof edu.vku.lancord.client.ui.v2.pages.friends.FriendsController fc) {
                    fc.selectPendingTab();
                }
            });
            render();
            return;
        }
        if ("JOIN_REQUEST".equals(kind) || "JOIN_DECISION".equals(kind) || "GROUP_INVITE".equals(kind)) {
            edu.vku.lancord.client.ui.v2.app.BackendProvider.directory().loadGroupDetail(notification.getContextId(), detail -> {
                if (detail != null && isActiveMembership(detail.getMembership())) {
                    AppState.getInstance().setSelectedGroup(detail);
                    AppState.getInstance().setCurrentSection(edu.vku.lancord.client.ui.v2.state.NavSection.GROUPS);
                    router.push(Route.GROUP_MANAGE, null);
                    if ("JOIN_REQUEST".equals(kind)) {
                        javafx.application.Platform.runLater(() -> {
                            if (router.getCurrentController() instanceof edu.vku.lancord.client.ui.v2.pages.groups.GroupManageController gc) {
                                gc.selectRequestsTab();
                            }
                        });
                    }
                } else {
                    navigateToDiscoverGroups(router);
                }
            });
            render();
            return;
        }
        if ("GROUP".equals(kind)) {
            edu.vku.lancord.client.ui.v2.app.BackendProvider.directory().loadGroupDetail(notification.getContextId(), detail -> {
                if (detail != null && isActiveMembership(detail.getMembership())) {
                    AppState.getInstance().setSelectedGroup(detail);
                    AppState.getInstance().setCurrentSection(edu.vku.lancord.client.ui.v2.state.NavSection.GROUPS);
                    router.push(Route.GROUP_MANAGE, null);
                } else {
                    navigateToDiscoverGroups(router);
                }
            });
            render();
            return;
        }
        if ("DM".equalsIgnoreCase(notification.getContextType())) {
            var conversation = new edu.vku.lancord.common.model.ConversationItem();
            conversation.setContextType("DM");
            conversation.setContextId(notification.getContextId());
            conversation.setTitle(notification.getTitle());
            AppState.getInstance().setSelectedConversation(conversation);
            router.navigate(Route.CHAT_DM, null);
        } else if ("GROUP".equalsIgnoreCase(notification.getContextType())) {
            var conversation = new edu.vku.lancord.common.model.ConversationItem();
            conversation.setContextType("GROUP");
            conversation.setContextId(notification.getContextId());
            conversation.setTitle(notification.getTitle());
            AppState.getInstance().setSelectedConversation(conversation);
            AppState.getInstance().setSelectedChannel(null);
            router.navigate(Route.CHAT_GROUP, null);
        }
        render();
    }

    private boolean isActiveMembership(String membership) {
        return "OWNER".equalsIgnoreCase(membership)
                || "ADMIN".equalsIgnoreCase(membership)
                || "MEMBER".equalsIgnoreCase(membership);
    }

    private void navigateToDiscoverGroups(ViewRouter router) {
        AppState.getInstance().setSelectedGroup(null);
        AppState.getInstance().setCurrentSection(edu.vku.lancord.client.ui.v2.state.NavSection.GROUPS);
        router.navigate(Route.GROUPS_DISCOVER, null);
    }

    private void markAllAsRead() {
        for (NotificationItem notification : AppState.getInstance().getNotifications()) {
            notification.setRead(true);
        }
        AppState.getInstance().recomputeUnreadNotifications();
        render();
        ToastLayer.show(Toast.Kind.SUCCESS, "Notifications", "Marked all notifications as read");
    }

    @Override
    public void onDispose() {
        if (listener != null) {
            AppState.getInstance().getNotifications().removeListener(listener);
            listener = null;
        }
    }
}
