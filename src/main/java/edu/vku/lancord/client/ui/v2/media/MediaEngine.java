package edu.vku.lancord.client.ui.v2.media;

import edu.vku.lancord.client.media.AudioCaptureThread;
import edu.vku.lancord.client.media.AudioPlaybackRenderer;
import edu.vku.lancord.client.media.ScreenCaptureThread;
import edu.vku.lancord.client.media.WebcamCaptureThread;
import edu.vku.lancord.client.udp.UDPHeader;
import edu.vku.lancord.client.udp.UDPStreamReceiver;
import edu.vku.lancord.client.udp.UDPStreamSender;
import edu.vku.lancord.client.ui.v2.api.CallInvite;
import edu.vku.lancord.client.ui.v2.api.EventSubscription;
import edu.vku.lancord.client.ui.v2.api.StreamInfo;
import edu.vku.lancord.client.ui.v2.app.BackendProvider;
import edu.vku.lancord.client.ui.v2.app.ConnectionManager;
import edu.vku.lancord.client.ui.v2.components.ChatCallCard;
import edu.vku.lancord.client.ui.v2.components.Icon;
import edu.vku.lancord.client.ui.v2.components.Toast;
import edu.vku.lancord.client.ui.v2.components.ToastLayer;
import edu.vku.lancord.client.ui.v2.router.Route;
import edu.vku.lancord.client.ui.v2.router.ViewRouter;
import edu.vku.lancord.client.ui.v2.state.AppState;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * Engine media của UI v2: gọi DM (thoại/video) và share màn hình/camera trong group/room.
 *
 * <p>Dùng lại toàn bộ hạ tầng UDP + capture của v1 ({@code client.udp}, {@code client.media})
 * nhưng điều phối hiển thị qua overlay của {@code AppShellController}.</p>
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
    private int peerUserId;
    private String peerName = "";
    private boolean videoCall;
    private boolean sharingScreen;
    private boolean micMuted;
    private boolean camEnabled;
    private boolean calling;
    private boolean joined;
    private long callStartTimeMs;

    private Stage callStage;
    private ImageView remoteView;
    private Label statusLabel;
    private CallInvite lastInvite;

    private Consumer<CallInvite> incomingCallHandler;
    private Runnable showCallWindowHandler;
    private Runnable hideCallWindowHandler;
    private Consumer<Image> remoteFrameListener;
    private Consumer<Image> localFrameListener;
    private java.util.function.BiConsumer<Byte, Image> roomFrameListener;
    private Runnable callStateChangedListener;
    private Runnable stateHandler;

    private String roomMulticastIp;
    private int roomChannelId;
    private byte roomSenderId;
    private String roomMediaKey;
    private List<String> roomPeerIps = List.of();
    private ScheduledExecutorService transportMonitor;
    private volatile long mediaStartedAtMs;

    private final ExecutorService videoDecoder = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "Media-Video-Decode");
        t.setDaemon(true);
        return t;
    });
    private final ConcurrentHashMap<Byte, byte[]> pendingVideoFrames = new ConcurrentHashMap<>();
    private final AtomicBoolean decodeRunning = new AtomicBoolean(false);

    private EventSubscription streamStartedSub;
    private EventSubscription streamStoppedSub;
    private EventSubscription callInviteSub;
    private EventSubscription callRejectedSub;

    private MediaEngine() {
    }

    public void bindBackend() {
        if (streamStartedSub != null) {
            return;
        }
        streamStartedSub = BackendProvider.backend().onStreamStarted(this::onStreamStarted);
        streamStoppedSub = BackendProvider.backend().onStreamStopped(this::onStreamStopped);
        callInviteSub = BackendProvider.backend().onCallInvite(invite -> {
            lastInvite = invite;
            if (incomingCallHandler != null) {
                incomingCallHandler.accept(invite);
            } else {
                ToastLayer.show(Toast.Kind.INFO, "Incoming call", invite.callerName);
            }
        });
        callRejectedSub = BackendProvider.backend().onCallRejected(this::onCallRejected);
    }

    public void setIncomingCallHandler(Consumer<CallInvite> handler) {
        this.incomingCallHandler = handler;
    }

    public void setShowCallWindowHandler(Runnable handler) {
        this.showCallWindowHandler = handler;
    }

    public void setHideCallWindowHandler(Runnable handler) {
        this.hideCallWindowHandler = handler;
    }

    public void setStateHandler(Runnable handler) {
        this.stateHandler = handler;
    }

    public void setRemoteFrameListener(Consumer<Image> listener) {
        this.remoteFrameListener = listener;
    }

    public void setLocalFrameListener(Consumer<Image> listener) {
        this.localFrameListener = listener;
    }

    public void setCallStateChangedListener(Runnable listener) {
        this.callStateChangedListener = listener;
    }

    public void setRoomFrameListener(java.util.function.BiConsumer<Byte, Image> listener) {
        this.roomFrameListener = listener;
    }

    public void setRoomTransport(int channelId, String multicastIp, int senderId) {
        setRoomTransport(channelId, multicastIp, senderId, null, List.of());
    }

    public void setRoomTransport(int channelId, String multicastIp, int senderId, List<String> peerIps) {
        setRoomTransport(channelId, multicastIp, senderId, null, peerIps);
    }

    public void setRoomTransport(int channelId, String multicastIp, int senderId, String mediaKey, List<String> peerIps) {
        this.roomChannelId = channelId;
        this.roomMulticastIp = multicastIp;
        if (mediaKey != null && !mediaKey.isBlank()) {
            this.roomMediaKey = mediaKey;
        }
        if (senderId > 0) {
            this.roomSenderId = (byte) senderId;
        }
        if (peerIps != null) {
            this.roomPeerIps = List.copyOf(peerIps);
            if (joined && "GROUP".equals(contextType) && this.channelId == channelId && sender != null) {
                boolean hadPeers = sender.hasUnicastPeers();
                sender.setUnicastPeers(this.roomPeerIps);
                if (!hadPeers && sender.hasUnicastPeers()) {
                    mediaStartedAtMs = System.currentTimeMillis();
                }
            }
        }
    }

    public void updateRoomPeerIps(int channelId, List<String> peerIps) {
        if (peerIps == null) {
            return;
        }
        if (this.roomChannelId == channelId || ("GROUP".equals(contextType) && this.channelId == channelId)) {
            this.roomPeerIps = List.copyOf(peerIps);
            if (joined && "GROUP".equals(contextType) && this.channelId == channelId && sender != null) {
                boolean hadPeers = sender.hasUnicastPeers();
                sender.setUnicastPeers(this.roomPeerIps);
                if (!hadPeers && sender.hasUnicastPeers()) {
                    mediaStartedAtMs = System.currentTimeMillis();
                }
            }
        }
    }

    public byte getMyRoomSenderId() {
        return roomSenderId;
    }

    /** Chuẩn bị trạng thái sạch khi mở 1 room mới trước lúc ROOM_JOIN phản hồi. */
    public void prepareRoomSession(int channelId, int groupId, String roomName) {
        if (joined && "GROUP".equals(contextType) && this.channelId == channelId) {
            return;
        }
        stopMediaResourcesOnly();
        this.contextType = "GROUP";
        this.channelId = channelId;
        this.groupId = groupId;
        this.peerUserId = 0;
        this.peerName = roomName != null ? roomName : "Room";
        this.joined = false;
        this.calling = false;
        this.micMuted = true;
        this.camEnabled = false;
        this.sharingScreen = false;
        this.roomChannelId = 0;
        this.roomMulticastIp = null;
        this.roomSenderId = 0;
        this.roomMediaKey = null;
        this.roomPeerIps = List.of();
    }

    public void ensureRoomMediaJoined(int channelId, int groupId, String roomName) {
        if (joined && "GROUP".equals(contextType) && this.channelId == channelId) {
            return;
        }
        if (roomChannelId != channelId || roomMulticastIp == null || roomMulticastIp.isBlank() || roomSenderId == 0) {
            return;
        }
        boolean wantMic = "GROUP".equals(contextType) && this.channelId == channelId && !this.micMuted;
        boolean wantCam = "GROUP".equals(contextType) && this.channelId == channelId && this.camEnabled;
        boolean wantShare = "GROUP".equals(contextType) && this.channelId == channelId && this.sharingScreen;

        stopMediaResourcesOnly();
        this.contextType = "GROUP";
        this.channelId = channelId;
        this.groupId = groupId;
        this.peerUserId = 0;
        this.peerName = roomName != null ? roomName : "Room";
        this.joined = true;
        this.calling = false;
        this.micMuted = !wantMic;
        this.camEnabled = false;
        this.sharingScreen = false;
        this.callStartTimeMs = System.currentTimeMillis();

        try {
            InetAddress local = ConnectionManager.connection() == null ? null
                    : ConnectionManager.connection().getLocalAddress();
            try {
                playback = new AudioPlaybackRenderer();
            } catch (Exception audioEx) {
                System.err.println("[MediaEngine] Room audio playback unavailable: " + audioEx.getMessage());
                playback = null;
            }
            sender = new UDPStreamSender(roomMulticastIp, 9999, roomSenderId, local, roomMediaKey);
            receiver = new UDPStreamReceiver(roomMulticastIp, 9999, this::onMedia, local, roomMediaKey);
            configureTransportAndMonitor(sender, receiver, roomPeerIps);
            receiver.start();
            if (wantMic) {
                startAudioCapture();
            }
            if (wantShare) {
                startScreenCapture();
            } else if (wantCam) {
                startWebcamCapture();
            }
        } catch (Exception e) {
            this.joined = false;
            stopMediaResourcesOnly();
            ToastLayer.show(Toast.Kind.ERROR, "Room Media", "Cannot join room media: " + e.getMessage());
        }
    }

    /** Rời media của Voice Lounge cục bộ mà không phát STREAM_STOP làm tắt cuộc họp người khác. */
    public void leaveRoomMediaOnly() {
        stopMediaResourcesOnly();
        this.joined = false;
        this.calling = false;
        this.camEnabled = false;
        this.sharingScreen = false;
        this.micMuted = true;
        this.callStartTimeMs = 0L;
        this.roomChannelId = 0;
        this.roomMulticastIp = null;
        this.roomSenderId = 0;
        this.roomMediaKey = null;
        this.roomPeerIps = List.of();
        notifyStateHandlers();
    }

    public boolean isActive() {
        return joined;
    }

    public boolean isInCallOrCalling() {
        return joined || calling;
    }

    public String getPeerName() {
        if (peerName != null && !peerName.isBlank()) {
            return peerName;
        }
        var selected = AppState.getInstance().getSelectedConversation();
        if (selected != null && selected.getTitle() != null && !selected.getTitle().isBlank()) {
            return selected.getTitle();
        }
        return contextType.equals("DM") ? "Peer #" + peerUserId : "Live Stream";
    }

    public int getPeerUserId() {
        return peerUserId;
    }

    public boolean isVideoCall() {
        return videoCall;
    }

    public boolean isMicMuted() {
        return micMuted;
    }

    public boolean isCamEnabled() {
        return camEnabled;
    }

    public boolean isSharingScreen() {
        return sharingScreen;
    }

    public long getCallStartTimeMs() {
        return callStartTimeMs;
    }

    public void toggleMic() {
        micMuted = !micMuted;
        if (audio != null) {
            audio.setMuted(micMuted);
        } else if (sender != null && !micMuted) {
            startAudioCapture();
        }
    }

    public void toggleCam() {
        if (sender == null) {
            camEnabled = !camEnabled;
            videoCall = camEnabled;
            return;
        }
        if (camEnabled) {
            stopWebcamCapture();
            camEnabled = false;
        } else {
            if (sharingScreen) {
                stopScreenCapture();
                sharingScreen = false;
            }
            startWebcamCapture();
        }
    }

    public void toggleScreenShare() {
        if (sender == null) {
            sharingScreen = !sharingScreen;
            return;
        }
        if (sharingScreen) {
            stopScreenCapture();
            sharingScreen = false;
        } else {
            if (camEnabled) {
                stopWebcamCapture();
                camEnabled = false;
            }
            startScreenCapture();
        }
    }

    // ─── Gọi DM ────────────────────────────────────────────────────────────────

    public void startDirectCall(int peerUserId, String peerName, boolean video) {
        if (joined || calling) {
            ToastLayer.show(Toast.Kind.INFO, "Call", "Already in a call");
            if (showCallWindowHandler != null) {
                showCallWindowHandler.run();
            }
            return;
        }
        this.contextType = "DM";
        this.channelId = AppState.getInstance().getCurrentUser() != null
                ? AppState.getInstance().getCurrentUser().getId() : peerUserId;
        this.groupId = 0;
        this.peerUserId = peerUserId;
        this.peerName = peerName;
        this.videoCall = video;
        this.camEnabled = video;
        this.micMuted = false;
        this.sharingScreen = false;
        this.calling = true;
        this.joined = false;
        this.callStartTimeMs = 0L;

        BackendProvider.backend().callRequest(peerUserId, video);
        openCallUI(null);
    }

    public void acceptCurrentInvite() {
        if (lastInvite == null) {
            return;
        }
        CallInvite invite = lastInvite;
        this.contextType = "DM";
        this.channelId = invite.callerId;
        this.groupId = 0;
        this.peerUserId = invite.callerId;
        this.peerName = invite.callerName;
        this.videoCall = invite.video;
        this.camEnabled = invite.video;
        this.micMuted = false;
        this.sharingScreen = false;
        this.calling = true;
        BackendProvider.backend().callAccept(invite.callerId, invite.video);
    }

    public void rejectCurrentInvite() {
        if (lastInvite != null) {
            BackendProvider.backend().callReject(lastInvite.callerId);
            lastInvite = null;
        }
    }

    public void rejectInvite(CallInvite invite) {
        if (invite != null) {
            BackendProvider.backend().callReject(invite.callerId);
        }
    }

    // ─── Share màn hình / room ─────────────────────────────────────────────────

    public void startScreenShare(int channelId, int groupId) {
        this.contextType = "GROUP";
        this.channelId = channelId;
        this.groupId = groupId;
        this.peerUserId = 0;
        this.sharingScreen = true;
        this.videoCall = false;
        BackendProvider.backend().startGroupStream(channelId, groupId);
    }

    public void stopScreenShare() {
        sharingScreen = false;
        end();
    }

    public void end() {
        int mySenderId = sender == null ? 0 : sender.getSenderId();
        boolean wasJoined = joined;
        boolean wasCalling = calling;
        String ctx = contextType;
        int chId = channelId;
        int targetGroupOrPeer = "DM".equals(ctx) ? peerUserId : groupId;
        boolean wasVideo = videoCall || sharingScreen;
        long durationSec = callStartTimeMs > 0 ? Math.max(0, (System.currentTimeMillis() - callStartTimeMs) / 1000) : 0;

        stopMediaResourcesOnly();
        calling = false;
        joined = false;
        camEnabled = false;
        sharingScreen = false;
        callStartTimeMs = 0L;

        if (BackendProvider.isReady()) {
            try {
                if (wasJoined) {
                    BackendProvider.backend().stopStreamFull(chId, targetGroupOrPeer, mySenderId, ctx);
                    if ("DM".equals(ctx) && peerUserId > 0) {
                        BackendProvider.chat().sendText("DM", peerUserId,
                                ChatCallCard.encode(wasVideo, "ENDED", durationSec), null);
                    }
                } else if (wasCalling && "DM".equals(ctx) && peerUserId > 0) {
                    BackendProvider.backend().callReject(peerUserId);
                    BackendProvider.chat().sendText("DM", peerUserId,
                            ChatCallCard.encode(wasVideo, "CANCELLED", 0), null);
                }
            } catch (Exception e) {
                System.err.println("[MediaEngine] stop stream: " + e.getMessage());
            }
        }
        hideCallUI();
        notifyStateHandlers();
    }

    // ─── Sự kiện từ server ─────────────────────────────────────────────────────

    private void onCallRejected(String receiverName) {
        if (!calling || joined) {
            return;
        }
        boolean wasVideo = videoCall;
        int targetPeer = peerUserId;
        calling = false;
        stopMediaResourcesOnly();
        hideCallUI();
        if ("DM".equals(contextType) && targetPeer > 0 && BackendProvider.isReady()) {
            BackendProvider.chat().sendText("DM", targetPeer,
                    ChatCallCard.encode(wasVideo, "MISSED", 0), null);
        }
        ToastLayer.show(Toast.Kind.INFO, "Call Declined", receiverName + " declined your call");
        notifyStateHandlers();
    }

    private void onStreamStarted(StreamInfo info) {
        stopMediaResourcesOnly();
        this.channelId = info.channelId;
        this.groupId = info.groupId;
        this.contextType = info.isDirectMessage() ? "DM" : "GROUP";
        if (info.isDirectMessage() && info.otherUserId > 0) {
            this.peerUserId = info.otherUserId;
        }
        this.calling = false;
        this.joined = true;
        this.callStartTimeMs = System.currentTimeMillis();

        int myId = AppState.getInstance().getCurrentUser() == null ? -1
                : AppState.getInstance().getCurrentUser().getId();
        boolean iAmStreamer = info.userId == myId || (info.isDirectMessage() && info.senderId != 0);

        try {
            InetAddress local = ConnectionManager.connection() == null ? null
                    : ConnectionManager.connection().getLocalAddress();
            try {
                playback = new AudioPlaybackRenderer();
            } catch (Exception audioEx) {
                System.err.println("[MediaEngine] Audio playback unavailable: " + audioEx.getMessage());
                playback = null;
            }
            sender = new UDPStreamSender(info.multicastIp, info.multicastPort,
                    (byte) info.senderId, local, info.mediaKey);
            receiver = new UDPStreamReceiver(info.multicastIp, info.multicastPort, this::onMedia, local, info.mediaKey);
            List<String> peers = (info.peerIp == null || info.peerIp.isBlank()) ? List.of() : List.of(info.peerIp);
            configureTransportAndMonitor(sender, receiver, peers);
            receiver.start();

            if (iAmStreamer) {
                startCapture();
            }
            openCallUI(info);
        } catch (Exception e) {
            this.joined = false;
            this.callStartTimeMs = 0L;
            stopMediaResourcesOnly();
            ToastLayer.show(Toast.Kind.ERROR, "Media", "Cannot join stream: " + e.getMessage());
            return;
        }

        ToastLayer.show(Toast.Kind.SUCCESS, contextType.equals("DM") ? "Call" : "Live",
                "Stream connected on " + info.multicastIp);
        notifyStateHandlers();
    }

    private void onStreamStopped(StreamInfo info) {
        if (info != null && channelId != 0 && info.channelId != channelId) {
            return;
        }
        stopMediaResourcesOnly();
        calling = false;
        joined = false;
        camEnabled = false;
        sharingScreen = false;
        callStartTimeMs = 0L;
        hideCallUI();
        ToastLayer.show(Toast.Kind.INFO, "Call Ended", "The other party ended the call");
        notifyStateHandlers();
    }

    private void startCapture() {
        startAudioCapture();
        if (sharingScreen) {
            startScreenCapture();
        } else if (videoCall) {
            startWebcamCapture();
        }
    }

    private void startAudioCapture() {
        if (sender == null || audio != null) {
            return;
        }
        try {
            audio = new AudioCaptureThread(sender);
            audio.setMuted(micMuted);
            audio.start();
        } catch (Exception e) {
            System.err.println("[MediaEngine] mic: " + e.getMessage());
        }
    }

    private void startWebcamCapture() {
        if (sender == null || webcam != null) {
            return;
        }
        webcam = new WebcamCaptureThread(sender);
        webcam.setLocalFrameListener(this::dispatchLocalFrame);
        webcam.setErrorListener(err -> Platform.runLater(() -> {
            camEnabled = false;
            webcam = null;
            if (callStateChangedListener != null) {
                callStateChangedListener.run();
            }
            ToastLayer.show(Toast.Kind.INFO, "Camera", err);
        }));
        webcam.start();
        camEnabled = true;
    }

    private void stopWebcamCapture() {
        if (webcam != null) {
            webcam.stopCapture();
            webcam = null;
        }
    }

    private void startScreenCapture() {
        if (sender == null || screen != null) {
            return;
        }
        try {
            screen = new ScreenCaptureThread(sender);
            screen.setLocalFrameListener(this::dispatchLocalFrame);
            screen.start();
            sharingScreen = true;
        } catch (Exception e) {
            sharingScreen = false;
            ToastLayer.show(Toast.Kind.ERROR, "Screen", "Cannot capture screen: " + e.getMessage());
        }
    }

    private void stopScreenCapture() {
        if (screen != null) {
            screen.stopCapture();
            screen = null;
        }
    }

    private void dispatchLocalFrame(BufferedImage buffered) {
        if (buffered == null || localFrameListener == null) {
            return;
        }
        Image image = SwingFXUtils.toFXImage(buffered, null);
        Platform.runLater(() -> {
            if (localFrameListener != null) {
                localFrameListener.accept(image);
            }
        });
    }

    private void onMedia(byte senderId, byte mediaType, byte[] data) {
        // Lọc gói tự phản hồi (self-echo) từ multicast socket của chính mình
        if (sender != null && sender.getSenderId() != 0 && senderId == sender.getSenderId()) {
            return;
        }
        if (mediaType == UDPHeader.MEDIA_AUDIO) {
            if (playback != null) {
                playback.enqueue(data);
            }
            return;
        }
        if (mediaType != UDPHeader.MEDIA_WEBCAM && mediaType != UDPHeader.MEDIA_SCREEN) {
            return;
        }
        pendingVideoFrames.put(senderId, data);
        scheduleVideoDecode();
    }

    private void scheduleVideoDecode() {
        if (decodeRunning.compareAndSet(false, true)) {
            videoDecoder.execute(this::drainPendingVideoFrames);
        }
    }

    private void drainPendingVideoFrames() {
        try {
            while (joined && !pendingVideoFrames.isEmpty()) {
                for (Byte sid : new ArrayList<>(pendingVideoFrames.keySet())) {
                    byte[] frameData = pendingVideoFrames.remove(sid);
                    if (frameData == null || !joined) {
                        continue;
                    }
                    decodeAndDispatchFrame(sid, frameData);
                }
            }
        } finally {
            decodeRunning.set(false);
            if (joined && !pendingVideoFrames.isEmpty()) {
                scheduleVideoDecode();
            }
        }
    }

    private void decodeAndDispatchFrame(byte senderId, byte[] data) {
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
                if (remoteFrameListener != null) {
                    remoteFrameListener.accept(image);
                }
                if (roomFrameListener != null) {
                    roomFrameListener.accept(senderId, image);
                }
            });
        } catch (Exception e) {
            System.err.println("[MediaEngine] decode frame: " + e.getMessage());
        }
    }

    private void configureTransportAndMonitor(UDPStreamSender s, UDPStreamReceiver r, List<String> peerIps) {
        s.setUnicastPeers(peerIps);
        r.setLocalSenderId(s.getSenderId());
        mediaStartedAtMs = System.currentTimeMillis();

        String mode = resolveMediaMode();
        if ("unicast".equals(mode)) {
            if (s.hasUnicastPeers()) {
                s.setUseUnicastFallback(true);
            }
            return;
        }
        if ("multicast".equals(mode)) {
            return;
        }
        stopTransportMonitor();
        transportMonitor = Executors.newSingleThreadScheduledExecutor(task -> {
            Thread t = new Thread(task, "Media-Transport-Monitor");
            t.setDaemon(true);
            return t;
        });
        transportMonitor.scheduleAtFixedRate(() -> {
            if (sender != s || receiver != r || !joined) {
                stopTransportMonitor();
                return;
            }
            if (r.getLastRemotePacketAtMs() > 0L) {
                stopTransportMonitor();
                return;
            }
            if (s.hasUnicastPeers() && !s.isUseUnicastFallback()
                    && (System.currentTimeMillis() - mediaStartedAtMs) >= 1500L) {
                s.setUseUnicastFallback(true);
                System.out.println("[MediaEngine] Multicast silent after 1.5s, switched to P2P UDP unicast fallback");
                stopTransportMonitor();
            }
        }, 750L, 750L, TimeUnit.MILLISECONDS);
    }

    private void stopTransportMonitor() {
        ScheduledExecutorService mon = transportMonitor;
        transportMonitor = null;
        if (mon != null) {
            mon.shutdownNow();
        }
    }

    private static String resolveMediaMode() {
        String prop = System.getProperty("lancord.media.mode");
        if (prop != null && !prop.isBlank()) {
            return prop.trim().toLowerCase(Locale.ROOT);
        }
        String env = System.getenv("LANCORD_MEDIA_MODE");
        if (env != null && !env.isBlank()) {
            return env.trim().toLowerCase(Locale.ROOT);
        }
        return "auto";
    }

    private void stopMediaResourcesOnly() {
        stopTransportMonitor();
        pendingVideoFrames.clear();
        stopWebcamCapture();
        stopScreenCapture();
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
        if (playback != null) {
            playback.close();
            playback = null;
        }
    }

    private void notifyStateHandlers() {
        if (callStateChangedListener != null) {
            Platform.runLater(callStateChangedListener);
        }
        if (stateHandler != null) {
            Platform.runLater(stateHandler);
        }
    }

    private void openCallUI(StreamInfo info) {
        if ("GROUP".equals(contextType)) {
            return;
        }
        if (showCallWindowHandler != null) {
            Platform.runLater(showCallWindowHandler);
            return;
        }
        ViewRouter router = ViewRouter.getMainRouter();
        if (router != null) {
            Platform.runLater(() -> {
                if (router.getCurrentRoute() != Route.CALL_WINDOW) {
                    router.push(Route.CALL_WINDOW, null);
                }
            });
            return;
        }
        showFallbackStage();
    }

    private void hideCallUI() {
        if (hideCallWindowHandler != null) {
            Platform.runLater(hideCallWindowHandler);
        }
        if (callStage != null) {
            Stage stage = callStage;
            callStage = null;
            remoteView = null;
            statusLabel = null;
            Platform.runLater(stage::close);
        }
    }

    private void showFallbackStage() {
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
        micBtn.setOnAction(e -> toggleMic());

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
}
