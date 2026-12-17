package edu.vku.lancord.client.ui.v2.net;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import edu.vku.lancord.client.ui.v2.api.CallInvite;
import edu.vku.lancord.client.ui.v2.api.StreamInfo;
import edu.vku.lancord.client.ui.v2.app.AvatarRegistry;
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
                        ProfileView u = JsonUtil.treeToValue(p, ProfileView.class);
                        if (msg.getType() == edu.vku.lancord.common.protocol.MessageType.LOGIN_RESP) {
                            AppState.getInstance().resetSession();
                        }
                        b.setCurrentUser(u);
                        AppState.getInstance().setCurrentUser(u);
                        if (u != null) {
                            AvatarRegistry.updateUser(u.getId(), u.getDisplayName(), u.getAvatarPath());
                        }
                        b.getAndClearPendingLoginError();
                        Consumer<Boolean> cb = b.getAndClearPendingLoginSuccess();
                        if (cb != null) cb.accept(true);
                    }
                    case PROFILE_UPDATE_RESP -> {
                        ProfileView pv = JsonUtil.treeToValue(p, ProfileView.class);
                        if (b.getCurrentUser() != null) {
                            b.setCurrentUser(pv);
                            AppState.getInstance().setCurrentUser(pv);
                            if (pv != null) {
                                AvatarRegistry.updateUser(pv.getId(), pv.getDisplayName(), pv.getAvatarPath());
                            }
                        }
                        Consumer<ProfileView> avatarCb = b.getAndClearPendingAvatarDone();
                        if (avatarCb != null) {
                            b.getAndClearPendingAvatarError();
                            avatarCb.accept(pv);
                        } else {
                            b.getAndClearPendingProfileError();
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
                        User me = AppState.getInstance().getCurrentUser();
                        if (meta != null && (me == null || meta.getUploaderId() != me.getId())) {
                            String uploaderTitle = p.hasNonNull("uploaderDisplayName")
                                    ? p.get("uploaderDisplayName").asText()
                                    : (meta.getUploaderName() != null ? meta.getUploaderName() : "Teammate");
                            String ctxType = "DM".equalsIgnoreCase(meta.getContextType()) ? "DM" : "GROUP";
                            int ctxId = "DM".equalsIgnoreCase(ctxType) ? meta.getUploaderId() : meta.getContextId();
                            AppState.getInstance().addNotification("FILE", uploaderTitle,
                                    "Đã gửi tệp: " + meta.getOriginalName(), ctxType, ctxId);
                        }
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
                        b.getAndClearPendingOtpError();
                        if (p.path("currentVerified").asBoolean(false)) {
                            Runnable verifiedCb = b.getAndClearPendingCurrentEmailVerified();
                            if (verifiedCb != null) verifiedCb.run();
                            break;
                        }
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
                        List<FriendItem> friends = p.has("friends")
                                ? JsonUtil.treeToValue(p.get("friends"), new TypeReference<List<FriendItem>>() {})
                                : List.of();
                        List<FriendRequestItem> inc = p.has("incoming")
                                ? JsonUtil.treeToValue(p.get("incoming"), new TypeReference<List<FriendRequestItem>>() {})
                                : List.of();

                        AppState.getInstance().getFriendUserIds().clear();
                        for (FriendItem f : friends) {
                            AppState.getInstance().getFriendUserIds().add(f.getUserId());
                        }
                        AppState.getInstance().getIncomingFriendRequestIds().clear();
                        for (FriendRequestItem r : inc) {
                            AppState.getInstance().getIncomingFriendRequestIds().add(r.getFromUserId());
                        }
                        AppState.getInstance().setPendingFriendRequestCount(inc.size());

                        // Gỡ thông báo kết bạn cũ nếu request không còn tồn tại trong incoming
                        boolean removedNotif = AppState.getInstance().getNotifications().removeIf(n ->
                                "FRIEND_REQUEST".equalsIgnoreCase(n.getKind())
                                        && n.getActorId() > 0
                                        && !AppState.getInstance().getIncomingFriendRequestIds().contains(n.getActorId()));
                        if (removedNotif) {
                            AppState.getInstance().recomputeUnreadNotifications();
                        }

                        if (p.has("outgoing") && p.get("outgoing").isArray()) {
                            AppState.getInstance().getOutgoingFriendRequestIds().clear();
                            for (JsonNode n : p.get("outgoing")) {
                                AppState.getInstance().getOutgoingFriendRequestIds().add(n.asInt());
                            }
                        }

                        Consumer<List<FriendItem>> cbF = b.getAndClearPendingFriendsList();
                        if (cbF != null) cbF.accept(friends);
                        Consumer<List<FriendRequestItem>> cbR = b.getAndClearPendingFriendRequestsList();
                        if (cbR != null) cbR.accept(inc);
                        Consumer<Boolean> cbResp = b.getAndClearPendingFriendRespondResult();
                        if (cbResp != null) cbResp.accept(true);
                        NetworkBackend.PendingFriendSend cbSend = b.getAndClearPendingFriendSend();
                        if (cbSend != null && cbSend.done() != null) cbSend.done().accept(true);
                        b.handleFriendListUpdated(friends, inc);
                    }
                    case FRIEND_REQUEST_NOTIFY -> {
                        if (p.path("cancelled").asBoolean(false)) {
                            int fromId = p.path("fromUserId").asInt(0);
                            if (fromId > 0) {
                                AppState.getInstance().getIncomingFriendRequestIds().remove(fromId);
                                AppState.getInstance().setPendingFriendRequestCount(
                                        AppState.getInstance().getIncomingFriendRequestIds().size());
                                AppState.getInstance().removeNotifications("FRIEND_REQUEST", fromId, fromId);
                            }
                            b.handleFriendListUpdated(null, null);
                            break;
                        }
                        FriendRequestItem item = JsonUtil.treeToValue(p, FriendRequestItem.class);
                        AppState.getInstance().getIncomingFriendRequestIds().add(item.getFromUserId());
                        AppState.getInstance().setPendingFriendRequestCount(
                                AppState.getInstance().getIncomingFriendRequestIds().size());
                        for (Consumer<FriendRequestItem> l : b.getFriendRequestListeners()) l.accept(item);
                        b.handleFriendListUpdated(null, null);
                        AppState.getInstance().addNotification("FRIEND_REQUEST", "Friend request",
                                (item.getDisplayName() != null ? item.getDisplayName() : item.getUsername())
                                        + " wants to be your friend",
                                "DM", item.getFromUserId(), item.getFromUserId());
                    }
                    case CONVERSATIONS_RESP -> {
                        Consumer<List<ConversationItem>> cb = b.getAndClearPendingConversations();
                        if (cb != null) {
                            List<ConversationItem> convs = p.has("conversations")
                                    ? JsonUtil.treeToValue(p.get("conversations"), new TypeReference<List<ConversationItem>>() {})
                                    : List.of();
                            cb.accept(convs);
                        }
                    }
                    case NEW_MESSAGE_NOTIFY -> {
                        ChatMessage cm = JsonUtil.treeToValue(p, ChatMessage.class);
                        User me = AppState.getInstance().getCurrentUser();
                        boolean fromMe = me != null && cm.getSenderId() == me.getId();
                        if (fromMe) {
                            Consumer<ChatMessage> cb = b.getAndClearPendingSentMessage();
                            if (cb != null) cb.accept(cm);
                        }
                        for (Consumer<ChatMessage> l : b.getMessageListeners()) l.accept(cm);
                        if (!fromMe) {
                            String contextType = "DM".equalsIgnoreCase(cm.getType()) ? "DM" : "GROUP";
                            int contextId = "DM".equalsIgnoreCase(cm.getType())
                                    ? cm.getSenderId() : cm.getReceiverId();
                            String body;
                            if (cm.getKind() != null && "STICKER".equalsIgnoreCase(cm.getKind())) {
                                body = "Đã gửi một sticker";
                            } else if (CallLogFormatter.isCallLog(cm.getContent())) {
                                body = CallLogFormatter.formatPreview(cm.getContent(), false);
                            } else {
                                body = cm.getContent();
                            }
                            AppState.getInstance().addNotification("MESSAGE",
                                    cm.getSenderDisplayName() != null ? cm.getSenderDisplayName() : cm.getSenderName(),
                                    body,
                                    contextType, contextId);
                        }
                    }
                    case GROUP_JOIN_DECISION_NOTIFY -> {
                        int groupId = p.path("groupId").asInt();
                        boolean approved = p.path("approved").asBoolean();
                        AppState.getInstance().addNotification("JOIN_DECISION", "Group request",
                                approved ? "Your join request was approved" : "Your join request was declined",
                                "GROUP", groupId);
                        if (!approved) {
                            GroupDetail sel = AppState.getInstance().getSelectedGroup();
                            if (sel != null && sel.getId() == groupId) {
                                AppState.getInstance().setSelectedGroup(null);
                            }
                        }
                        b.handleGroupMembershipChanged();
                    }
                    case GROUP_KICK_NOTIFY -> {
                        int groupId = p.path("groupId").asInt();
                        String groupName = p.path("groupName").asText("group");
                        AppState.getInstance().addNotification("GROUP", "Removed from group",
                                "You were removed from " + groupName, "GROUP", groupId);
                        GroupDetail sel = AppState.getInstance().getSelectedGroup();
                        if (sel != null && sel.getId() == groupId) {
                            AppState.getInstance().setSelectedGroup(null);
                            AppState.getInstance().setSelectedChannel(null);
                        }
                        ConversationItem conv = AppState.getInstance().getSelectedConversation();
                        if (conv != null && "GROUP".equalsIgnoreCase(conv.getContextType())
                                && conv.getGroupId() == groupId) {
                            AppState.getInstance().setSelectedConversation(null);
                        }
                        b.handleGroupMembershipChanged();
                    }
                    case GROUP_MEMBER_LEFT -> {
                        Consumer<Boolean> cbKick = b.getAndClearPendingKickResult();
                        if (cbKick != null) cbKick.accept(true);
                        b.handleGroupMembershipChanged();
                    }
                    case GROUP_INVITE_RESP -> {
                        int groupId = p.path("groupId").asInt();
                        AppState.getInstance().addNotification("GROUP_INVITE", "Group invitation",
                                "You were added to a group", "GROUP", groupId);
                        b.handleGroupMembershipChanged();
                    }
                    case GROUP_JOIN_REQUEST_NOTIFY -> {
                        int groupId = p.path("groupId").asInt(0);
                        int userId = p.path("userId").asInt(0);
                        boolean cancelled = p.path("cancelled").asBoolean(false);
                        if (p.has("pendingTotal")) {
                            AppState.getInstance().setPendingGroupJoinRequestCount(p.path("pendingTotal").asInt(0));
                        } else if (!cancelled) {
                            AppState.getInstance().setPendingGroupJoinRequestCount(
                                    AppState.getInstance().getPendingGroupJoinRequestCount() + 1);
                        }
                        if (cancelled) {
                            AppState.getInstance().removeNotifications("JOIN_REQUEST", groupId, userId);
                        } else {
                            String groupName = p.path("groupName").asText("your group");
                            String name = p.path("displayName").asText(p.path("username").asText("Someone"));
                            AppState.getInstance().addNotification("JOIN_REQUEST", "Join request",
                                    name + " wants to join " + groupName, "GROUP", groupId, userId);
                        }
                    }
                    case CHAT_HISTORY_RESP -> {
                        Consumer<List<ChatMessage>> cb = b.getAndClearPendingChatHistory();
                        if (cb != null && p.has("messages")) {
                            List<ChatMessage> history = JsonUtil.treeToValue(
                                    p.get("messages"), new TypeReference<List<ChatMessage>>() {});
                            cb.accept(history);
                            int peerLastRead = p.path("peerLastReadMessageId").asInt(0);
                            if (peerLastRead > 0) {
                                String ctxType = p.path("type").asText("DM");
                                int ctxId = p.path("contextId").asInt(0);
                                int actorId = "DM".equalsIgnoreCase(ctxType) ? ctxId : 0;
                                ReadReceipt initial = new ReadReceipt(ctxType, ctxId, actorId, peerLastRead, null);
                                for (Consumer<ReadReceipt> l : b.getReadReceiptListeners()) l.accept(initial);
                            }
                        }
                    }
                    case TYPING_START, TYPING_STOP -> {
                        TypingStatus ts = JsonUtil.treeToValue(p, TypingStatus.class);
                        if (ts != null) {
                            ts.setTyping(msg.getType() == edu.vku.lancord.common.protocol.MessageType.TYPING_START);
                            for (Consumer<TypingStatus> l : b.getTypingListeners()) l.accept(ts);
                        }
                    }
                    case MESSAGE_REACTION_NOTIFY -> {
                        int msgId = p.path("messageId").asInt(0);
                        if (msgId > 0 && p.has("reactions")) {
                            List<MessageReaction> reactions = JsonUtil.treeToValue(
                                    p.get("reactions"), new TypeReference<List<MessageReaction>>() {});
                            for (var l : b.getReactionListeners()) l.accept(msgId, reactions);

                            User me = AppState.getInstance().getCurrentUser();
                            boolean added = p.path("added").asBoolean(false);
                            int senderId = p.path("senderId").asInt(0);
                            int reactorId = p.path("reactorId").asInt(0);
                            if (added && me != null && senderId == me.getId() && reactorId > 0 && reactorId != me.getId()) {
                                String reactorName = p.path("reactorName").asText("Someone");
                                String rx = p.path("reaction").asText("");
                                String ctxType = p.path("contextType").asText("DM");
                                int ctxId = p.path("contextId").asInt(0);
                                int notifCtxId = "DM".equalsIgnoreCase(ctxType) ? reactorId : ctxId;
                                AppState.getInstance().addNotification("REACTION", reactorName,
                                        "Đã thả " + reactionLabel(rx) + " vào tin nhắn của bạn",
                                        ctxType, notifCtxId);
                            }
                        }
                    }
                    case GROUP_JOIN_REQUESTS_RESP -> {
                        int groupId = p.path("groupId").asInt(0);
                        boolean isPush = p.path("push").asBoolean(false);
                        List<JoinRequestItem> requests = p.has("requests")
                                ? JsonUtil.treeToValue(p.get("requests"), new TypeReference<List<JoinRequestItem>>() {})
                                : List.of();
                        if (!isPush) {
                            Consumer<List<JoinRequestItem>> cb = b.getAndClearPendingJoinRequests();
                            if (cb != null) {
                                cb.accept(requests);
                            }
                        } else {
                            Consumer<Boolean> cbDecide = b.getAndClearPendingJoinDecisionResult();
                            if (cbDecide != null) {
                                cbDecide.accept(true);
                            }
                        }
                        if (groupId > 0) {
                            b.handleJoinRequestsUpdated(groupId, requests);
                        }
                    }
                    case CHANNEL_LIST_RESP -> {
                        int groupId = p.path("groupId").asInt();
                        if (p.has("channels")) {
                            List<ChannelItem> channels = JsonUtil.treeToValue(
                                    p.get("channels"), new TypeReference<List<ChannelItem>>() {});
                            GroupDetail sel = AppState.getInstance().getSelectedGroup();
                            if (sel != null && sel.getId() == groupId) {
                                sel.setChannels(channels);
                            }
                            b.handleChannelListUpdated(groupId, channels);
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
                        b.handleGroupMembershipChanged();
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
                        User me = AppState.getInstance().getCurrentUser();
                        if (p.isArray()) {
                            for (JsonNode n : p) {
                                if (!n.has("id")) continue;
                                int uid = n.get("id").asInt();
                                online.add(uid);
                                String dn = n.hasNonNull("displayName") ? n.get("displayName").asText()
                                        : (n.hasNonNull("username") ? n.get("username").asText() : null);
                                String ap = n.hasNonNull("avatarPath") ? n.get("avatarPath").asText() : null;
                                AvatarRegistry.updateUser(uid, dn, ap);

                                for (ConversationItem c : AppState.getInstance().getConversations()) {
                                    if ("DM".equalsIgnoreCase(c.getContextType()) && c.getContextId() == uid) {
                                        if (ap != null) c.setAvatarPath(ap);
                                        if (dn != null && !dn.isBlank()) c.setTitle(dn);
                                        c.setOnline(true);
                                    }
                                }
                                if (me != null && uid == me.getId()) {
                                    if (ap != null) me.setAvatarPath(ap);
                                    if (dn != null && !dn.isBlank()) me.setDisplayName(dn);
                                }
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
                        if (cb != null) {
                            GroupDetail detail = p.has("group")
                                    ? JsonUtil.treeToValue(p.get("group"), GroupDetail.class)
                                    : null;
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
                        String status = p.hasNonNull("status") ? p.get("status").asText("JOINED") : "JOINED";
                        if (cb != null) {
                            cb.accept(status);
                        }
                        if ("JOINED".equalsIgnoreCase(status)) {
                            b.handleGroupMembershipChanged();
                        }
                    }
                    case ROOM_STATE -> {
                        JsonNode rsn = p.has("roomState") ? p.get("roomState") : p;
                        RoomState rs = JsonUtil.treeToValue(rsn, RoomState.class);
                        int chId = p.path("channelId").asInt(rs != null ? rs.getChannelId() : 0);
                        List<String> peerIps = null;
                        if (p.has("peerIps") && p.get("peerIps").isArray()) {
                            peerIps = new java.util.ArrayList<>();
                            for (JsonNode ipNode : p.get("peerIps")) {
                                if (ipNode.isTextual()) {
                                    peerIps.add(ipNode.asText());
                                }
                            }
                        }
                        if (p.hasNonNull("multicastIp")) {
                            String ip = p.get("multicastIp").asText();
                            String mediaKey = p.path("mediaKey").asText(null);
                            // Chỉ lấy senderId của chính mình (tránh bị broadcast join của người khác ghi đè!).
                            int mySid = 0;
                            User me = AppState.getInstance().getCurrentUser();
                            if (me != null && rs != null && rs.getParticipants() != null) {
                                for (RoomParticipant part : rs.getParticipants()) {
                                    if (part.getUserId() == me.getId()) {
                                        mySid = part.getSenderId();
                                        break;
                                    }
                                }
                            }
                            if (mySid > 0) {
                                edu.vku.lancord.client.ui.v2.media.MediaEngine.get().setRoomTransport(chId, ip, mySid, mediaKey, peerIps);
                            } else if (rs != null && p.has("senderId") && edu.vku.lancord.client.ui.v2.media.MediaEngine.get().getMyRoomSenderId() == 0) {
                                int fallbackSid = p.path("senderId").asInt(0);
                                if (fallbackSid > 0) {
                                    edu.vku.lancord.client.ui.v2.media.MediaEngine.get().setRoomTransport(chId, ip, fallbackSid, mediaKey, peerIps);
                                }
                            }
                        } else if (peerIps != null && chId > 0) {
                            edu.vku.lancord.client.ui.v2.media.MediaEngine.get().updateRoomPeerIps(chId, peerIps);
                        }
                        if (p.hasNonNull("multicastIp")) {
                            Consumer<RoomState> cb = b.getAndClearPendingRoomState();
                            if (cb != null) cb.accept(rs);
                        }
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
                    case CALL_REJECTED -> {
                        String receiverName = p.path("receiverName").asText("User");
                        b.handleCallRejected(receiverName);
                    }
                    case STREAM_STARTED -> {
                        StreamInfo info = new StreamInfo();
                        info.channelId = p.path("channelId").asInt();
                        info.groupId = p.path("groupId").asInt();
                        info.multicastIp = p.path("multicastIp").asText("");
                        info.multicastPort = p.path("multicastPort").asInt(9999);
                        info.mediaKey = p.path("mediaKey").asText(null);
                        info.senderId = p.path("senderId").asInt();
                        info.userId = p.path("userId").asInt();
                        info.otherUserId = p.path("otherUserId").asInt();
                        info.peerIp = p.path("peerIp").asText(null);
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
                        Consumer<Boolean> errFriendResp = b.getAndClearPendingFriendRespondResult();
                        if (errFriendResp != null) {
                            errFriendResp.accept(false);
                            edu.vku.lancord.client.ui.v2.components.ToastLayer.show(
                                    edu.vku.lancord.client.ui.v2.components.Toast.Kind.ERROR, "Friend request", err);
                            break;
                        }
                        NetworkBackend.PendingFriendSend errFriendSend = b.getAndClearPendingFriendSend();
                        if (errFriendSend != null) {
                            AppState.getInstance().getOutgoingFriendRequestIds().remove(errFriendSend.userId());
                            if (errFriendSend.onError() != null) {
                                errFriendSend.onError().accept(err);
                            } else if (errFriendSend.done() != null) {
                                errFriendSend.done().accept(false);
                            }
                            break;
                        }
                        Consumer<Boolean> errKick = b.getAndClearPendingKickResult();
                        if (errKick != null) {
                            errKick.accept(false);
                            edu.vku.lancord.client.ui.v2.components.ToastLayer.show(
                                    edu.vku.lancord.client.ui.v2.components.Toast.Kind.ERROR, "Group", err);
                            break;
                        }
                        Consumer<Boolean> errJoinDecide = b.getAndClearPendingJoinDecisionResult();
                        if (errJoinDecide != null) {
                            errJoinDecide.accept(false);
                            edu.vku.lancord.client.ui.v2.components.ToastLayer.show(
                                    edu.vku.lancord.client.ui.v2.components.Toast.Kind.ERROR, "Join request", err);
                            break;
                        }
                        Consumer<String> errGroupJoin = b.getAndClearPendingGroupJoin();
                        if (errGroupJoin != null) {
                            errGroupJoin.accept("ERROR:" + err);
                            break;
                        }
                        Consumer<GroupDetail> errCreateGroup = b.getAndClearPendingCreateGroup();
                        if (errCreateGroup != null) {
                            errCreateGroup.accept(null);
                            edu.vku.lancord.client.ui.v2.components.ToastLayer.show(
                                    edu.vku.lancord.client.ui.v2.components.Toast.Kind.ERROR, "Create group", err);
                            break;
                        }
                        Consumer<ChannelItem> errCreateCh = b.getAndClearPendingChannelCreated();
                        if (errCreateCh != null) {
                            errCreateCh.accept(null);
                            edu.vku.lancord.client.ui.v2.components.ToastLayer.show(
                                    edu.vku.lancord.client.ui.v2.components.Toast.Kind.ERROR, "Channel", err);
                            break;
                        }
                        Consumer<RoomState> errRoom = b.getAndClearPendingRoomState();
                        if (errRoom != null) {
                            errRoom.accept(null);
                            edu.vku.lancord.client.ui.v2.components.ToastLayer.show(
                                    edu.vku.lancord.client.ui.v2.components.Toast.Kind.ERROR, "Room", err);
                            break;
                        }
                        Consumer<GroupDetail> errDetail = b.getAndClearPendingGroupDetail();
                        if (errDetail != null) {
                            errDetail.accept(null);
                            edu.vku.lancord.client.ui.v2.components.ToastLayer.show(
                                    edu.vku.lancord.client.ui.v2.components.Toast.Kind.ERROR, "Group", err);
                            break;
                        }
                        Consumer<String> errAvatar = b.getAndClearPendingAvatarError();
                        if (errAvatar != null) {
                            b.getAndClearPendingAvatarDone();
                            errAvatar.accept(err);
                            break;
                        }
                        Consumer<String> errLogin = b.getAndClearPendingLoginError();
                        if (errLogin != null) {
                            b.getAndClearPendingLoginSuccess();
                            errLogin.accept(err);
                        } else {
                            Consumer<String> errProfile = b.getAndClearPendingProfileError();
                            if (errProfile != null) {
                                b.getAndClearPendingProfileSuccess();
                                errProfile.accept(err);
                            } else {
                                Consumer<String> errOtp = b.getAndClearPendingOtpError();
                                b.getAndClearPendingCurrentEmailVerified();
                                if (errOtp != null) {
                                    b.getAndClearPendingOtpSent();
                                    errOtp.accept(err);
                                } else {
                                    edu.vku.lancord.client.ui.v2.components.ToastLayer.show(
                                            edu.vku.lancord.client.ui.v2.components.Toast.Kind.ERROR, "Server", err);
                                }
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

    private static String reactionLabel(String key) {
        if (key == null) return "cảm xúc";
        return switch (key.toUpperCase()) {
            case "HEART" -> "❤️ Tim";
            case "HAHA" -> "😄 Haha";
            case "ANGRY" -> "😡 Giận dữ";
            case "SAD" -> "😢 Buồn";
            default -> key;
        };
    }
}
