package edu.vku.lancord.client.ui.v2.components;

import edu.vku.lancord.common.model.CallLogFormatter;
import edu.vku.lancord.common.model.ConversationItem;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;

import java.io.IOException;
import java.text.SimpleDateFormat;

public class ConversationRow extends HBox {
    private static final SimpleDateFormat TIME_FMT = new SimpleDateFormat("HH:mm");

    @FXML private Region activeBar;
    @FXML private AvatarView avatarView;
    @FXML private Label nameLabel;
    @FXML private Label previewLabel;
    @FXML private Label timeLabel;
    @FXML private Badge unreadBadge;

    private ConversationItem conversation;

    public ConversationRow() {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/edu/vku/lancord/client/ui/v2/components/conversation-row.fxml"));
        loader.setRoot(this);
        loader.setController(this);
        try {
            loader.load();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load conversation-row.fxml", e);
        }
        avatarView.setSize(AvatarView.Size.ROW);
    }

    public void setConversation(ConversationItem item) {
        this.conversation = item;
        boolean isDm = "DM".equalsIgnoreCase(item.getContextType());
        avatarView.setUser(isDm ? item.getContextId() : 0, item.getTitle(), item.getAvatarPath());
        avatarView.setShowStatus(isDm);
        if (isDm) {
            avatarView.setOnline(item.isOnline());
        }

        nameLabel.setText(item.getTitle() != null ? item.getTitle() : "");
        String preview = item.getPreview() != null ? item.getPreview() : "";
        if (CallLogFormatter.isCallLog(preview)) {
            preview = CallLogFormatter.formatPreview(preview, false);
        }
        previewLabel.setText(preview);

        int unread = item.getUnreadCount();
        unreadBadge.setCount(unread);

        if (unread > 0) {
            nameLabel.setStyle("-fx-font-weight: 700; -fx-text-fill: -zc-ink;");
            previewLabel.setStyle("-fx-text-fill: -zc-ink; -fx-font-weight: 600;");
        } else {
            nameLabel.setStyle("-fx-font-weight: 600; -fx-text-fill: -zc-ink;");
            previewLabel.setStyle("-fx-text-fill: -zc-ink-2; -fx-font-weight: normal;");
        }

        if (item.getLastMessageAt() != null) {
            timeLabel.setText(TIME_FMT.format(item.getLastMessageAt()));
        } else {
            timeLabel.setText("");
        }
    }

    public ConversationItem getConversation() {
        return conversation;
    }

    public void setSelected(boolean selected) {
        activeBar.setVisible(selected);
        if (selected) {
            if (!getStyleClass().contains("conversation-row-selected")) {
                getStyleClass().add("conversation-row-selected");
            }
        } else {
            getStyleClass().remove("conversation-row-selected");
        }
    }

    public void setOnClick(Runnable action) {
        setOnMouseClicked(e -> {
            if (action != null) {
                action.run();
            }
        });
    }
}
