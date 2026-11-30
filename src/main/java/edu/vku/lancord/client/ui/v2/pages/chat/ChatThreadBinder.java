package edu.vku.lancord.client.ui.v2.pages.chat;

import edu.vku.lancord.client.ui.v2.api.EventSubscription;
import edu.vku.lancord.client.ui.v2.app.BackendProvider;
import edu.vku.lancord.client.ui.v2.app.FileStore;
import edu.vku.lancord.client.ui.v2.components.ChatAudioCard;
import edu.vku.lancord.client.ui.v2.components.ChatBubble;
import edu.vku.lancord.client.ui.v2.components.ChatCallCard;
import edu.vku.lancord.client.ui.v2.components.ChatFileCard;
import edu.vku.lancord.client.ui.v2.components.ChatImageCard;
import edu.vku.lancord.client.ui.v2.components.ChatVideoCard;
import edu.vku.lancord.client.ui.v2.components.DaySeparator;
import edu.vku.lancord.client.ui.v2.components.MessageComposer;
import edu.vku.lancord.client.ui.v2.components.Toast;
import edu.vku.lancord.client.ui.v2.components.ToastLayer;
import edu.vku.lancord.client.ui.v2.components.TypingIndicator;
import edu.vku.lancord.client.ui.v2.media.MediaEngine;
import edu.vku.lancord.client.ui.v2.router.Disposable;
import edu.vku.lancord.client.ui.v2.state.AppState;
import edu.vku.lancord.common.model.ChatMessage;
import edu.vku.lancord.common.model.FileMetadata;
import edu.vku.lancord.common.model.MessageReaction;
import edu.vku.lancord.common.model.ReadReceipt;
import edu.vku.lancord.common.model.TypingStatus;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.VBox;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Nối một thread chat (DM hoặc kênh group/room) với {@code ChatApi}: tải lịch sử,
 * đăng ký nhận tin đẩy, gửi tin, hiển thị ảnh/video/audio/file theo đúng dòng thời gian,
 * đánh dấu đã đọc và huỷ đăng ký khi rời màn.
 */
public final class ChatThreadBinder implements Disposable {

    private static final int HISTORY_LIMIT = 50;
    private static final SimpleDateFormat DAY_FMT = new SimpleDateFormat("dd/MM/yyyy");
    private static final SimpleDateFormat TODAY_FMT = new SimpleDateFormat("HH:mm");

    private static class TimelineEntry {
        final int messageId;
        final long timestampMs;
        final int senderId;
        final boolean outgoing;
        final boolean showName;
        final String senderName;
        final ChatBubble bubble;
        final Date createdAt;

        TimelineEntry(int messageId, long timestampMs, int senderId, boolean outgoing, boolean showName,
                      String senderName, ChatBubble bubble, Date createdAt) {
            this.messageId = messageId;
            this.timestampMs = timestampMs;
            this.senderId = senderId;
            this.outgoing = outgoing;
            this.showName = showName;
            this.senderName = senderName;
            this.bubble = bubble;
            this.createdAt = createdAt;
        }
    }

    private final String contextType;
    private final int contextId;
    private final VBox threadBox;
    private final ScrollPane scrollPane;
    private final MessageComposer composer;

    private final List<EventSubscription> subscriptions = new ArrayList<>();
    private final List<ChatBubble> outgoingBubbles = new ArrayList<>();
    private final List<Disposable> mediaDisposables = new ArrayList<>();
    private final List<TimelineEntry> timeline = new ArrayList<>();
    private final Set<Integer> renderedMessageIds = new HashSet<>();
    private final Set<Integer> renderedFileIds = new HashSet<>();
    private final Map<Integer, ChatBubble> bubblesByMessageId = new HashMap<>();

    private TypingIndicator typingIndicator;
    private int myUserId = -1;
    private int lastMessageId;
    private int peerLastReadId;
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

    public ChatThreadBinder setTypingIndicator(TypingIndicator indicator) {
        this.typingIndicator = indicator;
        return this;
    }

    public void bind() {
        composer.setOnSend(this::sendText);
        composer.setOnSendSticker(this::sendSticker);
        composer.setOnTypingChanged(typing -> BackendProvider.chat().sendTyping(contextType, contextId, typing));

        subscriptions.add(BackendProvider.chat().onMessage(this::onIncomingMessage));
        subscriptions.add(BackendProvider.file().onFileReceived(this::onFileReceived));
        subscriptions.add(BackendProvider.chat().onTyping(this::onTypingStatus));
        subscriptions.add(BackendProvider.chat().onReaction(this::onReactionUpdated));
        subscriptions.add(BackendProvider.chat().onReadReceipt(this::onReadReceipt));
        loadHistory();
    }

    private void loadHistory() {
        threadBox.getChildren().clear();
        outgoingBubbles.clear();
        disposeMediaPlayers();
        timeline.clear();
        renderedMessageIds.clear();
        renderedFileIds.clear();
        bubblesByMessageId.clear();
        peerLastReadId = 0;
        lastRenderedDay = null;
        lastSenderId = -1;

        BackendProvider.chat().loadHistory(contextType, contextId, HISTORY_LIMIT, messages -> {
            for (ChatMessage message : messages) {
                addMessageEntry(message, false);
            }
            if (!messages.isEmpty()) {
                ChatMessage last = messages.get(messages.size() - 1);
                lastMessageId = Math.max(lastMessageId, last.getId());
                markRead();
            }
            rebuildTimelineNodes();
            refreshOutgoingStatusBadges();
            loadExistingFiles();
            scrollToBottom();
        });
    }

    private void loadExistingFiles() {
        BackendProvider.file().listFiles(contextType, contextId, files -> {
            boolean added = false;
            for (FileMetadata meta : files) {
                if (addFileEntry(meta, null, false)) {
                    added = true;
                }
            }
            if (added) {
                rebuildTimelineNodes();
                scrollToBottom();
            }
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
            if (addFileEntry(meta, null, true)) {
                scrollToBottom();
            }
        }
    }

    /**
     * Gửi file/ảnh/audio/video vào hội thoại đang mở.
     * Lưu bản sao vào media cache để hiển thị tức thì không cần tải lại từ server.
     */
    public void attach(File file) {
        if (file == null) {
            return;
        }
        BackendProvider.file().upload(file, contextType, contextId,
                meta -> {
                    cacheUploadedFile(meta, file);
                    if (addFileEntry(meta, file, true)) {
                        scrollToBottom();
                    }
                    ToastLayer.show(Toast.Kind.SUCCESS, "Sent", file.getName());
                },
                error -> ToastLayer.show(Toast.Kind.ERROR, "Send file", error));
    }

    private void cacheUploadedFile(FileMetadata meta, File localFile) {
        if (meta == null || meta.getId() <= 0 || localFile == null || !localFile.exists()) {
            return;
        }
        Thread copier = new Thread(() -> {
            try {
                Path target = FileStore.mediaCachePath(meta.getId(), meta.getOriginalName());
                if (!Files.exists(target)) {
                    Files.copy(localFile.toPath(), target, StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (Exception ignored) {
            }
        }, "cache-upload-" + meta.getId());
        copier.setDaemon(true);
        copier.start();
    }

    private boolean addFileEntry(FileMetadata meta, File localFile, boolean appendLive) {
        if (meta == null) {
            return false;
        }
        if (meta.getId() > 0 && !renderedFileIds.add(meta.getId())) {
            return false;
        }
        boolean outgoing = meta.getUploaderId() == myUserId;
        Date rawDate = meta.getCreatedAt();
        Timestamp createdAt = rawDate instanceof Timestamp ts ? ts
                : new Timestamp(rawDate != null ? rawDate.getTime() : System.currentTimeMillis());

        ChatMessage synthetic = new ChatMessage(
                -Math.abs(meta.getId()), meta.getUploaderId(),
                contextType, contextId, "");
        synthetic.setKind("FILE");
        synthetic.setSenderId(meta.getUploaderId());
        synthetic.setSenderName(meta.getUploaderName());
        synthetic.setSenderDisplayName(meta.getUploaderName());
        synthetic.setCreatedAt(createdAt);

        boolean showAvatar = !outgoing;
        boolean showName = !outgoing && showSenderNames;

        ChatBubble bubble = new ChatBubble();
        bubble.setMessage(synthetic, outgoing, showAvatar, showName);

        String name = meta.getOriginalName() == null ? "file" : meta.getOriginalName();
        String lower = name.toLowerCase();
        boolean image = lower.matches(".*\\.(png|jpe?g|gif|bmp|webp)$");
        boolean video = lower.matches(".*\\.(mp4|avi|mkv|mov|wmv|flv|webm)$");
        boolean audio = lower.matches(".*\\.(wav|mp3|m4a|aac|ogg|flac)$");

        if (image) {
            ChatImageCard card = new ChatImageCard();
            card.setImage(meta, localFile);
            bubble.setCustomContent(card);
        } else if (video) {
            ChatVideoCard card = new ChatVideoCard();
            card.setVideo(meta, localFile, formatSize(meta.getFileSize()));
            bubble.setCustomContent(card);
            mediaDisposables.add(card);
        } else if (audio) {
            ChatAudioCard card = new ChatAudioCard();
            card.setAudio(meta, localFile);
            bubble.setCustomContent(card);
            mediaDisposables.add(card);
        } else {
            ChatFileCard card = new ChatFileCard();
            File existing = localFile != null && localFile.exists()
                    ? localFile
                    : FileStore.findExistingFile(meta.getId(), name);
            card.setFileInfo(name, formatSize(meta.getFileSize()), existing,
                    onSaved -> BackendProvider.file().download(meta,
                            path -> {
                                File saved = path == null ? null : path.toFile();
                                if (onSaved != null) onSaved.accept(saved);
                                ToastLayer.show(Toast.Kind.SUCCESS, "Downloaded",
                                        path == null ? "" : path.getFileName().toString());
                            },
                            error -> {
                                if (onSaved != null) onSaved.accept(null);
                                ToastLayer.show(Toast.Kind.ERROR, "Download", error);
                            }));
            bubble.setCustomContent(card);
        }

        if (outgoing) {
            outgoingBubbles.add(bubble);
        }

        TimelineEntry entry = new TimelineEntry(-Math.abs(meta.getId()), createdAt.getTime(), meta.getUploaderId(),
                outgoing, showName, meta.getUploaderName(), bubble, createdAt);
        timeline.add(entry);

        if (appendLive) {
            appendSingleNode(entry);
            refreshOutgoingStatusBadges();
        }
        return true;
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
        if (typingIndicator != null) {
            typingIndicator.clearUser(message.getSenderId());
        }
        if (addMessageEntry(message, true)) {
            lastMessageId = Math.max(lastMessageId, message.getId());
            markRead();
            refreshOutgoingStatusBadges();
            scrollToBottom();
        }
    }

    private void onTypingStatus(TypingStatus ts) {
        if (ts == null || typingIndicator == null || ts.getUserId() == myUserId) {
            return;
        }
        boolean dmMatch = "DM".equalsIgnoreCase(contextType)
                && "DM".equalsIgnoreCase(ts.getContextType())
                && ts.getUserId() == contextId;
        boolean groupMatch = "GROUP".equalsIgnoreCase(contextType)
                && "GROUP".equalsIgnoreCase(ts.getContextType())
                && ts.getContextId() == contextId;
        if (dmMatch || groupMatch) {
            typingIndicator.setUserTyping(ts.getUserId(), ts.getDisplayName(), ts.isTyping());
        }
    }

    private void onReactionUpdated(int messageId, List<MessageReaction> reactions) {
        ChatBubble bubble = bubblesByMessageId.get(messageId);
        if (bubble != null) {
            bubble.setReactions(reactions, myUserId);
        }
    }

    private void onReadReceipt(ReadReceipt receipt) {
        if (receipt == null) {
            return;
        }
        boolean dmMatch = "DM".equalsIgnoreCase(contextType)
                && !"GROUP".equalsIgnoreCase(receipt.getContextType())
                && receipt.getUserId() == contextId;
        boolean groupMatch = "GROUP".equalsIgnoreCase(contextType)
                && "GROUP".equalsIgnoreCase(receipt.getContextType())
                && receipt.getContextId() == contextId
                && receipt.getUserId() != myUserId;
        if (dmMatch || groupMatch) {
            if (receipt.getLastMessageId() > peerLastReadId) {
                peerLastReadId = receipt.getLastMessageId();
            }
            refreshOutgoingStatusBadges();
        }
    }

    private void refreshOutgoingStatusBadges() {
        boolean markedLatest = false;
        for (int i = timeline.size() - 1; i >= 0; i--) {
            TimelineEntry entry = timeline.get(i);
            if (!entry.outgoing || entry.messageId <= 0) {
                entry.bubble.setMessageStatus(null, false);
                continue;
            }
            if (!markedLatest) {
                markedLatest = true;
                boolean seen = peerLastReadId > 0 && entry.messageId <= peerLastReadId;
                entry.bubble.setMessageStatus(seen ? "Đã xem" : "Đã gửi", seen);
            } else {
                entry.bubble.setMessageStatus(null, false);
            }
        }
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

    private boolean addMessageEntry(ChatMessage message, boolean appendLive) {
        if (message == null) {
            return false;
        }
        if (message.getId() > 0 && !renderedMessageIds.add(message.getId())) {
            return false;
        }
        boolean outgoing = message.getSenderId() == myUserId;
        Date createdAt = message.getCreatedAt() != null ? message.getCreatedAt() : new Date();

        boolean showAvatar = !outgoing;
        boolean showName = !outgoing && showSenderNames;

        ChatBubble bubble = new ChatBubble();
        bubble.setMessage(message, outgoing, showAvatar, showName);

        boolean isCallLog = ChatCallCard.isCallLogPayload(message.getContent());
        if (isCallLog) {
            ChatCallCard callCard = new ChatCallCard();
            boolean isVideo = message.getContent().contains("VIDEO");
            String peerLabel = message.getSenderDisplayName() != null
                    ? message.getSenderDisplayName()
                    : (AppState.getInstance().getSelectedConversation() != null
                        ? AppState.getInstance().getSelectedConversation().getTitle()
                        : "User");
            callCard.setCallLog(message.getContent(), outgoing, () -> {
                if ("DM".equalsIgnoreCase(contextType) && contextId > 0) {
                    MediaEngine.get().startDirectCall(contextId, peerLabel, isVideo);
                }
            });
            bubble.setNeutralCardContent(callCard);
        } else if (message.getId() > 0) {
            final int msgId = message.getId();
            bubblesByMessageId.put(msgId, bubble);
            bubble.setOnReactionSelected(rx -> BackendProvider.chat().toggleReaction(msgId, contextType, contextId, rx));
            bubble.setReactions(message.getReactions(), myUserId);
        }

        if (outgoing) {
            outgoingBubbles.add(bubble);
        }

        TimelineEntry entry = new TimelineEntry(message.getId(), createdAt.getTime(), message.getSenderId(),
                outgoing, showName, message.getSenderDisplayName(), bubble, createdAt);
        timeline.add(entry);

        if (appendLive) {
            appendSingleNode(entry);
        }
        return true;
    }

    private void appendSingleNode(TimelineEntry entry) {
        String day = entry.createdAt != null ? DAY_FMT.format(entry.createdAt) : "";
        if (!day.equals(lastRenderedDay)) {
            DaySeparator separator = new DaySeparator();
            separator.setText(dayLabel(entry.createdAt));
            threadBox.getChildren().add(separator);
            lastRenderedDay = day;
            lastSenderId = -1;
        }
        threadBox.getChildren().add(entry.bubble);
        lastSenderId = entry.senderId;
    }

    private void rebuildTimelineNodes() {
        timeline.sort(Comparator.comparingLong(e -> e.timestampMs));
        List<Node> nodes = new ArrayList<>();
        String dayTracker = null;
        for (TimelineEntry entry : timeline) {
            String day = entry.createdAt != null ? DAY_FMT.format(entry.createdAt) : "";
            if (!day.equals(dayTracker)) {
                DaySeparator separator = new DaySeparator();
                separator.setText(dayLabel(entry.createdAt));
                nodes.add(separator);
                dayTracker = day;
            }
            nodes.add(entry.bubble);
        }
        lastRenderedDay = dayTracker;
        lastSenderId = timeline.isEmpty() ? -1 : timeline.get(timeline.size() - 1).senderId;
        threadBox.getChildren().setAll(nodes);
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
        Platform.runLater(() -> {
            threadBox.applyCss();
            threadBox.layout();
            scrollPane.layout();
            scrollPane.setVvalue(1.0);
            Platform.runLater(() -> scrollPane.setVvalue(1.0));
        });
    }

    private void disposeMediaPlayers() {
        for (Disposable d : mediaDisposables) {
            try {
                d.onDispose();
            } catch (Exception ignored) {
            }
        }
        mediaDisposables.clear();
    }

    @Override
    public void onDispose() {
        composer.stopTypingNow();
        if (typingIndicator != null) {
            typingIndicator.clearAll();
        }
        disposeMediaPlayers();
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
