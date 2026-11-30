package edu.vku.lancord.client.ui.v2.components;

import edu.vku.lancord.common.model.FriendItem;
import edu.vku.lancord.common.model.FriendRequestItem;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;

import java.io.IOException;

public class FriendRow extends HBox {
    @FXML private AvatarView avatarView;
    @FXML private Label nameLabel;
    @FXML private Label statusLabel;
    @FXML private HBox normalActions;
    @FXML private Button messageBtn;
    @FXML private IconButton moreBtn;
    @FXML private HBox pendingActions;
    @FXML private Button acceptBtn;
    @FXML private Button declineBtn;

    public FriendRow() {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/edu/vku/lancord/client/ui/v2/components/friend-row.fxml"));
        loader.setRoot(this);
        loader.setController(this);
        try {
            loader.load();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load friend-row.fxml", e);
        }
        avatarView.setSize(AvatarView.Size.MD);
        moreBtn.setIcon("more", 18.0);
    }

    public void setFriend(FriendItem item, Runnable onMessage) {
        avatarView.setUser(item.getUserId(), item.getDisplayName() != null ? item.getDisplayName() : item.getUsername(), item.getAvatarPath());
        avatarView.setShowStatus(true);
        avatarView.setOnline(item.isOnline());

        nameLabel.setText(item.getDisplayName() != null ? item.getDisplayName() : item.getUsername());
        if (item.isOnline()) {
            statusLabel.setText("● Active now");
            statusLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: -zc-success;");
        } else {
            statusLabel.setText("Last seen recently");
            statusLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: -zc-ink-2;");
        }

        normalActions.setVisible(true);
        normalActions.setManaged(true);
        pendingActions.setVisible(false);
        pendingActions.setManaged(false);

        if (onMessage != null) {
            messageBtn.setOnAction(e -> onMessage.run());
        }
        moreBtn.setOnAction(e -> ToastLayer.show(Toast.Kind.INFO, "Friend", "Friend options for " + item.getDisplayName()));
    }

    public void setPendingRequest(FriendRequestItem item, Runnable onAccept, Runnable onDecline) {
        avatarView.setUser(item.getFromUserId(), item.getDisplayName() != null ? item.getDisplayName() : item.getUsername(), item.getAvatarPath());
        avatarView.setShowStatus(false);

        nameLabel.setText(item.getDisplayName() != null ? item.getDisplayName() : item.getUsername());
        statusLabel.setText("Incoming friend request");
        statusLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: -zc-blue; -fx-font-weight: 600;");

        normalActions.setVisible(false);
        normalActions.setManaged(false);
        pendingActions.setVisible(true);
        pendingActions.setManaged(true);

        if (onAccept != null) {
            acceptBtn.setOnAction(e -> onAccept.run());
        }
        if (onDecline != null) {
            declineBtn.setOnAction(e -> onDecline.run());
        }
    }
}
