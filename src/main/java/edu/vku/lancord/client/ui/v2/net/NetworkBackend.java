package edu.vku.lancord.client.ui.v2.net;

import com.fasterxml.jackson.databind.node.ObjectNode;
import edu.vku.lancord.client.network.TCPConnection;
import edu.vku.lancord.client.ui.v2.api.*;
import edu.vku.lancord.client.ui.v2.app.FileStore;
import edu.vku.lancord.client.ui.v2.state.AppState;
import edu.vku.lancord.common.model.*;
import edu.vku.lancord.common.protocol.JsonUtil;
import edu.vku.lancord.common.protocol.Message;
import edu.vku.lancord.common.protocol.MessageType;
import javafx.application.Platform;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Real production implementation of SessionApi, ProfileApi, DirectoryApi, ChatApi, and MediaApi.
 * Connects UI v2 to the network via TCPConnection. All callbacks run on the FX Thread.
 */
public class NetworkBackend implements SessionApi, ProfileApi, DirectoryApi, ChatApi, MediaApi, GroupAdminApi, FileApi {

    private static final int FILE_CHUNK_SIZE = 512 * 1024;
    private static final long MAX_FILE_BYTES = 10L * 1024 * 1024;

    private static class UploadJob {
        File file;
        Consumer<FileMetadata> done;
        Consumer<String> error;

        UploadJob(File file, Consumer<FileMetadata> done, Consumer<String> error) {
            this.file = file;
            this.done = done;
            this.error = error;
        }
    }

    private static class DownloadJob {
        FileMetadata meta;
        Path targetPath;
        Consumer<Path> done;
        Consumer<String> error;

        DownloadJob(FileMetadata meta, Path targetPath, Consumer<Path> done, Consumer<String> error) {
            this.meta = meta;
            this.targetPath = targetPath;
            this.done = done;
            this.error = error;
        }
    }

    private static class FetchWaiter {
        final Consumer<Path> done;
        final Consumer<String> error;

        FetchWaiter(Consumer<Path> done, Consumer<String> error) {
            this.done = done;
            this.error = error;
        }
    }

    private static NetworkBackend instance;

    private TCPConnection connection;
    private User currentUser;

    // Callbacks for pending async requests
    private Consumer<Boolean> pendingLoginSuccess;
    private Consumer<String> pendingLoginError;

    private Consumer<ProfileView> pendingProfileSuccess;
    private Consumer<String> pendingProfileError;

    private Consumer<String> pendingOtpSent;
    private Consumer<String> pendingOtpError;
    private Runnable pendingCurrentEmailVerified;

    private final java.util.Queue<Consumer<List<User>>> pendingUserSearch = new java.util.concurrent.ConcurrentLinkedQueue<>();
    private Consumer<List<FriendItem>> pendingFriendsList;
    private Consumer<List<FriendRequestItem>> pendingFriendRequestsList;

    private final java.util.Queue<Consumer<List<GroupSummary>>> pendingGroupSearch = new java.util.concurrent.ConcurrentLinkedQueue<>();
    private final java.util.Queue<Consumer<GroupDetail>> pendingGroupDetail = new java.util.concurrent.ConcurrentLinkedQueue<>();
    private final java.util.Queue<Consumer<List<MemberItem>>> pendingGroupMembers = new java.util.concurrent.ConcurrentLinkedQueue<>();
    private final java.util.Queue<Consumer<String>> pendingGroupJoin = new java.util.concurrent.ConcurrentLinkedQueue<>();
    private Consumer<RoomState> pendingRoomState;

    private Consumer<List<ConversationItem>> pendingConversations;
    private Consumer<List<ChatMessage>> pendingChatHistory;
    private Consumer<ChatMessage> pendingSentMessage;

    private final java.util.Queue<Consumer<List<JoinRequestItem>>> pendingJoinRequests = new java.util.concurrent.ConcurrentLinkedQueue<>();
    private final java.util.Queue<PendingFriendSend> pendingFriendSend = new java.util.concurrent.ConcurrentLinkedQueue<>();
    private final java.util.Queue<Consumer<Boolean>> pendingKickResult = new java.util.concurrent.ConcurrentLinkedQueue<>();
    private Consumer<Boolean> pendingFriendRespondResult;

    record PendingFriendSend(int userId, Consumer<Boolean> done, Consumer<String> onError) {}
    private Consumer<Boolean> pendingJoinDecisionResult;
    private Consumer<ChannelItem> pendingChannelCreated;
    private Consumer<GroupDetail> pendingCreateGroup;

    private UploadJob pendingUploadInit;
    private final Map<Integer, UploadJob> uploadsAwaitingComplete = new ConcurrentHashMap<>();
    private final Map<Integer, DownloadJob> pendingDownloads = new ConcurrentHashMap<>();
    private final Map<Integer, List<FetchWaiter>> fetchWaiters = new ConcurrentHashMap<>();
    private Consumer<List<FileMetadata>> pendingFileList;
    private final List<Consumer<FileMetadata>> fileReceivedListeners = new CopyOnWriteArrayList<>();
    private Consumer<ProfileView> pendingAvatarDone;
    private Consumer<String> pendingAvatarError;

    // Active event subscriptions
    private final List<Consumer<ChatMessage>> messageListeners = new CopyOnWriteArrayList<>();
    private final List<Consumer<ReadReceipt>> readReceiptListeners = new CopyOnWriteArrayList<>();
    private final List<Consumer<ConversationItem>> unreadListeners = new CopyOnWriteArrayList<>();
    private final List<Consumer<FriendRequestItem>> friendRequestListeners = new CopyOnWriteArrayList<>();
    private final List<Consumer<Set<Integer>>> onlineUsersListeners = new CopyOnWriteArrayList<>();
    private final List<Consumer<RoomState>> roomStateListeners = new CopyOnWriteArrayList<>();
    private final List<Consumer<User>> incomingCallListeners = new CopyOnWriteArrayList<>();
    private final List<Consumer<StreamInfo>> streamStartedListeners = new CopyOnWriteArrayList<>();
    private final List<Consumer<StreamInfo>> streamStoppedListeners = new CopyOnWriteArrayList<>();
    private final List<Consumer<CallInvite>> callInviteListeners = new CopyOnWriteArrayList<>();
    private final List<Consumer<String>> callRejectedListeners = new CopyOnWriteArrayList<>();
    private final List<java.util.function.BiConsumer<Integer, List<ChannelItem>>> channelListListeners = new CopyOnWriteArrayList<>();
    private final List<Runnable> groupMembershipListeners = new CopyOnWriteArrayList<>();
    private final List<java.util.function.BiConsumer<List<FriendItem>, List<FriendRequestItem>>> friendListDataListeners = new CopyOnWriteArrayList<>();
    private final List<java.util.function.BiConsumer<Integer, List<JoinRequestItem>>> joinRequestsListeners = new CopyOnWriteArrayList<>();
    private final List<Consumer<TypingStatus>> typingListeners = new CopyOnWriteArrayList<>();
    private final List<java.util.function.BiConsumer<Integer, List<MessageReaction>>> reactionListeners = new CopyOnWriteArrayList<>();

    public static synchronized NetworkBackend getInstance() {
        if (instance == null) {
            instance = new NetworkBackend();
        }
        return instance;
    }

    /**
     * Gắn kết nối TCP thật và móc sự kiện mất kết nối lên AppState.
     * Gọi từ {@code ConnectionManager} sau khi socket mở thành công.
     */
    public void bind(TCPConnection conn) {
        this.connection = conn;
        if (conn != null) {
            conn.setOnMessageReceived(this::handleMessage);
            conn.setOnDisconnected(this::handleDisconnected);
        }
    }

    /** Callback khi socket đứt — ConnectionManager dùng để bật banner + toast. */
    public void setOnDisconnected(Consumer<String> callback) {
        this.disconnectedCallback = callback;
        if (connection != null) {
            connection.setOnDisconnected(this::handleDisconnected);
        }
    }

    private void handleDisconnected(String reason) {
        String message = (reason == null || reason.isBlank()) ? "Disconnected from server" : reason;
        Runnable notify = () -> {
            failPendingAuthOnDisconnect(message);
            if (disconnectedCallback != null) {
                disconnectedCallback.accept(message);
            }
        };
        if (Platform.isFxApplicationThread()) {
            notify.run();
        } else {
            Platform.runLater(notify);
        }
    }

    void failPendingAuthOnDisconnect(String reason) {
        Consumer<String> le = getAndClearPendingLoginError();
        if (le != null) {
            getAndClearPendingLoginSuccess();
            le.accept(reason);
        }
        Consumer<String> pe = getAndClearPendingProfileError();
        if (pe != null) {
            getAndClearPendingProfileSuccess();
            pe.accept(reason);
        }
        Consumer<String> oe = getAndClearPendingOtpError();
        getAndClearPendingCurrentEmailVerified();
        if (oe != null) {
            getAndClearPendingOtpSent();
            oe.accept(reason);
        }
    }

    private Consumer<String> disconnectedCallback;

    public boolean isConnected() {
        return connection != null && connection.isConnected();
    }

    public void init(TCPConnection conn) {
        bind(conn);
    }

    public void setConnection(TCPConnection conn) {
        init(conn);
    }

    public TCPConnection getConnection() {
        return connection;
    }

    // ─── SessionApi ─────────────────────────────────────────────────────────────

    private void clearPendingAuthCallbacks() {
        pendingLoginSuccess = null;
        pendingLoginError = null;
        pendingProfileSuccess = null;
        pendingProfileError = null;
        pendingOtpSent = null;
        pendingOtpError = null;
        pendingCurrentEmailVerified = null;
    }

    public void clearSessionState() {
        currentUser = null;
        clearPendingAuthCallbacks();
        pendingUserSearch.clear();
        pendingFriendsList = null;
        pendingFriendRequestsList = null;
        pendingGroupSearch.clear();
        pendingGroupDetail.clear();
        pendingGroupMembers.clear();
        pendingGroupJoin.clear();
        pendingRoomState = null;
        pendingConversations = null;
        pendingChatHistory = null;
        pendingSentMessage = null;
        pendingJoinRequests.clear();
        pendingFriendSend.clear();
        pendingKickResult.clear();
        pendingFriendRespondResult = null;
        pendingJoinDecisionResult = null;
        pendingChannelCreated = null;
        pendingCreateGroup = null;
        pendingUploadInit = null;
        pendingFileList = null;
        pendingAvatarDone = null;
        pendingAvatarError = null;
        uploadsAwaitingComplete.clear();
        pendingDownloads.clear();
        fetchWaiters.clear();
    }

    @Override
    public void signIn(String username, String password, Consumer<Boolean> onSuccess, Consumer<String> onError) {
        clearPendingAuthCallbacks();
        this.pendingLoginSuccess = onSuccess;
        this.pendingLoginError = onError;
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("username", username);
        node.put("password", password);
        send(new Message(MessageType.LOGIN, node));
    }

    @Override
    public void signUp(String username, String displayName, String password, Consumer<Boolean> onSuccess, Consumer<String> onError) {
        clearPendingAuthCallbacks();
        this.pendingLoginSuccess = onSuccess;
        this.pendingLoginError = onError;
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("username", username);
        node.put("displayName", displayName);
        node.put("password", password);
        send(new Message(MessageType.REGISTER, node));
    }

    @Override
    public void requestPasswordReset(String username, Consumer<String> onMaskedEmailSent, Consumer<String> onError) {
        clearPendingAuthCallbacks();
        this.pendingOtpSent = onMaskedEmailSent;
        this.pendingOtpError = onError;
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("username", username);
        send(new Message(MessageType.FORGOT_PASSWORD_REQ, node));
    }

    @Override
    public void checkPasswordResetCode(String username, String code, Consumer<Boolean> onSuccess, Consumer<String> onError) {
        clearPendingAuthCallbacks();
        this.pendingProfileSuccess = pv -> {
            if (onSuccess != null) onSuccess.accept(true);
        };
        this.pendingProfileError = onError;
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("username", username);
        node.put("code", code);
        node.put("verifyOnly", true);
        send(new Message(MessageType.FORGOT_PASSWORD_VERIFY, node));
    }

    @Override
    public void verifyPasswordReset(String username, String code, String newPassword, Consumer<Boolean> onSuccess, Consumer<String> onError) {
        clearPendingAuthCallbacks();
        this.pendingProfileSuccess = pv -> {
            if (onSuccess != null) onSuccess.accept(true);
        };
        this.pendingProfileError = onError;
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("username", username);
        node.put("code", code);
        node.put("newPassword", newPassword);
        send(new Message(MessageType.FORGOT_PASSWORD_VERIFY, node));
    }

    @Override
    public void signOut(Runnable onComplete) {
        if (connection != null) {
            connection.close();
            connection = null;
        }
        currentUser = null;
        AppState.getInstance().setCurrentUser(null);
        edu.vku.lancord.client.ui.v2.app.AvatarRegistry.clearSession();
        if (onComplete != null) {
            Platform.runLater(onComplete);
        }
    }

    @Override
    public User getCurrentUser() {
        return currentUser;
    }

    // ─── ProfileApi ─────────────────────────────────────────────────────────────

    @Override
    public void loadProfile(Consumer<ProfileView> done) {
        if (currentUser instanceof ProfileView pv) {
            if (done != null) Platform.runLater(() -> done.accept(pv));
        } else if (currentUser != null) {
            ProfileView pv = new ProfileView(
                    currentUser.getId(), currentUser.getUsername(), currentUser.getDisplayName(),
                    currentUser.getAvatarPath(), currentUser.getUsername() + "@vku.udn.vn", true
            );
            if (done != null) Platform.runLater(() -> done.accept(pv));
        }
    }

    @Override
    public void updateProfile(String displayName, String avatarPath, Consumer<ProfileView> done, Consumer<String> onError) {
        clearPendingAuthCallbacks();
        this.pendingProfileSuccess = done;
        this.pendingProfileError = onError;
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("displayName", displayName);
        if (avatarPath != null) {
            node.put("avatarPath", avatarPath);
        }
        send(new Message(MessageType.PROFILE_UPDATE, node));
    }

    @Override
    public void requestEmailBind(String email, Consumer<String> onMaskedEmailSent, Consumer<String> onError) {
        clearPendingAuthCallbacks();
        this.pendingOtpSent = onMaskedEmailSent;
        this.pendingOtpError = onError;
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("email", email);
        send(new Message(MessageType.EMAIL_BIND_REQ, node));
    }

    @Override
    public void verifyEmailBind(String code, Consumer<ProfileView> done, Consumer<String> onError) {
        clearPendingAuthCallbacks();
        this.pendingProfileSuccess = done;
        this.pendingProfileError = onError;
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("code", code);
        send(new Message(MessageType.EMAIL_BIND_VERIFY, node));
    }

    @Override
    public void requestCurrentEmailVerification(Consumer<String> onMaskedEmailSent, Consumer<String> onError) {
        clearPendingAuthCallbacks();
        this.pendingOtpSent = onMaskedEmailSent;
        this.pendingOtpError = onError;
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("verifyCurrent", true);
        send(new Message(MessageType.EMAIL_BIND_REQ, node));
    }

    @Override
    public void verifyCurrentEmailCode(String code, Runnable onVerified, Consumer<String> onError) {
        clearPendingAuthCallbacks();
        this.pendingCurrentEmailVerified = onVerified;
        this.pendingOtpError = onError;
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("verifyCurrent", true);
        node.put("code", code);
        send(new Message(MessageType.EMAIL_BIND_VERIFY, node));
    }

    @Override
    public void requestPasswordChange(String currentPassword, Consumer<String> onMaskedEmailSent, Consumer<String> onError) {
        clearPendingAuthCallbacks();
        this.pendingOtpSent = onMaskedEmailSent;
        this.pendingOtpError = onError;
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("currentPassword", currentPassword);
        send(new Message(MessageType.PASSWORD_CHANGE_REQ, node));
    }

    @Override
    public void changePassword(String currentPassword, String code, String newPassword, Consumer<Boolean> done, Consumer<String> onError) {
        clearPendingAuthCallbacks();
        this.pendingProfileSuccess = profile -> {
            if (done != null) {
                done.accept(true);
            }
        };
        this.pendingProfileError = onError;
        ObjectNode node = JsonUtil.createObjectNode();
        if (currentPassword != null) {
            node.put("currentPassword", currentPassword);
        }
        if (code != null && !code.trim().isEmpty()) {
            node.put("code", code.trim());
        }
        node.put("newPassword", newPassword);
        send(new Message(MessageType.PASSWORD_CHANGE_VERIFY, node));
    }

    // ─── DirectoryApi ───────────────────────────────────────────────────────────

    @Override
    public void searchUsers(String query, Consumer<List<User>> done) {
        if (done != null) this.pendingUserSearch.offer(done);
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("query", query);
        send(new Message(MessageType.USER_SEARCH_REQ, node));
    }

    @Override
    public void listFriends(Consumer<List<FriendItem>> done) {
        this.pendingFriendsList = done;
        send(new Message(MessageType.FRIEND_LIST_REQ, JsonUtil.createObjectNode()));
    }

    @Override
    public void listFriendRequests(Consumer<List<FriendRequestItem>> done) {
        this.pendingFriendRequestsList = done;
        send(new Message(MessageType.FRIEND_LIST_REQ, JsonUtil.createObjectNode()));
    }

    @Override
    public void sendFriendRequest(int userId, Consumer<Boolean> done, Consumer<String> onError) {
        AppState.getInstance().getOutgoingFriendRequestIds().add(userId);
        pendingFriendSend.offer(new PendingFriendSend(userId, done, onError));
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("userId", userId);
        send(new Message(MessageType.FRIEND_REQUEST_SEND, node));
    }

    @Override
    public void cancelFriendRequest(int userId, Consumer<Boolean> done) {
        AppState.getInstance().getOutgoingFriendRequestIds().remove(userId);
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("userId", userId);
        send(new Message(MessageType.FRIEND_REQUEST_CANCEL, node));
        if (done != null) Platform.runLater(() -> done.accept(true));
    }

    @Override
    public void respondFriendRequest(int requestId, boolean accept, Consumer<Boolean> done) {
        this.pendingFriendRespondResult = done;
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("requestId", requestId);
        node.put("accept", accept);
        send(new Message(MessageType.FRIEND_RESPOND, node));
    }

    @Override
    public void searchGroups(String query, boolean onlyPublic, Consumer<List<GroupSummary>> done) {
        if (done != null) this.pendingGroupSearch.offer(done);
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("query", query);
        node.put("onlyPublic", onlyPublic);
        send(new Message(MessageType.GROUP_SEARCH_REQ, node));
    }

    @Override
    public void loadGroupDetail(int groupId, Consumer<GroupDetail> done) {
        if (done != null) this.pendingGroupDetail.offer(done);
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("groupId", groupId);
        send(new Message(MessageType.GROUP_DETAIL_REQ, node));
    }

    @Override
    public void loadGroupMembers(int groupId, Consumer<List<MemberItem>> done) {
        if (done != null) this.pendingGroupMembers.offer(done);
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("groupId", groupId);
        send(new Message(MessageType.GROUP_MEMBERS_REQ, node));
    }

    @Override
    public void joinGroup(int groupId, Consumer<String> doneMembership) {
        if (doneMembership != null) this.pendingGroupJoin.offer(doneMembership);
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("groupId", groupId);
        send(new Message(MessageType.GROUP_JOIN_REQ, node));
    }

    @Override
    public void cancelGroupJoin(int groupId, Consumer<Boolean> done) {
        cancelGroupJoinStatus(groupId, status -> {
            if (done != null) {
                done.accept("NONE".equalsIgnoreCase(status));
            }
        });
    }

    @Override
    public void cancelGroupJoinStatus(int groupId, Consumer<String> doneMembership) {
        if (doneMembership != null) this.pendingGroupJoin.offer(doneMembership);
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("groupId", groupId);
        send(new Message(MessageType.GROUP_JOIN_CANCEL, node));
    }

    @Override
    public void leaveGroup(int groupId, Consumer<Boolean> done) {
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("groupId", groupId);
        send(new Message(MessageType.GROUP_LEAVE, node));
        handleGroupMembershipChanged();
        if (done != null) Platform.runLater(() -> done.accept(true));
    }

    @Override
    public EventSubscription onOnlineUsersUpdate(Consumer<Set<Integer>> listener) {
        onlineUsersListeners.add(listener);
        return () -> onlineUsersListeners.remove(listener);
    }

    @Override
    public EventSubscription onFriendRequest(Consumer<FriendRequestItem> listener) {
        friendRequestListeners.add(listener);
        return () -> friendRequestListeners.remove(listener);
    }

    // ─── ChatApi ────────────────────────────────────────────────────────────────

    @Override
    public void loadConversations(Consumer<List<ConversationItem>> done) {
        this.pendingConversations = done;
        send(new Message(MessageType.GET_CONVERSATIONS, JsonUtil.createObjectNode()));
    }

    @Override
    public void loadHistory(String contextType, int contextId, int limit, Consumer<List<ChatMessage>> done) {
        this.pendingChatHistory = done;
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("type", contextType);
        node.put("receiverId", contextId);
        node.put("limit", limit);
        send(new Message(MessageType.GET_CHAT_HISTORY, node));
    }

    @Override
    public void sendText(String contextType, int contextId, String content, Consumer<ChatMessage> done) {
        this.pendingSentMessage = done;
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("receiverId", contextId);
        node.put("content", content);
        MessageType type = "DM".equalsIgnoreCase(contextType) ? MessageType.SEND_DM : MessageType.SEND_GROUP_MSG;
        send(new Message(type, node));
    }

    @Override
    public void sendSticker(String contextType, int contextId, String stickerId, Consumer<ChatMessage> done) {
        this.pendingSentMessage = done;
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("receiverId", contextId);
        node.put("content", stickerId);
        node.put("kind", "STICKER");
        MessageType type = "DM".equalsIgnoreCase(contextType) ? MessageType.SEND_DM : MessageType.SEND_GROUP_MSG;
        send(new Message(type, node));
    }

    @Override
    public void markRead(String contextType, int contextId, int lastMessageId) {
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("contextType", contextType);
        node.put("contextId", contextId);
        node.put("lastMessageId", lastMessageId);
        send(new Message(MessageType.MARK_READ, node));
    }

    @Override
    public void sendTyping(String contextType, int contextId, boolean typing) {
        if (contextId <= 0 || connection == null || !connection.isConnected()) {
            return;
        }
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("contextType", contextType);
        node.put("contextId", contextId);
        send(new Message(typing ? MessageType.TYPING_START : MessageType.TYPING_STOP, node));
    }

    @Override
    public void toggleReaction(int messageId, String contextType, int contextId, String reaction) {
        if (messageId <= 0 || reaction == null || reaction.isBlank()) {
            return;
        }
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("messageId", messageId);
        node.put("contextType", contextType);
        node.put("contextId", contextId);
        node.put("reaction", reaction);
        send(new Message(MessageType.MESSAGE_REACTION_REQ, node));
    }

    @Override
    public EventSubscription onMessage(Consumer<ChatMessage> listener) {
        messageListeners.add(listener);
        return () -> messageListeners.remove(listener);
    }

    @Override
    public EventSubscription onReadReceipt(Consumer<ReadReceipt> listener) {
        readReceiptListeners.add(listener);
        return () -> readReceiptListeners.remove(listener);
    }

    @Override
    public EventSubscription onUnreadUpdate(Consumer<ConversationItem> listener) {
        unreadListeners.add(listener);
        return () -> unreadListeners.remove(listener);
    }

    @Override
    public EventSubscription onTyping(Consumer<TypingStatus> listener) {
        typingListeners.add(listener);
        return () -> typingListeners.remove(listener);
    }

    @Override
    public EventSubscription onReaction(java.util.function.BiConsumer<Integer, List<MessageReaction>> listener) {
        reactionListeners.add(listener);
        return () -> reactionListeners.remove(listener);
    }

    // ─── GroupAdminApi ──────────────────────────────────────────────────────────

    @Override
    public void listJoinRequests(int groupId, Consumer<List<JoinRequestItem>> done) {
        if (done != null) this.pendingJoinRequests.offer(done);
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("groupId", groupId);
        send(new Message(MessageType.GROUP_JOIN_REQUESTS_REQ, node));
    }

    @Override
    public void decideJoinRequest(int groupId, int userId, boolean approve, Consumer<Boolean> done) {
        this.pendingJoinDecisionResult = done;
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("groupId", groupId);
        node.put("userId", userId);
        node.put("approve", approve);
        node.put("accept", approve);
        send(new Message(MessageType.GROUP_JOIN_DECISION, node));
    }

    @Override
    public void kickMember(int groupId, int userId, Consumer<Boolean> done) {
        if (done != null) pendingKickResult.offer(done);
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("groupId", groupId);
        node.put("userId", userId);
        send(new Message(MessageType.GROUP_KICK, node));
    }

    @Override
    public void updateGroupSettings(int groupId, String name, String description,
                                    String joinPolicy, boolean isPublic,
                                    Consumer<GroupDetail> done) {
        if (done != null) this.pendingGroupDetail.offer(done);
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("groupId", groupId);
        if (name != null) node.put("name", name);
        if (description != null) node.put("description", description);
        if (joinPolicy != null) node.put("joinPolicy", joinPolicy);
        node.put("isPublic", isPublic);
        send(new Message(MessageType.GROUP_SETTINGS_UPDATE, node));
    }

    @Override
    public void createChannel(int groupId, String name, String kind, boolean isPrivate, String topic,
                              Consumer<ChannelItem> done) {
        this.pendingChannelCreated = done;
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("groupId", groupId);
        node.put("name", name);
        node.put("kind", kind == null ? "TEXT" : kind);
        node.put("isPrivate", isPrivate);
        if (topic != null) node.put("topic", topic);
        send(new Message(MessageType.CHANNEL_CREATE, node));
    }

    @Override
    public void createGroup(String name, String description, String joinPolicy, boolean isPublic,
                            Consumer<GroupDetail> done) {
        this.pendingCreateGroup = done;
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("name", name);
        if (description != null) node.put("description", description);
        node.put("joinPolicy", joinPolicy == null ? "OPEN" : joinPolicy);
        node.put("isPublic", isPublic);
        send(new Message(MessageType.CREATE_GROUP, node));
    }

    @Override
    public void inviteToGroup(int groupId, int userId, Consumer<Boolean> done) {
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("groupId", groupId);
        node.put("userId", userId);
        send(new Message(MessageType.GROUP_INVITE, node));
        if (done != null) Platform.runLater(() -> done.accept(true));
    }

    // ─── MediaApi ───────────────────────────────────────────────────────────────

    @Override
    public void joinRoom(int channelId, Consumer<RoomState> done) {
        this.pendingRoomState = done;
        int gId = AppState.getInstance().getSelectedGroup() != null
                ? AppState.getInstance().getSelectedGroup().getId() : 0;
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("channelId", channelId);
        node.put("groupId", gId);
        send(new Message(MessageType.ROOM_JOIN, node));
    }

    @Override
    public void leaveRoom(int channelId, Runnable done) {
        int gId = AppState.getInstance().getSelectedGroup() != null
                ? AppState.getInstance().getSelectedGroup().getId() : 0;
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("channelId", channelId);
        node.put("groupId", gId);
        send(new Message(MessageType.ROOM_LEAVE, node));
        if (done != null) Platform.runLater(done);
    }

    @Override
    public void updateRoomMedia(int channelId, boolean camOn, boolean micOn, boolean sharing) {
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("channelId", channelId);
        node.put("camOn", camOn);
        node.put("micOn", micOn);
        node.put("sharing", sharing);
        send(new Message(MessageType.ROOM_MEDIA_UPDATE, node));
    }

    @Override
    public void startStream(int channelId, String type, Consumer<Boolean> done) {
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("channelId", channelId);
        node.put("type", type);
        send(new Message(MessageType.STREAM_START, node));
        if (done != null) Platform.runLater(() -> done.accept(true));
    }

    @Override
    public void stopStream(int channelId, Runnable done) {
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("channelId", channelId);
        send(new Message(MessageType.STREAM_STOP, node));
        if (done != null) Platform.runLater(done);
    }

    @Override
    public EventSubscription onRoomState(Consumer<RoomState> listener) {
        roomStateListeners.add(listener);
        return () -> roomStateListeners.remove(listener);
    }

    @Override
    public EventSubscription onIncomingCall(Consumer<User> listener) {
        incomingCallListeners.add(listener);
        return () -> incomingCallListeners.remove(listener);
    }

    // ─── Gọi điện / stream multicast (UI v2) ───────────────────────────────────

    public void callRequest(int receiverId, boolean withVideo) {
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("receiverId", receiverId);
        node.put("withVideo", withVideo);
        send(new Message(MessageType.CALL_REQUEST, node));
    }

    public void callAccept(int callerId, boolean withVideo) {
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("callerId", callerId);
        node.put("withVideo", withVideo);
        send(new Message(MessageType.CALL_ACCEPT, node));
    }

    public void callReject(int callerId) {
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("callerId", callerId);
        send(new Message(MessageType.CALL_REJECT, node));
    }

    /** Xin server cấp IP multicast để share màn hình trong group/room. */
    public void startGroupStream(int channelId, int groupId) {
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("channelId", channelId);
        node.put("groupId", groupId);
        node.put("contextType", "GROUP");
        send(new Message(MessageType.STREAM_START, node));
    }

    public void stopStreamFull(int channelId, int groupId, int senderId, String contextType) {
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("channelId", channelId);
        node.put("groupId", groupId);
        node.put("senderId", senderId);
        node.put("contextType", contextType == null ? "GROUP" : contextType);
        send(new Message(MessageType.STREAM_STOP, node));
    }

    public EventSubscription onStreamStarted(Consumer<StreamInfo> listener) {
        streamStartedListeners.add(listener);
        return () -> streamStartedListeners.remove(listener);
    }

    public EventSubscription onStreamStopped(Consumer<StreamInfo> listener) {
        streamStoppedListeners.add(listener);
        return () -> streamStoppedListeners.remove(listener);
    }

    public EventSubscription onCallInvite(Consumer<CallInvite> listener) {
        callInviteListeners.add(listener);
        return () -> callInviteListeners.remove(listener);
    }

    public EventSubscription onCallRejected(Consumer<String> listener) {
        callRejectedListeners.add(listener);
        return () -> callRejectedListeners.remove(listener);
    }

    public EventSubscription onChannelListUpdated(java.util.function.BiConsumer<Integer, List<ChannelItem>> listener) {
        channelListListeners.add(listener);
        return () -> channelListListeners.remove(listener);
    }

    public EventSubscription onGroupMembershipChanged(Runnable listener) {
        groupMembershipListeners.add(listener);
        return () -> groupMembershipListeners.remove(listener);
    }

    public EventSubscription onFriendListUpdated(java.util.function.BiConsumer<List<FriendItem>, List<FriendRequestItem>> listener) {
        friendListDataListeners.add(listener);
        return () -> friendListDataListeners.remove(listener);
    }

    public EventSubscription onJoinRequestsUpdated(java.util.function.BiConsumer<Integer, List<JoinRequestItem>> listener) {
        joinRequestsListeners.add(listener);
        return () -> joinRequestsListeners.remove(listener);
    }

    void handleFriendListUpdated(List<FriendItem> friends, List<FriendRequestItem> incoming) {
        for (var listener : friendListDataListeners) {
            listener.accept(friends, incoming);
        }
    }

    void handleJoinRequestsUpdated(int groupId, List<JoinRequestItem> requests) {
        for (var listener : joinRequestsListeners) {
            listener.accept(groupId, requests);
        }
    }

    void handleChannelListUpdated(int groupId, List<ChannelItem> channels) {
        for (var listener : channelListListeners) {
            listener.accept(groupId, channels);
        }
    }

    void handleGroupMembershipChanged() {
        for (Runnable listener : groupMembershipListeners) {
            listener.run();
        }
    }

    void handleStreamStarted(StreamInfo info) {
        for (Consumer<StreamInfo> listener : streamStartedListeners) {
            listener.accept(info);
        }
    }

    void handleStreamStopped(StreamInfo info) {
        for (Consumer<StreamInfo> listener : streamStoppedListeners) {
            listener.accept(info);
        }
    }

    void handleCallInvite(CallInvite invite) {
        for (Consumer<CallInvite> listener : callInviteListeners) {
            listener.accept(invite);
        }
    }

    void handleCallRejected(String receiverName) {
        for (Consumer<String> listener : callRejectedListeners) {
            listener.accept(receiverName);
        }
    }

    // ─── FileApi ────────────────────────────────────────────────────────────────

    @Override
    public void upload(File file, String contextType, int contextId,
                       Consumer<FileMetadata> done, Consumer<String> onError) {
        if (file == null || !file.exists() || !file.isFile()) {
            if (onError != null) {
                Platform.runLater(() -> onError.accept("File not found"));
            }
            return;
        }
        if (file.length() > MAX_FILE_BYTES) {
            if (onError != null) {
                Platform.runLater(() -> onError.accept("File must be 10 MB or smaller"));
            }
            return;
        }
        pendingUploadInit = new UploadJob(file, done, onError);
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("filename", file.getName());
        node.put("size", file.length());
        node.put("contextType", contextType == null ? "DM" : contextType);
        node.put("contextId", contextId);
        send(new Message(MessageType.UPLOAD_FILE_INIT, node));
    }

    void handleUploadAccepted(FileMetadata meta) {
        UploadJob job = pendingUploadInit;
        pendingUploadInit = null;
        if (job == null || meta == null) {
            return;
        }
        uploadsAwaitingComplete.put(meta.getId(), job);
        Thread sender = new Thread(() -> sendChunks(meta, job), "file-upload-" + meta.getId());
        sender.setDaemon(true);
        sender.start();
    }

    private void sendChunks(FileMetadata meta, UploadJob job) {
        byte[] buffer = new byte[FILE_CHUNK_SIZE];
        try (InputStream in = new FileInputStream(job.file)) {
            int read;
            while ((read = in.read(buffer)) > 0) {
                byte[] chunk = Arrays.copyOf(buffer, read);
                ObjectNode node = JsonUtil.createObjectNode();
                node.put("fileId", meta.getId());
                node.put("chunk", chunk);
                send(new Message(MessageType.FILE_CHUNK, node));
            }
        } catch (Exception e) {
            uploadsAwaitingComplete.remove(meta.getId());
            if (job.error != null) {
                Platform.runLater(() -> job.error.accept("Upload failed: " + e.getMessage()));
            }
        }
    }

    @Override
    public void download(FileMetadata meta, Consumer<Path> done, Consumer<String> onError) {
        if (meta == null) {
            if (onError != null) {
                Platform.runLater(() -> onError.accept("No file to download"));
            }
            return;
        }
        pendingDownloads.put(meta.getId(), new DownloadJob(meta, null, done, onError));
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("fileId", meta.getId());
        send(new Message(MessageType.DOWNLOAD_FILE_REQ, node));
    }

    @Override
    public void fetch(FileMetadata meta, Consumer<Path> done, Consumer<String> onError) {
        if (meta == null || meta.getId() <= 0) {
            if (onError != null) {
                Platform.runLater(() -> onError.accept("Invalid media file"));
            }
            return;
        }
        Path cachePath = FileStore.mediaCachePath(meta.getId(), meta.getOriginalName());
        try {
            if (Files.exists(cachePath) && Files.size(cachePath) > 0) {
                if (done != null) {
                    Platform.runLater(() -> done.accept(cachePath));
                }
                return;
            }
        } catch (Exception ignored) {
        }

        List<FetchWaiter> waiters = fetchWaiters.computeIfAbsent(meta.getId(), k -> new CopyOnWriteArrayList<>());
        boolean isFirst = waiters.isEmpty();
        waiters.add(new FetchWaiter(done, onError));

        if (!isFirst) {
            return;
        }

        pendingDownloads.put(meta.getId(), new DownloadJob(meta, cachePath,
                path -> {
                    List<FetchWaiter> list = fetchWaiters.remove(meta.getId());
                    if (list != null) {
                        for (FetchWaiter w : list) {
                            if (w.done != null) w.done.accept(path);
                        }
                    }
                },
                err -> {
                    List<FetchWaiter> list = fetchWaiters.remove(meta.getId());
                    if (list != null) {
                        for (FetchWaiter w : list) {
                            if (w.error != null) w.error.accept(err);
                        }
                    }
                }));
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("fileId", meta.getId());
        send(new Message(MessageType.DOWNLOAD_FILE_REQ, node));
    }

    @Override
    public void listFiles(String contextType, int contextId, Consumer<List<FileMetadata>> done) {
        pendingFileList = done;
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("contextType", contextType);
        node.put("contextId", contextId);
        send(new Message(MessageType.GET_FILES_IN_CONTEXT, node));
    }

    @Override
    public EventSubscription onFileReceived(Consumer<FileMetadata> listener) {
        fileReceivedListeners.add(listener);
        return () -> fileReceivedListeners.remove(listener);
    }

    /** Đặt avatar bằng file đã upload (server trả PROFILE_UPDATE_RESP). */
    public void setAvatarFile(int fileId, Consumer<ProfileView> done, Consumer<String> onError) {
        pendingAvatarDone = done;
        pendingAvatarError = onError;
        ObjectNode node = JsonUtil.createObjectNode();
        node.put("fileId", fileId);
        send(new Message(MessageType.AVATAR_SET, node));
    }

    // ─── Helpers & Routing ──────────────────────────────────────────────────────

    void handleUploadComplete(FileMetadata meta) {
        UploadJob job = meta == null ? null : uploadsAwaitingComplete.remove(meta.getId());
        if (job != null && job.done != null) {
            Platform.runLater(() -> job.done.accept(meta));
        }
    }

    void handleFileNotify(FileMetadata meta) {
        for (Consumer<FileMetadata> listener : fileReceivedListeners) {
            listener.accept(meta);
        }
    }

    void handleDownloadResponse(FileMetadata meta, byte[] data) {
        DownloadJob job = meta == null ? null : pendingDownloads.remove(meta.getId());
        if (job == null) {
            return;
        }
        Thread saver = new Thread(() -> {
            try {
                Path target = job.targetPath != null
                        ? job.targetPath
                        : FileStore.uniqueDownloadPath(job.meta.getOriginalName());
                if (target.getParent() != null) {
                    Files.createDirectories(target.getParent());
                }
                Files.write(target, data == null ? new byte[0] : data);
                if (job.done != null) {
                    Platform.runLater(() -> job.done.accept(target));
                }
            } catch (Exception e) {
                if (job.error != null) {
                    Platform.runLater(() -> job.error.accept("Cannot save file: " + e.getMessage()));
                }
            }
        }, "file-download-" + meta.getId());
        saver.setDaemon(true);
        saver.start();
    }

    void handleFileList(List<FileMetadata> files) {
        Consumer<List<FileMetadata>> callback = pendingFileList;
        pendingFileList = null;
        if (callback != null) {
            callback.accept(files == null ? List.of() : files);
        }
    }

    Consumer<ProfileView> getAndClearPendingAvatarDone() {
        Consumer<ProfileView> callback = pendingAvatarDone;
        pendingAvatarDone = null;
        return callback;
    }

    Consumer<String> getAndClearPendingAvatarError() {
        Consumer<String> callback = pendingAvatarError;
        pendingAvatarError = null;
        return callback;
    }

    public void send(Message message) {
        if (connection != null && connection.isConnected()) {
            connection.sendMessage(message);
        } else {
            Platform.runLater(() -> {
                Consumer<String> le = getAndClearPendingLoginError();
                if (le != null) { getAndClearPendingLoginSuccess(); le.accept("Not connected to server"); }
                Consumer<String> pe = getAndClearPendingProfileError();
                if (pe != null) { getAndClearPendingProfileSuccess(); pe.accept("Not connected to server"); }
                Consumer<String> oe = getAndClearPendingOtpError();
                if (oe != null) { getAndClearPendingOtpSent(); oe.accept("Not connected to server"); }
                Consumer<String> ae = getAndClearPendingAvatarError();
                if (ae != null) { getAndClearPendingAvatarDone(); ae.accept("Not connected to server"); }
                Consumer<String> gj = getAndClearPendingGroupJoin();
                if (gj != null) gj.accept("ERROR:Not connected to server");
                Consumer<GroupDetail> cg = getAndClearPendingCreateGroup();
                if (cg != null) cg.accept(null);
                Consumer<ChannelItem> cc = getAndClearPendingChannelCreated();
                if (cc != null) cc.accept(null);
                Consumer<RoomState> rs = getAndClearPendingRoomState();
                if (rs != null) rs.accept(null);
                Consumer<Boolean> fr = getAndClearPendingFriendRespondResult();
                if (fr != null) fr.accept(false);
                PendingFriendSend fs = getAndClearPendingFriendSend();
                if (fs != null) {
                    AppState.getInstance().getOutgoingFriendRequestIds().remove(fs.userId());
                    if (fs.onError() != null) fs.onError().accept("Not connected to server");
                }
                Consumer<Boolean> kr = getAndClearPendingKickResult();
                if (kr != null) kr.accept(false);
                Consumer<Boolean> jd = getAndClearPendingJoinDecisionResult();
                if (jd != null) jd.accept(false);
            });
        }
    }

    private void handleMessage(Message msg) {
        BackendMessageRouter.route(this, msg);
    }

    public void simulateIncomingForTest(Message msg) {
        handleMessage(msg);
    }

    public void simulateDisconnectedForTest(String reason) {
        handleDisconnected(reason);
    }

    // Accessors for Router
    void setCurrentUser(User user) { this.currentUser = user; }
    Consumer<Boolean> getAndClearPendingLoginSuccess() { Consumer<Boolean> c = pendingLoginSuccess; pendingLoginSuccess = null; return c; }
    Consumer<String> getAndClearPendingLoginError() { Consumer<String> c = pendingLoginError; pendingLoginError = null; return c; }
    Consumer<ProfileView> getAndClearPendingProfileSuccess() { Consumer<ProfileView> c = pendingProfileSuccess; pendingProfileSuccess = null; return c; }
    Consumer<String> getAndClearPendingProfileError() { Consumer<String> c = pendingProfileError; pendingProfileError = null; return c; }
    Consumer<String> getAndClearPendingOtpSent() { Consumer<String> c = pendingOtpSent; pendingOtpSent = null; return c; }
    Consumer<String> getAndClearPendingOtpError() { Consumer<String> c = pendingOtpError; pendingOtpError = null; return c; }
    Runnable getAndClearPendingCurrentEmailVerified() { Runnable r = pendingCurrentEmailVerified; pendingCurrentEmailVerified = null; return r; }
    Consumer<List<User>> getAndClearPendingUserSearch() { return pendingUserSearch.poll(); }
    Consumer<List<FriendItem>> getAndClearPendingFriendsList() { Consumer<List<FriendItem>> c = pendingFriendsList; pendingFriendsList = null; return c; }
    Consumer<List<FriendRequestItem>> getAndClearPendingFriendRequestsList() { Consumer<List<FriendRequestItem>> c = pendingFriendRequestsList; pendingFriendRequestsList = null; return c; }
    Consumer<List<GroupSummary>> getAndClearPendingGroupSearch() { return pendingGroupSearch.poll(); }
    Consumer<GroupDetail> getAndClearPendingGroupDetail() { return pendingGroupDetail.poll(); }
    Consumer<List<MemberItem>> getAndClearPendingGroupMembers() { return pendingGroupMembers.poll(); }
    Consumer<String> getAndClearPendingGroupJoin() { return pendingGroupJoin.poll(); }
    Consumer<RoomState> getAndClearPendingRoomState() { Consumer<RoomState> c = pendingRoomState; pendingRoomState = null; return c; }
    Consumer<List<ConversationItem>> getAndClearPendingConversations() { Consumer<List<ConversationItem>> c = pendingConversations; pendingConversations = null; return c; }
    Consumer<List<ChatMessage>> getAndClearPendingChatHistory() { Consumer<List<ChatMessage>> c = pendingChatHistory; pendingChatHistory = null; return c; }
    Consumer<ChatMessage> getAndClearPendingSentMessage() { Consumer<ChatMessage> c = pendingSentMessage; pendingSentMessage = null; return c; }
    Consumer<List<JoinRequestItem>> getAndClearPendingJoinRequests() { return pendingJoinRequests.poll(); }
    PendingFriendSend getAndClearPendingFriendSend() { return pendingFriendSend.poll(); }
    Consumer<Boolean> getAndClearPendingKickResult() { return pendingKickResult.poll(); }
    Consumer<Boolean> getAndClearPendingFriendRespondResult() { Consumer<Boolean> c = pendingFriendRespondResult; pendingFriendRespondResult = null; return c; }
    Consumer<Boolean> getAndClearPendingJoinDecisionResult() { Consumer<Boolean> c = pendingJoinDecisionResult; pendingJoinDecisionResult = null; return c; }
    Consumer<ChannelItem> getAndClearPendingChannelCreated() { Consumer<ChannelItem> c = pendingChannelCreated; pendingChannelCreated = null; return c; }
    Consumer<GroupDetail> getAndClearPendingCreateGroup() { Consumer<GroupDetail> c = pendingCreateGroup; pendingCreateGroup = null; return c; }

    List<Consumer<ChatMessage>> getMessageListeners() { return messageListeners; }
    List<Consumer<ReadReceipt>> getReadReceiptListeners() { return readReceiptListeners; }
    List<Consumer<ConversationItem>> getUnreadListeners() { return unreadListeners; }
    List<Consumer<FriendRequestItem>> getFriendRequestListeners() { return friendRequestListeners; }
    List<Consumer<Set<Integer>>> getOnlineUsersListeners() { return onlineUsersListeners; }
    List<Consumer<RoomState>> getRoomStateListeners() { return roomStateListeners; }
    List<Consumer<User>> getIncomingCallListeners() { return incomingCallListeners; }
    List<Consumer<TypingStatus>> getTypingListeners() { return typingListeners; }
    List<java.util.function.BiConsumer<Integer, List<MessageReaction>>> getReactionListeners() { return reactionListeners; }
}
