package edu.vku.lancord.client.ui.v2.pages.chat;

import edu.vku.lancord.client.ui.v2.api.EventSubscription;
import edu.vku.lancord.client.ui.v2.app.BackendProvider;
import edu.vku.lancord.client.ui.v2.components.AvatarView;
import edu.vku.lancord.client.ui.v2.components.ChatHeader;
import edu.vku.lancord.client.ui.v2.components.Icon;
import edu.vku.lancord.client.ui.v2.components.MessageComposer;
import edu.vku.lancord.client.ui.v2.components.Toast;
import edu.vku.lancord.client.ui.v2.components.ToastLayer;
import edu.vku.lancord.client.ui.v2.components.TypingIndicator;
import edu.vku.lancord.client.ui.v2.media.MediaEngine;
import edu.vku.lancord.client.ui.v2.router.Disposable;
import edu.vku.lancord.client.ui.v2.router.ViewRouter;
import edu.vku.lancord.client.ui.v2.state.AppState;
import edu.vku.lancord.common.model.ChannelItem;
import edu.vku.lancord.common.model.RoomParticipant;
import edu.vku.lancord.common.model.RoomState;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import java.net.URL;
import java.util.HashMap;
import java.util.Map;
import java.util.ResourceBundle;

/**
 * Room voice/screen: join/leave qua {@code MediaApi}, danh sách người trong room
 * lấy từ push {@code ROOM_STATE}, chat phụ dùng chung {@link ChatThreadBinder}.
 */
public class RoomPageController implements Initializable, Disposable {

    @FXML private ChatHeader header;
    @FXML private FlowPane participantGrid;
    @FXML private ToggleButton micBtn;
    @FXML private ToggleButton camBtn;
    @FXML private ToggleButton screenBtn;
    @FXML private Button hangupBtn;

    @FXML private ScrollPane sideChatScroll;
    @FXML private VBox sideChatThread;
    @FXML private TypingIndicator sideTypingIndicator;
    @FXML private MessageComposer sideComposer;

    private ChatThreadBinder binder;
    private EventSubscription roomStateSubscription;
    private EventSubscription membershipSubscription;
    private javafx.beans.value.ChangeListener<edu.vku.lancord.common.model.GroupDetail> selectedGroupListener;
    private int channelId;
    private int groupId;
    private String roomName = "Room";
    private boolean muted = true;
    private boolean cameraOff = true;
    private boolean sharing;
    private boolean joined;
    private boolean active = true;
    private int myUserId = -1;
    private byte mySenderId = 0;
    private final Map<Byte, ImageView> participantVideoViews = new HashMap<>();

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        ChannelItem channel = AppState.getInstance().getSelectedChannel();
        if (channel == null || !"ROOM".equalsIgnoreCase(channel.getKind())) {
            header.setRoom("No room selected", 0, this::leaveRoom);
            sideComposer.setDisable(true);
            hangupBtn.setDisable(true);
            return;
        }

        var current = AppState.getInstance().getCurrentUser();
        myUserId = current == null ? -1 : current.getId();

        channelId = channel.getId();
        groupId = AppState.getInstance().getSelectedGroup() == null ? 0
                : AppState.getInstance().getSelectedGroup().getId();
        roomName = channel.getName() != null ? channel.getName() : "Room";
        header.setRoom(roomName, channel.getMemberCount(), this::leaveRoom);
        sideComposer.setPlaceholder("Message in " + roomName + "…");

        Tooltip.install(micBtn, new Tooltip("Bật / tắt micro"));
        Tooltip.install(camBtn, new Tooltip("Bật / tắt camera"));
        Tooltip.install(screenBtn, new Tooltip("Chia sẻ màn hình"));
        Tooltip.install(hangupBtn, new Tooltip("Rời phòng"));

        updateControlIcons();
        hangupBtn.setGraphic(Icon.of("close", 18.0, Color.WHITE));
        hangupBtn.setOnAction(e -> leaveRoom());

        micBtn.setOnAction(e -> toggleMic());
        camBtn.setOnAction(e -> toggleCamera());
        screenBtn.setOnAction(e -> toggleScreen());

        MediaEngine media = MediaEngine.get();
        media.bindBackend();
        media.prepareRoomSession(channelId, groupId, roomName);
        media.setLocalFrameListener(this::onLocalVideoFrame);
        media.setRoomFrameListener(this::onRoomVideoFrame);
        media.setCallStateChangedListener(this::syncControlsFromMedia);

        binder = new ChatThreadBinder("GROUP", channelId, sideChatThread, sideChatScroll, sideComposer)
                .setTypingIndicator(sideTypingIndicator);
        binder.bind();
        sideComposer.setOnAttach(binder::attach);
        sideComposer.setOnVoiceRecorded(binder::attach);

        roomStateSubscription = BackendProvider.media().onRoomState(this::renderRoomState);
        selectedGroupListener = (obs, ov, nv) -> {
            if (ov != null && ov.getId() == groupId && nv == null && active) {
                leaveRoom();
            }
        };
        AppState.getInstance().selectedGroupProperty().addListener(selectedGroupListener);
        membershipSubscription = BackendProvider.backend().onGroupMembershipChanged(() -> {
            if (groupId > 0 && active) {
                BackendProvider.directory().loadGroupDetail(groupId, detail -> {
                    String m = detail != null ? detail.getMembership() : null;
                    boolean member = "OWNER".equalsIgnoreCase(m)
                            || "ADMIN".equalsIgnoreCase(m)
                            || "MEMBER".equalsIgnoreCase(m);
                    if (!member && active) {
                        leaveRoom();
                    }
                });
            }
        });
        joinRoom();
    }

    private void joinRoom() {
        BackendProvider.media().joinRoom(channelId, state -> {
            if (!active) {
                BackendProvider.media().leaveRoom(channelId, null);
                return;
            }
            if (state == null) {
                leaveRoom();
                return;
            }
            joined = true;
            MediaEngine media = MediaEngine.get();
            media.ensureRoomMediaJoined(channelId, groupId, roomName);
            mySenderId = resolveMySenderId(state, media);
            syncControlsFromMedia();
            BackendProvider.media().updateRoomMedia(channelId, !cameraOff, !muted, sharing);
            renderRoomState(state);
        });
    }

    private byte resolveMySenderId(RoomState state, MediaEngine media) {
        if (state != null && state.getParticipants() != null && myUserId > 0) {
            for (RoomParticipant p : state.getParticipants()) {
                if (p.getUserId() == myUserId && p.getSenderId() > 0) {
                    return (byte) p.getSenderId();
                }
            }
        }
        return media.getMyRoomSenderId();
    }

    private void syncControlsFromMedia() {
        if (!active) {
            return;
        }
        MediaEngine media = MediaEngine.get();
        muted = media.isMicMuted();
        cameraOff = !media.isCamEnabled();
        sharing = media.isSharingScreen();
        updateControlIcons();
        if (joined) {
            BackendProvider.media().updateRoomMedia(channelId, !cameraOff, !muted, sharing);
        }
    }

    private void renderRoomState(RoomState state) {
        if (!active || state == null) {
            return;
        }
        if (state.getChannelId() != 0 && state.getChannelId() != channelId) {
            return;
        }
        MediaEngine media = MediaEngine.get();
        mySenderId = resolveMySenderId(state, media);
        if (joined) {
            media.ensureRoomMediaJoined(channelId, groupId, roomName);
        }
        Map<Byte, Image> previousFrames = new HashMap<>();
        for (Map.Entry<Byte, ImageView> e : participantVideoViews.entrySet()) {
            if (e.getValue().getImage() != null) {
                previousFrames.put(e.getKey(), e.getValue().getImage());
            }
        }
        participantVideoViews.clear();
        participantGrid.getChildren().clear();
        for (RoomParticipant participant : state.getParticipants()) {
            participantGrid.getChildren().add(buildTile(participant, previousFrames.get((byte) participant.getSenderId())));
        }
        header.setRoom(roomName, state.getParticipants().size(), this::leaveRoom);
    }

    private StackPane buildTile(RoomParticipant participant, Image existingFrame) {
        String border = participant.isSharing() ? "#F5325B" : (participant.isMicOn() ? "#18A957" : "#374151");
        StackPane tile = new StackPane();
        tile.setPrefSize(320, 190);
        tile.setStyle("-fx-background-color: #1F2937; -fx-background-radius: 12px; -fx-border-color: " + border
                + "; -fx-border-radius: 12px; -fx-border-width: 2px;");

        boolean hasVideo = existingFrame != null && (participant.isCamOn() || participant.isSharing());
        ImageView videoView = new ImageView();
        videoView.setFitWidth(316);
        videoView.setFitHeight(186);
        videoView.setPreserveRatio(true);
        videoView.setVisible(hasVideo);
        videoView.setManaged(hasVideo);
        if (hasVideo) {
            videoView.setImage(existingFrame);
        }
        if (participant.getSenderId() > 0) {
            participantVideoViews.put((byte) participant.getSenderId(), videoView);
        }

        VBox info = new VBox(8);
        info.setAlignment(Pos.CENTER);

        AvatarView avatar = new AvatarView();
        avatar.setSize(AvatarView.Size.LG);
        avatar.setUser(participant.getUserId(), participant.getDisplayName(), null);

        boolean isSelf = myUserId > 0 && participant.getUserId() == myUserId;
        String displayTitle = participant.getDisplayName() + (isSelf ? " (You)" : "");
        Label name = new Label((participant.isSharing() ? "🖥 " : "") + displayTitle);
        name.setStyle("-fx-font-size: 12px; -fx-font-weight: 600; -fx-text-fill: #E5E7EB;");

        String statusText = participant.isSharing()
                ? "Sharing screen"
                : (participant.isCamOn() ? "Camera on" : (participant.isMicOn() ? "Mic active" : "Muted"));
        Label status = new Label(statusText);
        status.setStyle("-fx-font-size: 11px; -fx-text-fill: #9CA3AF;");

        info.getChildren().addAll(avatar, name, status);

        Label videoBadge = new Label(displayTitle + " · " + statusText);
        videoBadge.setStyle("-fx-background-color: rgba(17,24,39,0.78); -fx-text-fill: #F9FAFB; "
                + "-fx-font-size: 11px; -fx-font-weight: 600; -fx-padding: 3 8; -fx-background-radius: 6px;");
        StackPane.setAlignment(videoBadge, Pos.BOTTOM_LEFT);
        StackPane.setMargin(videoBadge, new Insets(8));

        tile.getChildren().addAll(info, videoView, videoBadge);
        return tile;
    }

    private void onLocalVideoFrame(Image frame) {
        if (!active || frame == null) {
            return;
        }
        byte sid = mySenderId != 0 ? mySenderId : MediaEngine.get().getMyRoomSenderId();
        if (sid != 0) {
            onRoomVideoFrame(sid, frame);
        }
    }

    private void onRoomVideoFrame(byte senderId, Image frame) {
        if (!active || frame == null) {
            return;
        }
        ImageView iv = participantVideoViews.get(senderId);
        if (iv != null) {
            iv.setImage(frame);
            if (!iv.isVisible()) {
                iv.setVisible(true);
                iv.setManaged(true);
            }
        }
    }

    private void toggleMic() {
        MediaEngine media = MediaEngine.get();
        media.ensureRoomMediaJoined(channelId, groupId, roomName);
        media.toggleMic();
        muted = media.isMicMuted();
        updateControlIcons();
        if (joined) {
            BackendProvider.media().updateRoomMedia(channelId, !cameraOff, !muted, sharing);
        }
        ToastLayer.show(Toast.Kind.INFO, "Audio", muted ? "Microphone muted" : "Microphone active");
    }

    private void toggleCamera() {
        MediaEngine media = MediaEngine.get();
        media.ensureRoomMediaJoined(channelId, groupId, roomName);
        media.toggleCam();
        cameraOff = !media.isCamEnabled();
        sharing = media.isSharingScreen();
        updateControlIcons();
        if (joined) {
            BackendProvider.media().updateRoomMedia(channelId, !cameraOff, !muted, sharing);
        }
        ToastLayer.show(Toast.Kind.INFO, "Camera", cameraOff ? "Camera off" : "Camera on");
    }

    private void toggleScreen() {
        MediaEngine media = MediaEngine.get();
        media.ensureRoomMediaJoined(channelId, groupId, roomName);
        media.toggleScreenShare();
        sharing = media.isSharingScreen();
        cameraOff = !media.isCamEnabled();
        updateControlIcons();
        if (joined) {
            BackendProvider.media().updateRoomMedia(channelId, !cameraOff, !muted, sharing);
        }
        ToastLayer.show(Toast.Kind.INFO, "Screen", sharing ? "Started screen share" : "Stopped screen share");
    }

    private void updateControlIcons() {
        boolean micActive = !muted;
        boolean camActive = !cameraOff;
        micBtn.setSelected(micActive);
        camBtn.setSelected(camActive);
        screenBtn.setSelected(sharing);

        applyControlStyle(micBtn, micActive);
        applyControlStyle(camBtn, camActive);
        applyControlStyle(screenBtn, sharing);

        micBtn.setGraphic(Icon.of(muted ? "mic-off" : "mic", 19.0, muted ? Color.web("#FCA5A5") : Color.WHITE));
        camBtn.setGraphic(Icon.of(cameraOff ? "camera-off" : "camera", 19.0, cameraOff ? Color.web("#FCA5A5") : Color.WHITE));
        screenBtn.setGraphic(Icon.of("screen", 19.0, sharing ? Color.WHITE : Color.web("#D1D5DB")));
    }

    private void applyControlStyle(ToggleButton btn, boolean on) {
        btn.getStyleClass().removeAll("room-ctrl-btn-active", "room-ctrl-btn-off");
        btn.getStyleClass().add(on ? "room-ctrl-btn-active" : "room-ctrl-btn-off");
    }

    private void leaveRoom() {
        active = false;
        MediaEngine media = MediaEngine.get();
        media.setLocalFrameListener(null);
        media.setRoomFrameListener(null);
        media.setCallStateChangedListener(null);
        media.leaveRoomMediaOnly();
        sharing = false;
        cameraOff = true;
        muted = true;
        if (joined) {
            BackendProvider.media().leaveRoom(channelId, null);
            joined = false;
        }
        if (ViewRouter.getMainRouter() != null) {
            edu.vku.lancord.common.model.GroupDetail group = AppState.getInstance().getSelectedGroup();
            ChannelItem fallbackText = findGeneralOrFirstTextChannel(group);
            if (fallbackText != null) {
                AppState.getInstance().setSelectedChannel(fallbackText);
                ViewRouter.getMainRouter().navigate(edu.vku.lancord.client.ui.v2.router.Route.CHAT_GROUP, null);
            } else {
                AppState.getInstance().setSelectedChannel(null);
                ViewRouter.getMainRouter().navigate(edu.vku.lancord.client.ui.v2.router.Route.WELCOME, null);
            }
        }
    }

    private ChannelItem findGeneralOrFirstTextChannel(edu.vku.lancord.common.model.GroupDetail group) {
        if (group == null || group.getChannels() == null) {
            return null;
        }
        ChannelItem firstText = null;
        for (ChannelItem ch : group.getChannels()) {
            if ("TEXT".equalsIgnoreCase(ch.getKind())) {
                if ("general".equalsIgnoreCase(ch.getName())) {
                    return ch;
                }
                if (firstText == null) {
                    firstText = ch;
                }
            }
        }
        return firstText;
    }

    @Override
    public void onDispose() {
        active = false;
        MediaEngine media = MediaEngine.get();
        media.setLocalFrameListener(null);
        media.setRoomFrameListener(null);
        media.setCallStateChangedListener(null);
        media.leaveRoomMediaOnly();
        if (selectedGroupListener != null) {
            AppState.getInstance().selectedGroupProperty().removeListener(selectedGroupListener);
            selectedGroupListener = null;
        }
        if (membershipSubscription != null) {
            membershipSubscription.close();
            membershipSubscription = null;
        }
        if (roomStateSubscription != null) {
            roomStateSubscription.close();
            roomStateSubscription = null;
        }
        if (joined) {
            BackendProvider.media().leaveRoom(channelId, null);
            joined = false;
        }
        if (binder != null) {
            binder.onDispose();
        } else {
            sideComposer.closeDrawer();
        }
    }
}
