package edu.vku.lancord.client.ui.v2.mock;

import edu.vku.lancord.client.ui.v2.api.*;
import edu.vku.lancord.client.ui.v2.components.Toast;
import edu.vku.lancord.client.ui.v2.components.ToastLayer;
import edu.vku.lancord.common.model.*;
import javafx.application.Platform;

import java.sql.Timestamp;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public class MockBackend implements SessionApi, ProfileApi, DirectoryApi, ChatApi, MediaApi, Notifier {
    private static final MockBackend INSTANCE = new MockBackend();

    public static MockBackend getInstance() {
        return INSTANCE;
    }

    private User currentUser = MockData.CURRENT_USER;
    private final List<Consumer<ChatMessage>> messageListeners = new CopyOnWriteArrayList<>();
    private final List<Consumer<ReadReceipt>> readReceiptListeners = new CopyOnWriteArrayList<>();
    private final List<Consumer<ConversationItem>> unreadListeners = new CopyOnWriteArrayList<>();
    private final List<Consumer<RoomState>> roomStateListeners = new CopyOnWriteArrayList<>();
    private final List<Consumer<User>> incomingCallListeners = new CopyOnWriteArrayList<>();
    private final List<Consumer<Set<Integer>>> onlineUsersListeners = new CopyOnWriteArrayList<>();
    private final List<Consumer<FriendRequestItem>> friendRequestListeners = new CopyOnWriteArrayList<>();

    // --- SessionApi ---
    @Override
    public void signIn(String username, String password, Consumer<Boolean> onSuccess, Consumer<String> onError) {
        Platform.runLater(() -> {
            for (User u : MockData.ALL_USERS) {
                if (u.getUsername().equalsIgnoreCase(username)) {
                    currentUser = u;
                    onSuccess.accept(true);
                    return;
                }
            }
            if ("khang".equalsIgnoreCase(username) || "alice".equalsIgnoreCase(username)) {
                currentUser = MockData.CURRENT_USER;
                onSuccess.accept(true);
            } else {
                onError.accept("Invalid username or password");
            }
        });
    }

    @Override
    public void signUp(String username, String displayName, String password, Consumer<Boolean> onSuccess, Consumer<String> onError) {
        Platform.runLater(() -> {
            currentUser = new User(99, username, displayName, null);
            onSuccess.accept(true);
        });
    }

    @Override
    public void requestPasswordReset(String username, Consumer<String> onMaskedEmailSent, Consumer<String> onError) {
        Platform.runLater(() -> onMaskedEmailSent.accept("kh***@vku.udn.vn"));
    }

    @Override
    public void checkPasswordResetCode(String username, String code, Consumer<Boolean> onSuccess, Consumer<String> onError) {
        Platform.runLater(() -> {
            if ("123456".equals(code)) {
                onSuccess.accept(true);
            } else {
                onError.accept("Invalid verification code");
            }
        });
    }

    @Override
    public void verifyPasswordReset(String username, String code, String newPassword, Consumer<Boolean> onSuccess, Consumer<String> onError) {
        Platform.runLater(() -> {
            if ("123456".equals(code)) {
                onSuccess.accept(true);
            } else {
                onError.accept("Invalid verification code");
            }
        });
    }

    @Override
    public void signOut(Runnable onComplete) {
        Platform.runLater(() -> {
            currentUser = null;
            if (onComplete != null) onComplete.run();
        });
    }

    @Override
    public User getCurrentUser() {
        return currentUser;
    }

    // --- ProfileApi ---
    @Override
    public void loadProfile(Consumer<ProfileView> done) {
        Platform.runLater(() -> {
            ProfileView pv = new ProfileView(
                currentUser.getId(), currentUser.getUsername(), currentUser.getDisplayName(),
                currentUser.getAvatarPath(), currentUser.getUsername() + "@vku.udn.vn", true
            );
            done.accept(pv);
        });
    }

    @Override
    public void updateProfile(String displayName, String avatarPath, Consumer<ProfileView> done, Consumer<String> onError) {
        Platform.runLater(() -> {
            currentUser.setDisplayName(displayName);
            if (avatarPath != null) currentUser.setAvatarPath(avatarPath);
            loadProfile(done);
        });
    }

    @Override
    public void requestEmailBind(String email, Consumer<String> onMaskedEmailSent, Consumer<String> onError) {
        Platform.runLater(() -> onMaskedEmailSent.accept(email));
    }

    @Override
    public void verifyEmailBind(String code, Consumer<ProfileView> done, Consumer<String> onError) {
        Platform.runLater(() -> {
            if ("123456".equals(code)) {
                loadProfile(done);
            } else {
                onError.accept("Invalid code");
            }
        });
    }

    @Override
    public void requestCurrentEmailVerification(Consumer<String> onMaskedEmailSent, Consumer<String> onError) {
        Platform.runLater(() -> onMaskedEmailSent.accept(currentUser.getUsername() + "@vku.udn.vn"));
    }

    @Override
    public void verifyCurrentEmailCode(String code, Runnable onVerified, Consumer<String> onError) {
        Platform.runLater(() -> {
            if ("123456".equals(code)) {
                if (onVerified != null) onVerified.run();
            } else if (onError != null) {
                onError.accept("Invalid code");
            }
        });
    }

    @Override
    public void requestPasswordChange(String currentPassword, Consumer<String> onMaskedEmailSent, Consumer<String> onError) {
        Platform.runLater(() -> onMaskedEmailSent.accept(currentUser.getUsername() + "@vku.udn.vn"));
    }

    @Override
    public void changePassword(String currentPassword, String code, String newPassword, Consumer<Boolean> done, Consumer<String> onError) {
        Platform.runLater(() -> done.accept(true));
    }

    // --- DirectoryApi ---
    @Override
    public void searchUsers(String query, Consumer<List<User>> done) {
        Platform.runLater(() -> {
            if (query == null || query.isBlank()) {
                done.accept(new ArrayList<>(MockData.ALL_USERS));
            } else {
                String q = query.toLowerCase();
                List<User> res = new ArrayList<>();
                for (User u : MockData.ALL_USERS) {
                    if (u.getUsername().toLowerCase().contains(q) || u.getDisplayName().toLowerCase().contains(q)) {
                        res.add(u);
                    }
                }
                done.accept(res);
            }
        });
    }

    @Override
    public void listFriends(Consumer<List<FriendItem>> done) {
        Platform.runLater(() -> done.accept(new ArrayList<>(MockData.FRIENDS)));
    }

    @Override
    public void listFriendRequests(Consumer<List<FriendRequestItem>> done) {
        Platform.runLater(() -> done.accept(new ArrayList<>(MockData.FRIEND_REQUESTS)));
    }

    @Override
    public void sendFriendRequest(int userId, Consumer<Boolean> done, Consumer<String> onError) {
        Platform.runLater(() -> done.accept(true));
    }

    @Override
    public void cancelFriendRequest(int userId, Consumer<Boolean> done) {
        Platform.runLater(() -> { if (done != null) done.accept(true); });
    }

    @Override
    public void respondFriendRequest(int requestId, boolean accept, Consumer<Boolean> done) {
        Platform.runLater(() -> done.accept(true));
    }

    @Override
    public void searchGroups(String query, boolean onlyPublic, Consumer<List<GroupSummary>> done) {
        Platform.runLater(() -> done.accept(new ArrayList<>(MockData.GROUPS)));
    }

    @Override
    public void loadGroupDetail(int groupId, Consumer<GroupDetail> done) {
        Platform.runLater(() -> done.accept(MockData.GROUP_DETAILS.get(groupId)));
    }

    @Override
    public void loadGroupMembers(int groupId, Consumer<List<MemberItem>> done) {
        Platform.runLater(() -> done.accept(MockData.GROUP_MEMBERS.getOrDefault(groupId, Collections.emptyList())));
    }

    @Override
    public void joinGroup(int groupId, Consumer<String> doneMembership) {
        Platform.runLater(() -> doneMembership.accept("MEMBER"));
    }

    @Override
    public void cancelGroupJoin(int groupId, Consumer<Boolean> done) {
        Platform.runLater(() -> { if (done != null) done.accept(true); });
    }

    @Override
    public void leaveGroup(int groupId, Consumer<Boolean> done) {
        Platform.runLater(() -> done.accept(true));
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

    // --- ChatApi ---
    @Override
    public void loadConversations(Consumer<List<ConversationItem>> done) {
        Platform.runLater(() -> done.accept(new ArrayList<>(MockData.CONVERSATIONS)));
    }

    @Override
    public void loadHistory(String contextType, int contextId, int limit, Consumer<List<ChatMessage>> done) {
        Platform.runLater(() -> {
            String key = contextType + ":" + contextId;
            List<ChatMessage> list = MockData.MESSAGE_HISTORY.getOrDefault(key, Collections.emptyList());
            done.accept(new ArrayList<>(list));
        });
    }

    @Override
    public void sendText(String contextType, int contextId, String content, Consumer<ChatMessage> done) {
        Platform.runLater(() -> {
            ChatMessage msg = new ChatMessage(
                (int)(System.currentTimeMillis() % 100000),
                currentUser.getId(), contextType, contextId, content
            );
            msg.setSenderName(currentUser.getUsername());
            msg.setSenderDisplayName(currentUser.getDisplayName());
            msg.setCreatedAt(new Timestamp(System.currentTimeMillis()));

            String key = contextType + ":" + contextId;
            MockData.MESSAGE_HISTORY.computeIfAbsent(key, k -> new ArrayList<>()).add(msg);
            done.accept(msg);

            for (Consumer<ChatMessage> l : messageListeners) {
                l.accept(msg);
            }
        });
    }

    @Override
    public void sendSticker(String contextType, int contextId, String stickerId, Consumer<ChatMessage> done) {
        Platform.runLater(() -> {
            ChatMessage msg = new ChatMessage(
                (int)(System.currentTimeMillis() % 100000),
                currentUser.getId(), contextType, contextId, stickerId
            );
            msg.setKind("STICKER");
            msg.setSenderName(currentUser.getUsername());
            msg.setSenderDisplayName(currentUser.getDisplayName());
            msg.setCreatedAt(new Timestamp(System.currentTimeMillis()));

            String key = contextType + ":" + contextId;
            MockData.MESSAGE_HISTORY.computeIfAbsent(key, k -> new ArrayList<>()).add(msg);
            done.accept(msg);

            for (Consumer<ChatMessage> l : messageListeners) {
                l.accept(msg);
            }
        });
    }

    @Override
    public void markRead(String contextType, int contextId, int lastMessageId) {
        Platform.runLater(() -> {
            for (ConversationItem item : MockData.CONVERSATIONS) {
                if (item.getContextType().equals(contextType) && item.getContextId() == contextId) {
                    item.setUnreadCount(0);
                    for (Consumer<ConversationItem> l : unreadListeners) {
                        l.accept(item);
                    }
                    break;
                }
            }
        });
    }

    @Override
    public void sendTyping(String contextType, int contextId, boolean typing) {
    }

    @Override
    public void toggleReaction(int messageId, String contextType, int contextId, String reaction) {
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
    public EventSubscription onTyping(Consumer<edu.vku.lancord.common.model.TypingStatus> listener) {
        return () -> {};
    }

    @Override
    public EventSubscription onReaction(java.util.function.BiConsumer<Integer, List<edu.vku.lancord.common.model.MessageReaction>> listener) {
        return () -> {};
    }

    // --- MediaApi ---
    @Override
    public void joinRoom(int channelId, Consumer<RoomState> done) {
        Platform.runLater(() -> {
            RoomParticipant me = new RoomParticipant(currentUser.getId(), currentUser.getUsername(), currentUser.getDisplayName(), 10, true, true, false);
            RoomParticipant bob = new RoomParticipant(3, "bob", "Bob Tran", 11, true, false, false);
            RoomState state = new RoomState(channelId, 2, List.of(me, bob), 0);
            done.accept(state);
        });
    }

    @Override
    public void leaveRoom(int channelId, Runnable done) {
        Platform.runLater(() -> {
            if (done != null) done.run();
        });
    }

    @Override
    public void startStream(int channelId, String type, Consumer<Boolean> done) {
        Platform.runLater(() -> done.accept(true));
    }

    @Override
    public void stopStream(int channelId, Runnable done) {
        Platform.runLater(() -> {
            if (done != null) done.run();
        });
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

    // --- Notifier ---
    @Override
    public void notifyInfo(String title, String message) {
        ToastLayer.show(Toast.Kind.INFO, title, message);
    }

    @Override
    public void notifySuccess(String title, String message) {
        ToastLayer.show(Toast.Kind.SUCCESS, title, message);
    }

    @Override
    public void notifyError(String title, String message) {
        ToastLayer.show(Toast.Kind.ERROR, title, message);
    }

    @Override
    public void notifyMessage(String senderName, String preview, Runnable onClick) {
        ToastLayer.show(Toast.Kind.MESSAGE, senderName, preview, onClick);
    }
}
