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
        ViewRouter router = ViewRouter.getMainRouter();
        if (router == null) {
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
            router.navigate(Route.GROUPS_DISCOVER, null);
        }
        render();
    }

    private void markAllAsRead() {
        for (NotificationItem notification : AppState.getInstance().getNotifications()) {
            notification.setRead(true);
        }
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
