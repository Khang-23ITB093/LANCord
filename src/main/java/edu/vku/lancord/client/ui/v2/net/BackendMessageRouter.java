package edu.vku.lancord.client.ui.v2.net;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import edu.vku.lancord.client.ui.v2.api.CallInvite;
import edu.vku.lancord.client.ui.v2.api.StreamInfo;
import edu.vku.lancord.client.ui.v2.state.AppState;
import edu.vku.lancord.common.model.*;
import edu.vku.lancord.common.protocol.JsonUtil;
import edu.vku.lancord.common.protocol.Message;
import javafx.application.Platform;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

class BackendMessageRouter {

    static void route(NetworkBackend b, Message msg) {
        Platform.runLater(() -> {
            try {
                JsonNode p = msg.getPayload();
                switch (msg.getType()) {
                    case LOGIN_RESP, REGISTER_RESP -> {
                        User u = JsonUtil.treeToValue(p, User.class);
                        b.setCurrentUser(u);
                        AppState.getInstance().setCurrentUser(u);
                        Consumer<Boolean> cb = b.getAndClearPendingLoginSuccess();
                        if (cb != null) cb.accept(true);
                    }
                    case PROFILE_UPDATE_RESP -> {
                        ProfileView pv = JsonUtil.treeToValue(p, ProfileView.class);
                        b.setCurrentUser(pv);
                        AppState.getInstance().setCurrentUser(pv);
                        Consumer<ProfileView> avatarCb = b.getAndClearPendingAvatarDone();
                        if (avatarCb != null) {
                            avatarCb.accept(pv);
                        } else {
                            Consumer<ProfileView> cb = b.getAndClearPendingProfileSuccess();
                            if (cb != null) cb.accept(pv);
                        }
                    }
                    case UPLOAD_FILE_RESP -> {
                        FileMetadata meta = JsonUtil.treeToValue(p, FileMetadata.class);
                        b.handleUploadAccepted(meta);
                    }
                    case FILE_UPLOAD_COMPLETE -> {
                        FileMetadata meta = JsonUtil.treeToValue(p, FileMetadata.class);
                        b.handleUploadComplete(meta);
                    }
                    case FILE_UPLOAD_NOTIFY -> {
                        FileMetadata meta = JsonUtil.treeToValue(p, FileMetadata.class);
                        b.handleFileNotify(meta);
                    }
                    case DOWNLOAD_FILE_RESP -> {
                        FileMetadata meta = JsonUtil.treeToValue(p, FileMetadata.class);
                        byte[] data = p.hasNonNull("data") ? p.get("data").binaryValue() : new byte[0];
                        b.handleDownloadResponse(meta, data);
                    }
                    case FILES_IN_CONTEXT_RESP -> {
                        if (p.has("files")) {
                            List<FileMetadata> files = JsonUtil.treeToValue(
                                    p.get("files"), new TypeReference<List<FileMetadata>>() {});
                            b.handleFileList(files);
                        } else {
                            b.handleFileList(List.of());
                        }
                    }
                    case EMAIL_BIND_SENT -> {
                        String masked = p.hasNonNull("maskedEmail") ? p.get("maskedEmail").asText() : "";
                        Consumer<String> cb = b.getAndClearPendingOtpSent();
                        if (cb != null) cb.accept(masked);
                    }
                    case USER_SEARCH_RESP -> {
                        Consumer<List<User>> cb = b.getAndClearPendingUserSearch();
                        if (cb != null && p.has("users")) {
                            List<User> list = JsonUtil.treeToValue(p.get("users"), new TypeReference<List<User>>() {});
                            cb.accept(list);
                        }
                    }
                    case FRIEND_LIST_RESP -> {
                        Consumer<List<FriendItem>> cbF = b.getAndClearPendingFriendsList();
                        if (cbF != null && p.has("friends")) {
                            List<FriendItem> friends = JsonUtil.treeToValue(p.get("friends"), new TypeReference<List<FriendItem>>() {});
                            cbF.accept(friends);
                        }
                        Consumer<List<FriendRequestItem>> cbR = b.getAndClearPendingFriendRequestsList();
                        if (cbR != null && p.has("incoming")) {
                            List<FriendRequestItem> inc = JsonUtil.treeToValue(p.get("incoming"), new TypeReference<List<FriendRequestItem>>() {});
                            cbR.accept(inc);
                        }
                    }
                    case FRIEND_REQUEST_NOTIFY -> {
                        FriendRequestItem item = JsonUtil.treeToValue(p, FriendRequestItem.class);
                        for (Consumer<FriendRequestItem> l : b.getFriendRequestListeners()) l.accept(item);
                        AppState.getInstance().addNotification("FRIEND_REQUEST", "Friend request",
                                (item.getDisplayName() != null ? item.getDisplayName() : item.getUsername())
                                        + " wants to be your friend",
                                "DM", item.getFromUserId());
                    }
                    case CONVERSATIONS_RESP -> {
                        Consumer<List<ConversationItem>> cb = b.getAndClearPendingConversations();
                        if (cb != null && p.has("conversations")) {
                            List<ConversationItem> convs = JsonUtil.treeToValue(p.get("conversations"), new TypeReference<List<ConversationItem>>() {});
                            cb.accept(convs);
                        }
                    }
                    case NEW_MESSAGE_NOTIFY -> {
                        ChatMessage cm = JsonUtil.treeToValue(p, ChatMessage.class);
                        Consumer<ChatMessage> cb = b.getAndClearPendingSentMessage();
                        if (cb != null) cb.accept(cm);
                        for (Consumer<ChatMessage> l : b.getMessageListeners()) l.accept(cm);

                        User me = AppState.getInstance().getCurrentUser();
                        boolean fromMe = me != null && cm.getSenderId() == me.getId();
                        if (!fromMe) {
                            String contextType = "DM".equalsIgnoreCase(cm.getType()) ? "DM" : "GROUP";
                            int contextId = "DM".equalsIgnoreCase(cm.getType())
                                    ? cm.getSenderId() : cm.getReceiverId();
                            AppState.getInstance().addNotification("MESSAGE",
                                    cm.getSenderDisplayName() != null ? cm.getSenderDisplayName() : cm.getSenderName(),
                                    cm.getKind() != null && "STICKER".equalsIgnoreCase(cm.getKind())
                                            ? "Sent a sticker" : cm.getContent(),
                                    contextType, contextId);
                        }
                    }
                    case GROUP_JOIN_DECISION_NOTIFY -> {
                        int groupId = p.path("groupId").asInt();
                        boolean approved = p.path("approved").asBoolean();
                        AppState.getInstance().addNotification("JOIN_DECISION", "Group request",
                                approved ? "Your join request was approved" : "Your join request was declined",
                                "GROUP", groupId);
                    }
                    case GROUP_KICK_NOTIFY -> {
                        int groupId = p.path("groupId").asInt();
                        String groupName = p.path("groupName").asText("group");
                        AppState.getInstance().addNotification("GROUP", "Removed from group",
                                "You were removed from " + groupName, "GROUP", groupId);
                    }
                    case GROUP_JOIN_REQUEST_NOTIFY -> {
                        int groupId = p.path("groupId").asInt();
                        String name = p.path("displayName").asText(p.path("username").asText("someone"));
                        AppState.getInstance().addNotification("JOIN_REQUEST", "Join request",
                                name + " wants to join your group", "GROUP", groupId);
                    }
                    case CHAT_HISTORY_RESP -> {
                        Consumer<List<ChatMessage>> cb = b.getAndClearPendingChatHistory();
                        if (cb != null && p.has("messages")) {
                            List<ChatMessage> history = JsonUtil.treeToValue(
                                    p.get("messages"), new TypeReference<List<ChatMessage>>() {});
                            cb.accept(history);
                        }
                    }
                    case GROUP_JOIN_REQUESTS_RESP -> {
                        Consumer<List<JoinRequestItem>> cb = b.getAndClearPendingJoinRequests();
                        if (cb != null && p.has("requests")) {
                            List<JoinRequestItem> requests = JsonUtil.treeToValue(
                                    p.get("requests"), new TypeReference<List<JoinRequestItem>>() {});
                            cb.accept(requests);
                        }
                    }
                    case CHANNEL_CREATE -> {
                        Consumer<ChannelItem> cb = b.getAndClearPendingChannelCreated();
                        if (cb != null && p.has("channel")) {
                            cb.accept(JsonUtil.treeToValue(p.get("channel"), ChannelItem.class));
                        }
                    }
                    case CREATE_GROUP_RESP -> {
                        Consumer<GroupDetail> cb = b.getAndClearPendingCreateGroup();
                        if (cb != null && p.hasNonNull("id")) {
                            b.loadGroupDetail(p.get("id").asInt(), cb);
                        }
                    }
                    case READ_RECEIPT -> {
                        ReadReceipt rr = JsonUtil.treeToValue(p, ReadReceipt.class);
                        for (Consumer<ReadReceipt> l : b.getReadReceiptListeners()) l.accept(rr);
                    }
                    case UNREAD_UPDATE -> {
                        ConversationItem ci = new ConversationItem();
                        ci.setContextType(p.hasNonNull("contextType") ? p.get("contextType").asText() : "DM");
                        ci.setContextId(p.hasNonNull("contextId") ? p.get("contextId").asInt() : 0);
                        ci.setUnreadCount(p.hasNonNull("unreadCount") ? p.get("unreadCount").asInt() : 0);
                        for (Consumer<ConversationItem> l : b.getUnreadListeners()) l.accept(ci);
                    }
                    case ONLINE_USERS_UPDATE -> {
                        Set<Integer> online = new HashSet<>();
                        if (p.isArray()) {
                            for (JsonNode n : p) {
                                if (n.has("id")) online.add(n.get("id").asInt());
                            }
                        }
                        for (Consumer<Set<Integer>> l : b.getOnlineUsersListeners()) l.accept(online);
                    }
                    case GROUP_SEARCH_RESP -> {
                        Consumer<List<GroupSummary>> cb = b.getAndClearPendingGroupSearch();
                        if (cb != null && p.has("groups")) {
                            List<GroupSummary> groups = JsonUtil.treeToValue(p.get("groups"), new TypeReference<List<GroupSummary>>() {});
                            cb.accept(groups);
                        }
                    }
                    case GROUP_DETAIL_RESP -> {
                        Consumer<GroupDetail> cb = b.getAndClearPendingGroupDetail();
                        if (cb != null && p.has("group")) {
                            GroupDetail detail = JsonUtil.treeToValue(p.get("group"), GroupDetail.class);
                            cb.accept(detail);
                        }
                    }
                    case GROUP_MEMBERS_RESP -> {
                        Consumer<List<MemberItem>> cb = b.getAndClearPendingGroupMembers();
                        if (cb != null && p.has("members")) {
                            List<MemberItem> members = JsonUtil.treeToValue(p.get("members"), new TypeReference<List<MemberItem>>() {});
                            cb.accept(members);
                        }
                    }
                    case GROUP_JOIN_RESP -> {
                        Consumer<String> cb = b.getAndClearPendingGroupJoin();
                        if (cb != null) {
                            String status = p.hasNonNull("status") ? p.get("status").asText("JOINED") : "JOINED";
                            cb.accept(status);
                        }
                    }
                    case ROOM_STATE -> {
                        JsonNode rsn = p.has("roomState") ? p.get("roomState") : p;
                        RoomState rs = JsonUtil.treeToValue(rsn, RoomState.class);
                        Consumer<RoomState> cb = b.getAndClearPendingRoomState();
                        if (cb != null) cb.accept(rs);
                        for (Consumer<RoomState> l : b.getRoomStateListeners()) l.accept(rs);
                    }
                    case CALL_INCOMING -> {
                        User caller = JsonUtil.treeToValue(p, User.class);
                        for (Consumer<User> l : b.getIncomingCallListeners()) l.accept(caller);

                        CallInvite invite = new CallInvite(
                                p.path("callerId").asInt(),
                                p.path("callerName").asText("Caller"),
                                p.path("withVideo").asBoolean(false));
                        b.handleCallInvite(invite);
                    }
                    case STREAM_STARTED -> {
                        StreamInfo info = new StreamInfo();
                        info.channelId = p.path("channelId").asInt();
                        info.groupId = p.path("groupId").asInt();
                        info.multicastIp = p.path("multicastIp").asText("");
                        info.multicastPort = p.path("multicastPort").asInt(9999);
                        info.senderId = p.path("senderId").asInt();
                        info.userId = p.path("userId").asInt();
                        info.otherUserId = p.path("otherUserId").asInt();
                        b.handleStreamStarted(info);
                    }
                    case STREAM_STOPPED -> {
                        StreamInfo info = new StreamInfo();
                        info.channelId = p.path("channelId").asInt();
                        info.groupId = p.path("groupId").asInt();
                        info.senderId = p.path("senderId").asInt();
                        b.handleStreamStopped(info);
                    }
                    case ERROR -> {
                        String err = p.isTextual() ? p.asText() : (p.has("message") ? p.get("message").asText() : p.toString());
                        Consumer<String> errAvatar = b.getAndClearPendingAvatarError();
                        if (errAvatar != null) {
                            errAvatar.accept(err);
                            break;
                        }
                        Consumer<String> errLogin = b.getAndClearPendingLoginError();
                        if (errLogin != null) {
                            errLogin.accept(err);
                        } else {
                            Consumer<String> errProfile = b.getAndClearPendingProfileError();
                            if (errProfile != null) {
                                errProfile.accept(err);
                            } else {
                                Consumer<String> errOtp = b.getAndClearPendingOtpError();
                                if (errOtp != null) errOtp.accept(err);
                            }
                        }
                    }
                    default -> {}
                }
            } catch (Exception e) {
                System.err.println("[NetworkBackend] Error parsing response: " + e.getMessage());
            }
        });
    }
}
