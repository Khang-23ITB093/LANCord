package edu.vku.lancord.client.ui.v2.pages.chat;

import edu.vku.lancord.client.ui.v2.api.EventSubscription;
import edu.vku.lancord.client.ui.v2.app.BackendProvider;
import edu.vku.lancord.client.ui.v2.app.FileStore;
import edu.vku.lancord.client.ui.v2.components.ChatAudioCard;
import edu.vku.lancord.client.ui.v2.components.ChatBubble;
import edu.vku.lancord.client.ui.v2.components.ChatFileCard;
import edu.vku.lancord.client.ui.v2.components.ChatImageCard;
import edu.vku.lancord.client.ui.v2.components.DaySeparator;
import edu.vku.lancord.client.ui.v2.components.MessageComposer;
import edu.vku.lancord.client.ui.v2.components.Toast;
import edu.vku.lancord.client.ui.v2.components.ToastLayer;
import edu.vku.lancord.client.ui.v2.router.Disposable;
import edu.vku.lancord.client.ui.v2.state.AppState;
import edu.vku.lancord.common.model.ChatMessage;
import edu.vku.lancord.common.model.FileMetadata;
import javafx.application.Platform;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.VBox;

import java.io.File;
import java.nio.file.Path;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Nối một thread chat (DM hoặc kênh group/room) với {@code ChatApi}: tải lịch sử,
 * đăng ký nhận tin đẩy, gửi tin, đánh dấu đã đọc và huỷ đăng ký khi rời màn.
 *
 * <p>Một chỗ duy nhất để tránh lặp code giữa DM/group/room và tránh rò rỉ listener.</p>
 */
public final class ChatThreadBinder implements Disposable {

    private static final int HISTORY_LIMIT = 50;
    private static final SimpleDateFormat DAY_FMT = new SimpleDateFormat("dd/MM/yyyy");
    private static final SimpleDateFormat TODAY_FMT = new SimpleDateFormat("HH:mm");

    private final String contextType;
    private final int contextId;
    private final VBox threadBox;
    private final ScrollPane scrollPane;
    private final MessageComposer composer;

    private final List<EventSubscription> subscriptions = new ArrayList<>();
    private final List<ChatBubble> outgoingBubbles = new ArrayList<>();

    private int myUserId = -1;
    private int lastMessageId;
    private String lastRenderedDay;
    private int lastSenderId = -1;
    private boolean showSenderNames = true;

    public ChatThreadBinder(String contextType, int contextId,
                            VBox threadBox, ScrollPane scrollPane, MessageComposer composer) {
        this.contextType = contextType;
        this.contextId = contextId;
        this.threadBox = threadBox;
        this.scrollPane = scrollPane;
        this.composer = composer;
        if (AppState.getInstance().getCurrentUser() != null) {
            this.myUserId = AppState.getInstance().getCurrentUser().getId();
        }
    }

    /** Kênh DM không cần hiện tên người gửi trong bubble. */
    public ChatThreadBinder setShowSenderNames(boolean show) {
        this.showSenderNames = show;
        return this;
    }

    public void bind() {
        composer.setOnSend(this::sendText);
        composer.setOnSendSticker(this::sendSticker);

        subscriptions.add(BackendProvider.chat().onMessage(this::onIncomingMessage));
        subscriptions.add(BackendProvider.file().onFileReceived(this::onFileReceived));
        if ("DM".equalsIgnoreCase(contextType)) {
            subscriptions.add(BackendProvider.chat().onReadReceipt(receipt -> {
                if (receipt == null) {
                    return;
                }
                for (ChatBubble bubble : outgoingBubbles) {
                    bubble.setSeen(true);
                }
            }));
        }
        loadHistory();
    }

    private void loadHistory() {
        threadBox.getChildren().clear();
        outgoingBubbles.clear();
        lastRenderedDay = null;
        lastSenderId = -1;

        BackendProvider.chat().loadHistory(contextType, contextId, HISTORY_LIMIT, messages -> {
            for (ChatMessage message : messages) {
                append(message);
            }
            if (!messages.isEmpty()) {
                ChatMessage last = messages.get(messages.size() - 1);
                lastMessageId = Math.max(lastMessageId, last.getId());
                markRead();
            }
            loadExistingFiles();
            scrollToBottom();
        });
    }

    private void loadExistingFiles() {
        BackendProvider.file().listFiles(contextType, contextId, files -> {
            for (FileMetadata meta : files) {
                appendFileCard(meta, null);
            }
            scrollToBottom();
        });
    }

    private void onFileReceived(FileMetadata meta) {
        if (meta == null) {
            return;
        }
        boolean sameDm = "DM".equalsIgnoreCase(contextType) && "DM".equalsIgnoreCase(meta.getContextType())
                && (meta.getContextId() == contextId || meta.getUploaderId() == contextId);
        boolean sameChannel = "GROUP".equalsIgnoreCase(contextType) && "GROUP".equalsIgnoreCase(meta.getContextType())
                && meta.getContextId() == contextId;
        if (sameDm || sameChannel) {
            appendFileCard(meta, null);
            scrollToBottom();
        }
    }

    /**
     * Gửi file/ảnh/audio vào hội thoại đang mở. Hiển thị card trong thread cho cả 2 phía:
     * người gửi có card ngay khi upload xong, người nhận nhận qua {@code FILE_UPLOAD_NOTIFY}.
     */
    public void attach(File file) {
        if (file == null) {
            return;
        }
        BackendProvider.file().upload(file, contextType, contextId,
                meta -> {
                    appendFileCard(meta, file);
                    scrollToBottom();
                    ToastLayer.show(Toast.Kind.SUCCESS, "Sent", file.getName());
                },
                error -> ToastLayer.show(Toast.Kind.ERROR, "Send file", error));
    }

    private void appendFileCard(FileMetadata meta, File localFile) {
        if (meta == null) {
            return;
        }
        int myId = AppState.getInstance().getCurrentUser() == null ? -1
                : AppState.getInstance().getCurrentUser().getId();
        boolean outgoing = meta.getUploaderId() == myId;

        ChatMessage synthetic = new ChatMessage(
                -Math.abs(meta.getId()), meta.getUploaderId(),
                contextType, contextId, "");
        synthetic.setKind("FILE");
        synthetic.setSenderId(meta.getUploaderId());
        synthetic.setSenderName(meta.getUploaderName());
        synthetic.setCreatedAt(meta.getCreatedAt() != null ? meta.getCreatedAt()
                : new Timestamp(System.currentTimeMillis()));

        ChatBubble bubble = new ChatBubble();
        bubble.setMessage(synthetic, outgoing, false, false);

        String name = meta.getOriginalName() == null ? "file" : meta.getOriginalName();
        String lower = name.toLowerCase();
        boolean image = lower.matches(".*\\.(png|jpe?g|gif|bmp|webp)$");
        boolean audio = lower.matches(".*\\.(wav|mp3|m4a|aac|ogg|flac)$");

        if (image && localFile != null && localFile.exists()) {
            ChatImageCard card = new ChatImageCard();
            card.setImage(localFile.toURI().toString(), name);
            bubble.setCustomContent(card);
        } else if (audio) {
            ChatAudioCard card = new ChatAudioCard();
            card.setAudioInfo(formatSize(meta.getFileSize()), 1.0);
            bubble.setCustomContent(card);
        } else {
            ChatFileCard card = new ChatFileCard();
            card.setFileInfo(name, formatSize(meta.getFileSize()),
                    () -> downloadToDisk(meta));
            bubble.setCustomContent(card);
        }

        threadBox.getChildren().add(bubble);
        lastSenderId = meta.getUploaderId();
    }

    private void downloadToDisk(FileMetadata meta) {
        BackendProvider.file().download(meta,
                path -> ToastLayer.show(Toast.Kind.SUCCESS, "Downloaded",
                        path == null ? "" : path.getFileName().toString()),
                error -> ToastLayer.show(Toast.Kind.ERROR, "Download", error));
    }

    private String formatSize(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        if (bytes < 1024 * 1024) {
            return String.format("%.1f KB", bytes / 1024.0);
        }
        return String.format("%.1f MB", bytes / (1024.0 * 1024));
    }

    private void onIncomingMessage(ChatMessage message) {
        if (!belongsToThisThread(message)) {
            return;
        }
        append(message);
        lastMessageId = Math.max(lastMessageId, message.getId());
        markRead();
        scrollToBottom();
    }

    private boolean belongsToThisThread(ChatMessage message) {
        if (message == null || message.getType() == null) {
            return false;
        }
        if (!message.getType().equalsIgnoreCase(contextType)) {
            return false;
        }
        if ("DM".equalsIgnoreCase(contextType)) {
            boolean fromPeer = message.getSenderId() == contextId;
            boolean toPeer = message.getSenderId() == myUserId && message.getReceiverId() == contextId;
            return fromPeer || toPeer;
        }
        return message.getReceiverId() == contextId;
    }

    private void append(ChatMessage message) {
        boolean outgoing = message.getSenderId() == myUserId;

        String day = message.getCreatedAt() != null ? DAY_FMT.format(message.getCreatedAt()) : "";
        if (!day.equals(lastRenderedDay)) {
            DaySeparator separator = new DaySeparator();
            separator.setText(dayLabel(message.getCreatedAt()));
            threadBox.getChildren().add(separator);
            lastRenderedDay = day;
            lastSenderId = -1;
        }

        boolean sameSenderRun = message.getSenderId() == lastSenderId;
        boolean showAvatar = !outgoing && !sameSenderRun;
        boolean showName = !outgoing && showSenderNames && !sameSenderRun;

        ChatBubble bubble = new ChatBubble();
        bubble.setMessage(message, outgoing, showAvatar, showName);
        threadBox.getChildren().add(bubble);

        if (outgoing) {
            outgoingBubbles.add(bubble);
        }
        lastSenderId = message.getSenderId();
    }

    private String dayLabel(Date createdAt) {
        if (createdAt == null) {
            return "";
        }
        String day = DAY_FMT.format(createdAt);
        if (day.equals(DAY_FMT.format(new Date()))) {
            return "Today";
        }
        return day + " · " + TODAY_FMT.format(createdAt);
    }

    private void sendText(String text) {
        if (text == null || text.isBlank()) {
            return;
        }
        BackendProvider.chat().sendText(contextType, contextId, text.trim(), sent -> {
            /* Tin của mình sẽ về qua NEW_MESSAGE_NOTIFY và được append ở onIncomingMessage. */
        });
    }

    private void sendSticker(String stickerId) {
        if (stickerId == null || stickerId.isBlank()) {
            return;
        }
        BackendProvider.chat().sendSticker(contextType, contextId, stickerId, sent -> {
        });
    }

    private void markRead() {
        if (lastMessageId > 0) {
            BackendProvider.chat().markRead(contextType, contextId, lastMessageId);
        }
    }

    private void scrollToBottom() {
        // Phải chờ layout xong (2 nhịp) thì scrollPane mới có chiều cao mới và vvalue=1 mới
        // tới đáy thật — trước đây gọi 1 lần ngay sau khi thêm node nên tin mới nằm ngoài khung.
        Platform.runLater(() -> {
            threadBox.applyCss();
            threadBox.layout();
            scrollPane.layout();
            scrollPane.setVvalue(1.0);
            Platform.runLater(() -> scrollPane.setVvalue(1.0));
        });
    }

    @Override
    public void onDispose() {
        for (EventSubscription subscription : subscriptions) {
            try {
                subscription.close();
            } catch (Exception e) {
                System.err.println("[ChatThreadBinder] Không huỷ được subscription: " + e.getMessage());
            }
        }
        subscriptions.clear();
        composer.closeDrawer();
    }
}
