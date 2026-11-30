package edu.vku.lancord.client.ui.v2.components;

import edu.vku.lancord.common.model.NotificationItem;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

import java.io.IOException;
import java.text.SimpleDateFormat;

public class NotificationRow extends HBox {
    private static final SimpleDateFormat TIME_FMT = new SimpleDateFormat("HH:mm");

    @FXML private Circle unreadDot;
    @FXML private StackPane iconContainer;
    @FXML private Label titleLabel;
    @FXML private Label bodyLabel;
    @FXML private Label timeLabel;

    private NotificationItem item;

    public NotificationRow() {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/edu/vku/lancord/client/ui/v2/components/notification-row.fxml"));
        loader.setRoot(this);
        loader.setController(this);
        try {
            loader.load();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load notification-row.fxml", e);
        }
    }

    public void setNotification(NotificationItem notif, Runnable onClick) {
        this.item = notif;
        titleLabel.setText(notif.getTitle() != null ? notif.getTitle() : "");
        bodyLabel.setText(notif.getBody() != null ? notif.getBody() : "");

        unreadDot.setVisible(!notif.isRead());
        unreadDot.setManaged(!notif.isRead());

        String iconName = "bell";
        Color iconColor = Color.web("#0068FF");
        String kind = notif.getKind() != null ? notif.getKind().toUpperCase() : "";
        if ("MESSAGE".equals(kind)) {
            iconName = "chat";
            iconColor = Color.web("#0068FF");
        } else if ("FILE".equals(kind)) {
            iconName = "paperclip";
            iconColor = Color.web("#0068FF");
        } else if ("REACTION".equals(kind)) {
            iconName = "heart";
            iconColor = Color.web("#EC4899");
        } else if ("FRIEND_REQUEST".equals(kind)) {
            iconName = "user-plus";
            iconColor = Color.web("#18A957");
        } else if ("JOIN_REQUEST".equals(kind) || "JOIN_DECISION".equals(kind) || "GROUP_INVITE".equals(kind)) {
            iconName = "groups";
            iconColor = Color.web("#F5325B");
        }
        iconContainer.getChildren().setAll(Icon.of(iconName, 18.0, iconColor));

        if (notif.getCreatedAt() != null) {
            timeLabel.setText(TIME_FMT.format(notif.getCreatedAt()));
        } else {
            timeLabel.setText("");
        }

        setOnMouseClicked(e -> {
            markAsRead();
            if (onClick != null) onClick.run();
        });
    }

    public void markAsRead() {
        if (item != null) {
            item.setRead(true);
        }
        unreadDot.setVisible(false);
        unreadDot.setManaged(false);
    }
}
