package edu.vku.lancord.client.ui.v2.pages.chat;

import edu.vku.lancord.client.ui.v2.api.EventSubscription;
import edu.vku.lancord.client.ui.v2.app.BackendProvider;
import edu.vku.lancord.client.ui.v2.components.AvatarView;
import edu.vku.lancord.client.ui.v2.components.ChatHeader;
import edu.vku.lancord.client.ui.v2.components.Icon;
import edu.vku.lancord.client.ui.v2.components.MessageComposer;
import edu.vku.lancord.client.ui.v2.components.Toast;
import edu.vku.lancord.client.ui.v2.components.ToastLayer;
import edu.vku.lancord.client.ui.v2.router.Disposable;
import edu.vku.lancord.client.ui.v2.router.ViewRouter;
import edu.vku.lancord.client.ui.v2.state.AppState;
import edu.vku.lancord.common.model.ChannelItem;
import edu.vku.lancord.common.model.RoomParticipant;
import edu.vku.lancord.common.model.RoomState;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import java.net.URL;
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
    @FXML private MessageComposer sideComposer;

    private ChatThreadBinder binder;
    private EventSubscription roomStateSubscription;
    private int channelId;
    private boolean muted;
    private boolean cameraOff = true;
    private boolean sharing;
    private boolean joined;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        ChannelItem channel = AppState.getInstance().getSelectedChannel();
        if (channel == null || !"ROOM".equalsIgnoreCase(channel.getKind())) {
            header.setRoom("No room selected", 0, this::leaveRoom);
            sideComposer.setDisable(true);
            hangupBtn.setDisable(true);
            return;
        }

        channelId = channel.getId();
        header.setRoom(channel.getName(), channel.getMemberCount(), this::leaveRoom);
        sideComposer.setPlaceholder("Message in " + channel.getName() + "…");

        updateControlIcons();
        hangupBtn.setGraphic(Icon.of("close", 18.0, Color.WHITE));
        hangupBtn.setOnAction(e -> leaveRoom());

        micBtn.setOnAction(e -> toggleMic());
        camBtn.setOnAction(e -> toggleCamera());
        screenBtn.setOnAction(e -> toggleScreen());

        edu.vku.lancord.client.ui.v2.media.MediaEngine.get().bindBackend();

        binder = new ChatThreadBinder("GROUP", channelId, sideChatThread, sideChatScroll, sideComposer);
        binder.bind();
        sideComposer.setOnAttach(binder::attach);
        sideComposer.setOnVoiceRecorded(binder::attach);

        roomStateSubscription = BackendProvider.media().onRoomState(this::renderRoomState);
        joinRoom();
    }

    private void joinRoom() {
        BackendProvider.media().joinRoom(channelId, state -> {
            joined = true;
            renderRoomState(state);
        });
    }

    private void renderRoomState(RoomState state) {
        if (state == null) {
            return;
        }
        if (state.getChannelId() != 0 && state.getChannelId() != channelId) {
            return;
        }
        participantGrid.getChildren().clear();
        for (RoomParticipant participant : state.getParticipants()) {
            participantGrid.getChildren().add(buildTile(participant));
        }
        header.setRoom(AppState.getInstance().getSelectedChannel() == null
                        ? "Room" : AppState.getInstance().getSelectedChannel().getName(),
                state.getParticipants().size(), this::leaveRoom);
    }

    private VBox buildTile(RoomParticipant participant) {
        VBox tile = new VBox(8);
        tile.setAlignment(Pos.CENTER);
        tile.setPrefSize(320, 180);
        String border = participant.isSharing() ? "#F5325B" : (participant.isMicOn() ? "#18A957" : "#374151");
        tile.setStyle("-fx-background-color: #1F2937; -fx-background-radius: 12px; -fx-border-color: " + border
                + "; -fx-border-radius: 12px; -fx-border-width: 2px; -fx-padding: 12px;");

        AvatarView avatar = new AvatarView();
        avatar.setSize(AvatarView.Size.LG);
        avatar.setUser(participant.getDisplayName(), null);

        Label name = new Label((participant.isSharing() ? "🖥 " : "") + participant.getDisplayName());
        name.setStyle("-fx-font-size: 12px; -fx-font-weight: 600; -fx-text-fill: #E5E7EB;");

        Label status = new Label(participant.isCamOn() ? "Camera on" : "Camera off");
        status.setStyle("-fx-font-size: 11px; -fx-text-fill: #9CA3AF;");

        tile.getChildren().addAll(avatar, name, status);
        return tile;
    }

    private void toggleMic() {
        muted = !muted;
        updateControlIcons();
        ToastLayer.show(Toast.Kind.INFO, "Audio", muted ? "Microphone muted" : "Microphone active");
    }

    private void toggleCamera() {
        cameraOff = !cameraOff;
        updateControlIcons();
        if (cameraOff) {
            edu.vku.lancord.client.ui.v2.media.MediaEngine.get().end();
        } else {
            int groupId = AppState.getInstance().getSelectedGroup() == null ? 0
                    : AppState.getInstance().getSelectedGroup().getId();
            edu.vku.lancord.client.ui.v2.media.MediaEngine.get().startScreenShare(channelId, groupId);
        }
    }

    private void toggleScreen() {
        sharing = !sharing;
        updateControlIcons();
        int groupId = AppState.getInstance().getSelectedGroup() == null ? 0
                : AppState.getInstance().getSelectedGroup().getId();
        if (sharing) {
            edu.vku.lancord.client.ui.v2.media.MediaEngine.get().startScreenShare(channelId, groupId);
            ToastLayer.show(Toast.Kind.INFO, "Screen", "Started screen share");
        } else {
            edu.vku.lancord.client.ui.v2.media.MediaEngine.get().stopScreenShare();
            ToastLayer.show(Toast.Kind.INFO, "Screen", "Stopped screen share");
        }
    }

    private void updateControlIcons() {
        micBtn.setGraphic(Icon.of(muted ? "mic-off" : "mic", 20.0, muted ? Color.web("#F5325B") : Color.WHITE));
        camBtn.setGraphic(Icon.of(cameraOff ? "camera-off" : "camera", 20.0, cameraOff ? Color.web("#F5325B") : Color.WHITE));
        screenBtn.setGraphic(Icon.of("screen", 20.0, sharing ? Color.web("#F5325B") : Color.WHITE));
    }

    private void leaveRoom() {
        if (sharing) {
            edu.vku.lancord.client.ui.v2.media.MediaEngine.get().stopScreenShare();
            sharing = false;
        }
        if (joined) {
            BackendProvider.media().leaveRoom(channelId, null);
            joined = false;
        }
        if (ViewRouter.getMainRouter() != null) {
            ViewRouter.getMainRouter().pop();
        }
    }

    @Override
    public void onDispose() {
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
