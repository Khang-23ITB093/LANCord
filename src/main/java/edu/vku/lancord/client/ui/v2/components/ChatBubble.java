package edu.vku.lancord.client.ui.v2.components;

import edu.vku.lancord.common.model.ChatMessage;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.text.SimpleDateFormat;

public class ChatBubble extends HBox {
    private static final SimpleDateFormat TIME_FMT = new SimpleDateFormat("HH:mm");

    @FXML private AvatarView avatarView;
    @FXML private VBox messageContainer;
    @FXML private Label senderNameLabel;
    @FXML private VBox bubbleBox;
    @FXML private Label contentLabel;
    @FXML private StackPane customContentHost;
    @FXML private HBox metaBox;
    @FXML private Label timeLabel;
    @FXML private Label statusLabel;

    private boolean isOutgoing = false;

    public ChatBubble() {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/edu/vku/lancord/client/ui/v2/components/chat-bubble.fxml"));
        loader.setRoot(this);
        loader.setController(this);
        try {
            loader.load();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load chat-bubble.fxml", e);
        }
        avatarView.setSize(AvatarView.Size.SM);
    }

    public void setMessage(ChatMessage msg, boolean outgoing, boolean showAvatar, boolean showSenderName) {
        this.isOutgoing = outgoing;

        if (outgoing) {
            setAlignment(Pos.BOTTOM_RIGHT);
            messageContainer.setAlignment(Pos.TOP_RIGHT);
            metaBox.setAlignment(Pos.CENTER_RIGHT);
            avatarView.setVisible(false);
            avatarView.setManaged(false);
            senderNameLabel.setVisible(false);
            senderNameLabel.setManaged(false);

            bubbleBox.getStyleClass().removeAll("bubble-in", "bubble-out", "bubble-sticker");
            bubbleBox.getStyleClass().add("bubble-out");
            contentLabel.getStyleClass().removeAll("bubble-text-in", "bubble-text-out");
            contentLabel.getStyleClass().add("bubble-text-out");
        } else {
            setAlignment(Pos.BOTTOM_LEFT);
            messageContainer.setAlignment(Pos.TOP_LEFT);
            metaBox.setAlignment(Pos.CENTER_LEFT);

            if (showAvatar) {
                avatarView.setUser(msg.getSenderDisplayName() != null ? msg.getSenderDisplayName() : msg.getSenderName(), msg.getSenderAvatarPath());
                avatarView.setVisible(true);
                avatarView.setManaged(true);
            } else {
                avatarView.setVisible(false);
                avatarView.setManaged(false);
            }

            if (showSenderName && msg.getSenderDisplayName() != null) {
                senderNameLabel.setText(msg.getSenderDisplayName());
                senderNameLabel.setVisible(true);
                senderNameLabel.setManaged(true);
            } else {
                senderNameLabel.setVisible(false);
                senderNameLabel.setManaged(false);
            }

            bubbleBox.getStyleClass().removeAll("bubble-in", "bubble-out", "bubble-sticker");
            bubbleBox.getStyleClass().add("bubble-in");
            contentLabel.getStyleClass().removeAll("bubble-text-in", "bubble-text-out");
            contentLabel.getStyleClass().add("bubble-text-in");
        }

        // Time formatting
        if (msg.getCreatedAt() != null) {
            timeLabel.setText(TIME_FMT.format(msg.getCreatedAt()));
        } else {
            timeLabel.setText("");
        }

        // Handle kind
        String kind = msg.getKind() != null ? msg.getKind().toUpperCase() : "TEXT";
        if ("STICKER".equals(kind)) {
            bubbleBox.getStyleClass().remove("bubble-out");
            bubbleBox.getStyleClass().remove("bubble-in");
            bubbleBox.getStyleClass().add("bubble-sticker");
            contentLabel.setStyle("-fx-font-size: 48px; -fx-padding: 0;");
            contentLabel.setText(msg.getContent());
        } else {
            contentLabel.setStyle("");
            contentLabel.setText(msg.getContent() != null ? msg.getContent() : "");
        }
    }

    public void setCustomContent(Node node) {
        if (node != null) {
            customContentHost.getChildren().setAll(node);
            customContentHost.setVisible(true);
            customContentHost.setManaged(true);
        } else {
            customContentHost.getChildren().clear();
            customContentHost.setVisible(false);
            customContentHost.setManaged(false);
        }
    }

    public void setSeen(boolean seen) {
        statusLabel.setVisible(seen);
        statusLabel.setManaged(seen);
        if (seen) {
            statusLabel.setText("Seen");
        }
    }
}
