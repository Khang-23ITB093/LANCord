package edu.vku.lancord.client.ui.v2.components;

import edu.vku.lancord.common.model.ChatMessage;
import edu.vku.lancord.common.model.MessageReaction;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public class ChatBubble extends HBox {
    private static final SimpleDateFormat TIME_FMT = new SimpleDateFormat("HH:mm");
    private static final String[][] REACTION_SPECS = {
            {"HEART", "❤️", "Thả tim"},
            {"HAHA", "😄", "Haha"},
            {"ANGRY", "😡", "Giận dữ"},
            {"SAD", "😢", "Buồn bả"}
    };

    @FXML private AvatarView avatarView;
    @FXML private VBox messageContainer;
    @FXML private Label senderNameLabel;
    @FXML private HBox bubbleRow;
    @FXML private VBox bubbleBox;
    @FXML private HBox quickReactBar;
    @FXML private HBox reactionsBox;
    @FXML private Label contentLabel;
    @FXML private StackPane customContentHost;
    @FXML private HBox metaBox;
    @FXML private Label timeLabel;
    @FXML private Label statusLabel;

    private boolean isOutgoing = false;
    private boolean reactionsEnabled = false;
    private Consumer<String> onReactionSelected;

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
        initQuickReactionBar();
    }

    private void initQuickReactionBar() {
        ContextMenu contextMenu = new ContextMenu();
        for (String[] spec : REACTION_SPECS) {
            String key = spec[0];
            String emoji = spec[1];
            String tip = spec[2];

            Button btn = new Button();
            btn.setGraphic(ReactionIcon.of(key, 18.0));
            btn.getStyleClass().add("quick-react-btn");
            Tooltip.install(btn, new Tooltip(tip));
            btn.setOnAction(e -> {
                if (onReactionSelected != null) {
                    onReactionSelected.accept(key);
                }
                hideQuickReactBar();
            });
            quickReactBar.getChildren().add(btn);

            MenuItem mi = new MenuItem(tip);
            mi.setGraphic(ReactionIcon.of(key, 16.0));
            mi.setOnAction(e -> {
                if (onReactionSelected != null) {
                    onReactionSelected.accept(key);
                }
            });
            contextMenu.getItems().add(mi);
        }

        messageContainer.setOnMouseEntered(e -> {
            if (reactionsEnabled && onReactionSelected != null) {
                quickReactBar.setVisible(true);
                quickReactBar.setManaged(true);
            }
        });
        messageContainer.setOnMouseExited(e -> hideQuickReactBar());
        bubbleBox.setOnContextMenuRequested(e -> {
            if (reactionsEnabled && onReactionSelected != null) {
                contextMenu.show(bubbleBox, e.getScreenX(), e.getScreenY());
            }
        });
    }

    private void hideQuickReactBar() {
        quickReactBar.setVisible(false);
        quickReactBar.setManaged(false);
    }

    public void setOnReactionSelected(Consumer<String> handler) {
        this.onReactionSelected = handler;
    }

    public void setMessage(ChatMessage msg, boolean outgoing, boolean showAvatar, boolean showSenderName) {
        this.isOutgoing = outgoing;
        this.reactionsEnabled = !outgoing && msg != null && msg.getId() > 0;

        if (outgoing) {
            setAlignment(Pos.BOTTOM_RIGHT);
            messageContainer.setAlignment(Pos.TOP_RIGHT);
            bubbleRow.setAlignment(Pos.CENTER_RIGHT);
            bubbleRow.getChildren().setAll(quickReactBar, bubbleBox);
            reactionsBox.setAlignment(Pos.CENTER_RIGHT);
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
            bubbleRow.setAlignment(Pos.CENTER_LEFT);
            bubbleRow.getChildren().setAll(bubbleBox, quickReactBar);
            reactionsBox.setAlignment(Pos.CENTER_LEFT);
            metaBox.setAlignment(Pos.CENTER_LEFT);

            if (showAvatar) {
                avatarView.setUser(msg.getSenderId(),
                        msg.getSenderDisplayName() != null ? msg.getSenderDisplayName() : msg.getSenderName(),
                        msg.getSenderAvatarPath());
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
            String sticker = msg.getContent() != null ? msg.getContent() : "";
            if (EmojiRenderer.getImage(sticker) != null) {
                contentLabel.setText("");
                contentLabel.setVisible(false);
                contentLabel.setManaged(false);
                setCustomContent(EmojiRenderer.nodeFor(sticker, 48.0));
            } else {
                contentLabel.setStyle("-fx-font-size: 48px; -fx-padding: 0;");
                contentLabel.setText(sticker);
                contentLabel.setVisible(true);
                contentLabel.setManaged(true);
            }
        } else {
            contentLabel.setStyle("");
            String text = msg.getContent() != null ? msg.getContent() : "";
            if (!text.isEmpty() && EmojiRenderer.containsSupportedEmoji(text)) {
                contentLabel.setText("");
                contentLabel.setVisible(false);
                contentLabel.setManaged(false);
                setCustomContent(EmojiRenderer.buildRichTextFlow(
                        text, outgoing ? "bubble-text-out" : "bubble-text-in", 19.0));
            } else {
                contentLabel.setText(text);
                boolean hasText = !text.isEmpty();
                contentLabel.setVisible(hasText);
                contentLabel.setManaged(hasText);
            }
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

    /** Hiển thị thẻ trung tính (vd: lịch sử cuộc gọi kiểu Zalo) không bọc nền xanh của bubble tin nhắn. */
    public void setNeutralCardContent(Node node) {
        this.reactionsEnabled = false;
        hideQuickReactBar();
        bubbleBox.getStyleClass().removeAll("bubble", "bubble-in", "bubble-out", "bubble-sticker");
        bubbleBox.setStyle("-fx-background-color: transparent; -fx-padding: 0;");
        contentLabel.setText("");
        contentLabel.setVisible(false);
        contentLabel.setManaged(false);
        setCustomContent(node);
    }

    public void setReactions(List<MessageReaction> reactions, int myUserId) {
        reactionsBox.getChildren().clear();
        if (reactions == null || reactions.isEmpty()) {
            reactionsBox.setVisible(false);
            reactionsBox.setManaged(false);
            return;
        }
        Map<String, List<MessageReaction>> grouped = new LinkedHashMap<>();
        for (MessageReaction r : reactions) {
            if (r.getReaction() != null) {
                grouped.computeIfAbsent(r.getReaction().toUpperCase(), k -> new ArrayList<>()).add(r);
            }
        }
        if (grouped.isEmpty()) {
            reactionsBox.setVisible(false);
            reactionsBox.setManaged(false);
            return;
        }
        for (Map.Entry<String, List<MessageReaction>> entry : grouped.entrySet()) {
            String key = entry.getKey();
            List<MessageReaction> users = entry.getValue();
            boolean mine = false;
            StringBuilder who = new StringBuilder();
            for (MessageReaction u : users) {
                if (u.getUserId() == myUserId) mine = true;
                if (who.length() > 0) who.append(", ");
                who.append(u.getDisplayName() != null ? u.getDisplayName() : ("User #" + u.getUserId()));
            }
            Button pill = new Button(users.size() > 1 ? String.valueOf(users.size()) : "");
            pill.setGraphic(ReactionIcon.of(key, 14.0));
            pill.setGraphicTextGap(users.size() > 1 ? 4.0 : 0.0);
            pill.getStyleClass().add("reaction-pill");
            if (mine) {
                pill.getStyleClass().add("reaction-pill-mine");
            }
            Tooltip.install(pill, new Tooltip(who.toString()));
            if (isOutgoing) {
                pill.setStyle("-fx-cursor: default;");
            } else {
                pill.setOnAction(e -> {
                    if (onReactionSelected != null) {
                        onReactionSelected.accept(key);
                    }
                });
            }
            reactionsBox.getChildren().add(pill);
        }
        reactionsBox.setVisible(true);
        reactionsBox.setManaged(true);
    }

    public void setSeen(boolean seen) {
        setMessageStatus(seen ? "Đã xem" : null, seen);
    }

    public void setMessageStatus(String statusText, boolean seen) {
        if (statusText == null || statusText.isEmpty()) {
            statusLabel.setVisible(false);
            statusLabel.setManaged(false);
            return;
        }
        statusLabel.setText(statusText);
        statusLabel.setStyle(seen
                ? "-fx-text-fill: -zc-blue; -fx-font-weight: 600;"
                : "-fx-text-fill: -zc-ink-3;");
        statusLabel.setVisible(true);
        statusLabel.setManaged(true);
    }
}
