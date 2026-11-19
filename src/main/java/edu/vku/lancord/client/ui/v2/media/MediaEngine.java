package edu.vku.lancord.client.ui.v2.media;

import edu.vku.lancord.client.media.AudioCaptureThread;
import edu.vku.lancord.client.media.AudioPlaybackRenderer;
import edu.vku.lancord.client.media.ScreenCaptureThread;
import edu.vku.lancord.client.media.WebcamCaptureThread;
import edu.vku.lancord.client.ui.v2.api.CallInvite;
import edu.vku.lancord.client.ui.v2.api.EventSubscription;
import edu.vku.lancord.client.ui.v2.api.StreamInfo;
import edu.vku.lancord.client.ui.v2.app.BackendProvider;
import edu.vku.lancord.client.ui.v2.app.ConnectionManager;
import edu.vku.lancord.client.ui.v2.components.Icon;
import edu.vku.lancord.client.ui.v2.components.Toast;
import edu.vku.lancord.client.ui.v2.components.ToastLayer;
import edu.vku.lancord.client.ui.v2.state.AppState;
import edu.vku.lancord.client.udp.UDPHeader;
import edu.vku.lancord.client.udp.UDPStreamReceiver;
import edu.vku.lancord.client.udp.UDPStreamSender;
import javafx.application.Platform;
import javafx.embed.swing.SwingFXUtils;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.net.InetAddress;

/**
 * Engine media của UI v2: gọi DM (thoại/video) và share màn hình trong group/room.
 *
 * <p>Dùng lại toàn bộ hạ tầng UDP + capture của v1 (`client.udp`, `client.media`) nhưng
 * tách khỏi `MainController` để UI v2 gọi được.</p>
 */
public final class MediaEngine {

    private static final MediaEngine INSTANCE = new MediaEngine();

    public static MediaEngine get() {
        return INSTANCE;
    }

    private UDPStreamSender sender;
    private UDPStreamReceiver receiver;
    private AudioPlaybackRenderer playback;
    private WebcamCaptureThread webcam;
    private ScreenCaptureThread screen;
    private AudioCaptureThread audio;

    private String contextType = "";
    private int channelId;
    private int groupId;
    private boolean videoCall;
    private boolean sharingScreen;
    private boolean joined;

    private Stage callStage;
    private ImageView remoteView;
    private Label statusLabel;
    private CallInvite lastInvite;

    private java.util.function.Consumer<CallInvite> incomingCallHandler;
    private Runnable stateHandler;
    private EventSubscription streamStartedSub;
    private EventSubscription streamStoppedSub;

    private MediaEngine() {
    }

    public void bindBackend() {
        if (streamStartedSub != null) {
            return;
        }
        streamStartedSub = BackendProvider.backend().onStreamStarted(this::onStreamStarted);
        streamStoppedSub = BackendProvider.backend().onStreamStopped(this::onStreamStopped);
        BackendProvider.backend().onCallInvite(invite -> {
            lastInvite = invite;
            if (incomingCallHandler != null) {
                incomingCallHandler.accept(invite);
            } else {
                ToastLayer.show(Toast.Kind.INFO, "Incoming call", invite.callerName);
            }
        });
    }

    public void setIncomingCallHandler(java.util.function.Consumer<CallInvite> handler) {
        this.incomingCallHandler = handler;
    }

    public void setStateHandler(Runnable handler) {
        this.stateHandler = handler;
    }

    public boolean isActive() {
        return joined;
    }

    // ─── Gọi DM ────────────────────────────────────────────────────────────────

    public void startDirectCall(int peerUserId, String peerName, boolean video) {
        contextType = "DM";
        channelId = peerUserId;
        groupId = 0;
        videoCall = video;
        BackendProvider.backend().callRequest(peerUserId, video);
        ToastLayer.show(Toast.Kind.INFO, video ? "Video call" : "Voice call", "Calling " + peerName + "…");
    }

    public void acceptCurrentInvite() {
        if (lastInvite == null) {
            return;
        }
        BackendProvider.backend().callAccept(lastInvite.callerId, lastInvite.video);
        contextType = "DM";
        channelId = lastInvite.callerId;
        groupId = 0;
        videoCall = lastInvite.video;
    }

    public void rejectCurrentInvite() {
        if (lastInvite != null) {
            BackendProvider.backend().callReject(lastInvite.callerId);
            lastInvite = null;
        }
    }

    // ─── Share màn hình / room ─────────────────────────────────────────────────

    public void startScreenShare(int channelId, int groupId) {
        this.contextType = "GROUP";
        this.channelId = channelId;
        this.groupId = groupId;
        this.sharingScreen = true;
        this.videoCall = false;
        BackendProvider.backend().startGroupStream(channelId, groupId);
    }

    public void stopScreenShare() {
        sharingScreen = false;
        end();
    }

    public void end() {
        try {
            BackendProvider.backend().stopStreamFull(channelId, groupId,
                    sender == null ? 0 : sender.getSenderId(), contextType);
        } catch (Exception e) {
            System.err.println("[MediaEngine] stop stream: " + e.getMessage());
        }
        closeMedia();
        joined = false;
        if (stateHandler != null) {
            stateHandler.run();
        }
    }

    // ─── Sự kiện từ server ─────────────────────────────────────────────────────

    private void onStreamStarted(StreamInfo info) {
        closeMedia();
        this.channelId = info.channelId;
        this.groupId = info.groupId;
        this.contextType = info.isDirectMessage() ? "DM" : "GROUP";
        this.joined = true;

        int myId = AppState.getInstance().getCurrentUser() == null ? -1
                : AppState.getInstance().getCurrentUser().getId();
        boolean iAmStreamer = info.userId == myId || (info.isDirectMessage() && info.senderId != 0);

        try {
            InetAddress local = ConnectionManager.connection() == null ? null
                    : ConnectionManager.connection().getLocalAddress();
            playback = new AudioPlaybackRenderer();
            sender = new UDPStreamSender(info.multicastIp, info.multicastPort,
                    (byte) info.senderId, local);
            receiver = new UDPStreamReceiver(info.multicastIp, info.multicastPort, this::onMedia, local);
            receiver.start();

            if (iAmStreamer) {
                startCapture();
            }
            showCallStage(info);
        } catch (Exception e) {
            ToastLayer.show(Toast.Kind.ERROR, "Media", "Cannot join stream: " + e.getMessage());
            return;
        }

        ToastLayer.show(Toast.Kind.SUCCESS, contextType.equals("DM") ? "Call" : "Live",
                "Stream connected on " + info.multicastIp);
        if (stateHandler != null) {
            stateHandler.run();
        }
    }

    private void onStreamStopped(StreamInfo info) {
        if (info != null && info.channelId != channelId) {
            return;
        }
        closeMedia();
        joined = false;
        if (stateHandler != null) {
            stateHandler.run();
        }
    }

    private void startCapture() {
        try {
            audio = new AudioCaptureThread(sender);
            audio.start();
        } catch (Exception e) {
            System.err.println("[MediaEngine] mic: " + e.getMessage());
        }
        if (sharingScreen) {
            try {
                screen = new ScreenCaptureThread(sender);
                screen.start();
            } catch (Exception e) {
                ToastLayer.show(Toast.Kind.ERROR, "Screen", "Cannot capture screen: " + e.getMessage());
            }
        } else if (videoCall) {
            try {
                webcam = new WebcamCaptureThread(sender);
                webcam.start();
            } catch (Exception e) {
                System.err.println("[MediaEngine] webcam: " + e.getMessage());
            }
        }
    }

    private void onMedia(byte senderId, byte mediaType, byte[] data) {
        if (mediaType == UDPHeader.MEDIA_AUDIO) {
            if (playback != null) {
                playback.enqueue(data);
            }
            return;
        }
        if (mediaType != UDPHeader.MEDIA_WEBCAM && mediaType != UDPHeader.MEDIA_SCREEN) {
            return;
        }
        try {
            BufferedImage buffered = ImageIO.read(new ByteArrayInputStream(data));
            if (buffered == null) {
                return;
            }
            Image image = SwingFXUtils.toFXImage(buffered, null);
            Platform.runLater(() -> {
                if (remoteView != null) {
                    remoteView.setImage(image);
                }
            });
        } catch (Exception e) {
            System.err.println("[MediaEngine] decode frame: " + e.getMessage());
        }
    }

    private void closeMedia() {
        if (webcam != null) {
            webcam.stopCapture();
            webcam = null;
        }
        if (screen != null) {
            screen.stopCapture();
            screen = null;
        }
        if (audio != null) {
            audio.stopCapture();
            audio = null;
        }
        if (receiver != null) {
            receiver.stop();
            receiver = null;
        }
        if (sender != null) {
            sender.close();
            sender = null;
        }
        playback = null;
        hideCallStage();
    }

    // ─── Cửa sổ gọi tối giản (không phụ thuộc FXML overlay) ────────────────────

    private void showCallStage(StreamInfo info) {
        if (callStage != null) {
            return;
        }
        remoteView = new ImageView();
        remoteView.setFitWidth(640);
        remoteView.setFitHeight(360);
        remoteView.setPreserveRatio(true);

        StackPane videoBox = new StackPane(remoteView);
        videoBox.setStyle("-fx-background-color: #0F172A;");
        videoBox.setMinSize(640, 360);

        statusLabel = new Label(contextType.equals("DM") ? "In call" : "Live stream");
        statusLabel.setTextFill(Color.WHITE);

        Button endBtn = new Button("End");
        endBtn.setStyle("-fx-background-color: #F5325B; -fx-text-fill: white; -fx-font-weight: 700;");
        endBtn.setOnAction(e -> end());

        Button micBtn = new Button();
        micBtn.setGraphic(Icon.of("mic", 18.0, Color.WHITE));
        micBtn.setOnAction(e -> ToastLayer.show(Toast.Kind.INFO, "Mic", "Toggle mic is handled by capture thread"));

        HBox controls = new HBox(12, statusLabel, micBtn, endBtn);
        controls.setAlignment(Pos.CENTER);
        controls.setStyle("-fx-padding: 10;");

        VBox root = new VBox(videoBox, controls);
        root.setStyle("-fx-background-color: #0B1220;");

        Scene scene = new Scene(root, 700, 450);
        callStage = new Stage();
        callStage.setTitle(contextType.equals("DM") ? "LANCord call" : "LANCord live");
        callStage.setScene(scene);
        callStage.setOnCloseRequest(e -> end());
        callStage.show();
    }

    private void hideCallStage() {
        if (callStage != null) {
            Stage stage = callStage;
            callStage = null;
            remoteView = null;
            statusLabel = null;
            Platform.runLater(stage::close);
        }
    }
}
