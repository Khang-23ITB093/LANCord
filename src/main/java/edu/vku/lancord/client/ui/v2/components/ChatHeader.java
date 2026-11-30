package edu.vku.lancord.client.ui.v2.components;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;

import java.io.IOException;

public class ChatHeader extends HBox {
    @FXML private AvatarView headerAvatar;
    @FXML private Label titleLabel;
    @FXML private Label topicLabel;
    @FXML private Label subtitleLabel;
    @FXML private HBox actionsBox;
    @FXML private IconButton phoneBtn;
    @FXML private IconButton videoBtn;
    @FXML private IconButton searchBtn;
    @FXML private IconButton membersBtn;
    @FXML private IconButton moreBtn;
    @FXML private Button leaveBtn;

    public ChatHeader() {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/edu/vku/lancord/client/ui/v2/components/chat-header.fxml"));
        loader.setRoot(this);
        loader.setController(this);
        try {
            loader.load();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load chat-header.fxml", e);
        }
        headerAvatar.setSize(AvatarView.Size.MD);
        phoneBtn.setIcon("phone", 18.0);
        videoBtn.setIcon("video", 18.0);
        searchBtn.setIcon("search", 18.0);
        membersBtn.setIcon("users", 18.0);
        moreBtn.setIcon("more", 18.0);

        phoneBtn.setOnAction(e -> {
            if (onVoiceCall != null) {
                onVoiceCall.run();
            }
        });
        videoBtn.setOnAction(e -> {
            if (onVideoCall != null) {
                onVideoCall.run();
            }
        });
        searchBtn.setOnAction(e -> ToastLayer.show(Toast.Kind.INFO, "Search", "Search in conversation"));
        membersBtn.setOnAction(e -> {
            if (onMembersAction != null) {
                onMembersAction.run();
            }
        });
        moreBtn.setOnAction(e -> {
            if (onMoreAction != null) {
                onMoreAction.run();
            } else {
                ToastLayer.show(Toast.Kind.INFO, "Options", "Conversation settings");
            }
        });
    }

    private Runnable onVoiceCall;
    private Runnable onVideoCall;
    private Runnable onMembersAction;
    private Runnable onMoreAction;

    public void setOnVoiceCall(Runnable action) {
        this.onVoiceCall = action;
    }

    public void setOnVideoCall(Runnable action) {
        this.onVideoCall = action;
    }

    public void setOnMembersAction(Runnable action) {
        this.onMembersAction = action;
    }

    public void setOnMoreAction(Runnable action) {
        this.onMoreAction = action;
    }

    public void setDm(String name, String avatarPath, boolean online) {
        setDm(0, name, avatarPath, online);
    }

    public void setDm(int userId, String name, String avatarPath, boolean online) {
        headerAvatar.setUser(userId, name, avatarPath);
        headerAvatar.setShowStatus(true);
        headerAvatar.setOnline(online);
        headerAvatar.setVisible(true);
        headerAvatar.setManaged(true);

        titleLabel.setText(name != null ? name : "");
        topicLabel.setVisible(false);
        topicLabel.setManaged(false);

        if (online) {
            subtitleLabel.setText("● Active now");
            subtitleLabel.setStyle("-fx-text-fill: -zc-success;");
        } else {
            subtitleLabel.setText("● Offline");
            subtitleLabel.setStyle("-fx-text-fill: -zc-ink-2;");
        }
        subtitleLabel.setVisible(true);
        subtitleLabel.setManaged(true);

        phoneBtn.setVisible(true); phoneBtn.setManaged(true);
        videoBtn.setVisible(true); videoBtn.setManaged(true);
        searchBtn.setVisible(true); searchBtn.setManaged(true);
        membersBtn.setVisible(false); membersBtn.setManaged(false);
        leaveBtn.setVisible(false); leaveBtn.setManaged(false);
    }

    public void setGroupChannel(String channelName, String topic, int memberCount) {
        headerAvatar.setVisible(false);
        headerAvatar.setManaged(false);

        titleLabel.setText(channelName.startsWith("#") ? channelName : "# " + channelName);
        if (topic != null && !topic.isEmpty()) {
            topicLabel.setText("| " + topic);
            topicLabel.setVisible(true);
            topicLabel.setManaged(true);
        } else {
            topicLabel.setVisible(false);
            topicLabel.setManaged(false);
        }

        subtitleLabel.setText(memberCount + " members");
        subtitleLabel.setStyle("-fx-text-fill: -zc-ink-2;");
        subtitleLabel.setVisible(true);
        subtitleLabel.setManaged(true);

        phoneBtn.setVisible(false); phoneBtn.setManaged(false);
        videoBtn.setVisible(false); videoBtn.setManaged(false);
        searchBtn.setVisible(true); searchBtn.setManaged(true);
        membersBtn.setVisible(true); membersBtn.setManaged(true);
        leaveBtn.setVisible(false); leaveBtn.setManaged(false);
    }

    public void setRoom(String roomName, int inRoomCount, Runnable onLeave) {
        headerAvatar.setVisible(false);
        headerAvatar.setManaged(false);

        titleLabel.setText(roomName.startsWith("🔊") ? roomName : "🔊 " + roomName);
        topicLabel.setVisible(false);
        topicLabel.setManaged(false);

        subtitleLabel.setText(inRoomCount + " in room");
        subtitleLabel.setStyle("-fx-text-fill: -zc-success; -fx-font-weight: 600;");
        subtitleLabel.setVisible(true);
        subtitleLabel.setManaged(true);

        phoneBtn.setVisible(false); phoneBtn.setManaged(false);
        videoBtn.setVisible(false); videoBtn.setManaged(false);
        searchBtn.setVisible(false); searchBtn.setManaged(false);
        membersBtn.setVisible(false); membersBtn.setManaged(false);
        leaveBtn.setVisible(true); leaveBtn.setManaged(true);
        if (onLeave != null) {
            leaveBtn.setOnAction(e -> onLeave.run());
        }
    }
}
