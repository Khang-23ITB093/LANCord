package edu.vku.lancord.server.core;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import edu.vku.lancord.common.model.*;
import edu.vku.lancord.common.protocol.JsonUtil;
import edu.vku.lancord.common.protocol.Message;
import edu.vku.lancord.common.protocol.MessageType;
import edu.vku.lancord.server.db.ChannelRepo;
import edu.vku.lancord.server.db.ConversationReadRepo;
import edu.vku.lancord.server.db.FileRepo;
import edu.vku.lancord.server.db.GroupRepo;
import edu.vku.lancord.server.db.MessageRepo;
import edu.vku.lancord.server.db.ProfileRepo;
import edu.vku.lancord.server.db.ReactionRepo;
import edu.vku.lancord.server.db.UserRepo;
import edu.vku.lancord.server.observe.EventKind;
import edu.vku.lancord.server.observe.ServerEventBus;

import java.io.*;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class ClientHandler implements Runnable {
    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;
    /** volatile: cửa sổ console đọc tên user từ FX thread trong khi thread mạng này ghi. */
    private volatile User user;

    public static final String STORAGE_DIR = "server_storage/";

    /** Chặn 1 dòng JSON khổng lồ làm phình heap server (chunk upload 512 KiB ~ 700 KB base64). */
    private static final int MAX_LINE_CHARS = 12 * 1024 * 1024;

    /** Nội dung tin nhắn hiện trên log của server console bị cắt còn 120 ký tự. */
    private static final int PREVIEW_LIMIT = 120;

    private final long connectedAt = System.currentTimeMillis();
    private final String remoteAddress;

    public ClientHandler(Socket socket) {
        this.socket = socket;
        this.remoteAddress = (socket == null || socket.getInetAddress() == null)
                ? "?" : socket.getInetAddress().getHostAddress();
        try {
            // UTF-8 tường minh ở cả 2 chiều.
            in = new BufferedReader(new InputStreamReader(socket.getInputStream(), JsonUtil.CHARSET));
            out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), JsonUtil.CHARSET), true);
            // Ensure storage dir exists
            Files.createDirectories(Paths.get(STORAGE_DIR));
        } catch (IOException e) {
            System.err.println("[ClientHandler] Không mở được luồng socket: " + e.getMessage());
        }
    }

    public User getUser() {
        return user;
    }

    /** IP của client — hiện ở bảng "Đang online" của server console. */
    public String getRemoteAddress() {
        return remoteAddress;
    }

    /** Thời điểm mở socket (ms) — console dùng để tính thời lượng kết nối. */
    public long getConnectedAt() {
        return connectedAt;
    }

    @Override
    public void run() {
        try {
            String line;
            while ((line = in.readLine()) != null) {
                if (line.length() > MAX_LINE_CHARS) {
                    sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Message quá lớn")));
                    break;
                }
                Message msg = JsonUtil.deserialize(line);
                if (msg.getType() == null) {
                    // Frame có enum lạ (hai máy lệch bản build) → bỏ qua, không giết phiên.
                    continue;
                }
                handleMessage(msg);
            }
        } catch (Exception e) {
            System.err.println("[ClientHandler] Ngắt kết nối user="
                    + (user == null ? "chưa đăng nhập" : user.getUsername()) + ": " + e);
        } finally {
            if (user != null) {
                // Truyền handler để chỉ xoá đúng phiên này: phiên mới của cùng user (sau khi server
                // restart) không được bị xoá nhầm bởi thread cũ đang kết thúc.
                ServerManager.removeUser(user.getId(), this);
            }
            closeQuietly();
        }
    }

    public synchronized void sendMessage(Message message) {
        try {
            out.println(JsonUtil.serialize(message));
            if (out.checkError()) {
                throw new IOException("socket đã đóng khi ghi");
            }
        } catch (Exception e) {
            System.err.println("[ClientHandler] Gửi thất bại cho user=" + displayName() + ": " + e.getMessage());
            // Server đang dừng thì lỗi ghi là bình thường → chỉ báo sự kiện khi phiên còn sống.
            if (socket != null && !socket.isClosed()) {
                ServerEventBus.publish(EventKind.SEND_FAIL, displayName(), e.getMessage());
            }
            closeQuietly();
        }
    }

    /** Đóng socket không ném lỗi — dùng khi client chết hoặc bị session mới thay thế. */
    public void closeQuietly() {
        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException e) {
            System.err.println("[ClientHandler] Lỗi đóng socket: " + e.getMessage());
        }
    }

    private void handleMessage(Message msg) {
        try {
            JsonNode payload = msg.getPayload();
            // Chưa đăng nhập thì chỉ được LOGIN/REGISTER; mọi thao tác khác cần danh tính.
            boolean allowedBeforeLogin = msg.getType() == MessageType.LOGIN
                    || msg.getType() == MessageType.REGISTER
                    || msg.getType() == MessageType.FORGOT_PASSWORD_REQ
                    || msg.getType() == MessageType.FORGOT_PASSWORD_VERIFY;
            if (user == null && !allowedBeforeLogin) {
                sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Chưa đăng nhập")));
                return;
            }
            switch (msg.getType()) {
                case LOGIN:
                    handleLogin(payload);
                    break;
                case REGISTER:
                    handleRegister(payload);
                    break;
                case CREATE_GROUP:
                    handleCreateGroup(payload);
                    break;
                case GROUP_INVITE:
                    handleGroupInvite(payload);
                    break;
                case CREATE_CHANNEL:
                    handleCreateChannel(payload);
                    break;
                case SEND_DM:
                case SEND_GROUP_MSG:
                    handleChatMessage(msg.getType(), payload);
                    break;
                case UPLOAD_FILE_INIT:
                    handleUploadInit(payload);
                    break;
                case FILE_CHUNK:
                    handleFileChunk(payload);
                    break;
                case DOWNLOAD_FILE_REQ:
                    handleDownloadReq(payload);
                    break;
                case STREAM_START:
                    handleStreamStart(payload);
                    break;
                case STREAM_STOP:
                    handleStreamStop(payload);
                    break;
                case CALL_REQUEST:
                    handleCallRequest(payload);
                    break;
                case CALL_ACCEPT:
                    handleCallAccept(payload);
                    break;
                case CALL_REJECT:
                    handleCallReject(payload);
                    break;
                case GET_CHAT_HISTORY:
                    handleGetChatHistory(payload);
                    break;
                case GET_FILES_IN_CONTEXT:
                    handleGetFilesInContext(payload);
                    break;
                case PROFILE_UPDATE:
                    AccountHandler.handleProfileUpdate(this, payload);
                    break;
                case EMAIL_BIND_REQ:
                    AccountHandler.handleEmailBindReq(this, payload);
                    break;
                case EMAIL_BIND_VERIFY:
                    AccountHandler.handleEmailBindVerify(this, payload);
                    break;
                case PASSWORD_CHANGE_REQ:
                    AccountHandler.handlePasswordChangeReq(this, payload);
                    break;
                case PASSWORD_CHANGE_VERIFY:
                    AccountHandler.handlePasswordChangeVerify(this, payload);
                    break;
                case FORGOT_PASSWORD_REQ:
                    AccountHandler.handleForgotPasswordReq(this, payload);
                    break;
                case FORGOT_PASSWORD_VERIFY:
                    AccountHandler.handleForgotPasswordVerify(this, payload);
                    break;
                case AVATAR_SET:
                    AccountHandler.handleAvatarSet(this, payload);
                    break;
                case USER_SEARCH_REQ:
                    FriendHandler.handleUserSearch(this, payload);
                    break;
                case FRIEND_REQUEST_SEND:
                    FriendHandler.handleFriendRequestSend(this, payload);
                    break;
                case FRIEND_RESPOND:
                    FriendHandler.handleFriendRespond(this, payload);
                    break;
                case FRIEND_LIST_REQ:
                    FriendHandler.handleFriendList(this, payload);
                    break;
                case GET_CONVERSATIONS:
                    ConversationHandler.handleGetConversations(this, payload);
                    break;
                case MARK_READ:
                    ConversationHandler.handleMarkRead(this, payload);
                    break;
                case GROUP_SEARCH_REQ:
                    GroupHandler.handleGroupSearch(this, payload);
                    break;
                case GROUP_DETAIL_REQ:
                    GroupHandler.handleGroupDetail(this, payload);
                    break;
                case GROUP_JOIN_REQ:
                    GroupHandler.handleGroupJoin(this, payload);
                    break;
                case GROUP_JOIN_DECISION:
                    GroupHandler.handleGroupJoinDecision(this, payload);
                    break;
                case GROUP_MEMBERS_REQ:
                    GroupHandler.handleGroupMembers(this, payload);
                    break;
                case GROUP_KICK:
                    GroupHandler.handleGroupKick(this, payload);
                    break;
                case GROUP_LEAVE:
                    GroupHandler.handleGroupLeave(this, payload);
                    break;
                case GROUP_SETTINGS_UPDATE:
                    GroupHandler.handleGroupSettingsUpdate(this, payload);
                    break;
                case GROUP_JOIN_REQUESTS_REQ:
                    GroupHandler.handleJoinRequests(this, payload);
                    break;
                case CHANNEL_LIST_REQ:
                    GroupHandler.handleChannelList(this, payload);
                    break;
                case CHANNEL_CREATE:
                    GroupHandler.handleChannelCreate(this, payload);
                    break;
                case ROOM_JOIN:
                    GroupHandler.handleRoomJoin(this, payload);
                    break;
                case ROOM_LEAVE:
                    GroupHandler.handleRoomLeave(this, payload);
                    break;
                case ROOM_MEDIA_UPDATE:
                    GroupHandler.handleRoomMediaUpdate(this, payload);
                    break;
                case TYPING_START:
                    handleTyping(true, payload);
                    break;
                case TYPING_STOP:
                    handleTyping(false, payload);
                    break;
                case MESSAGE_REACTION_REQ:
                    handleMessageReaction(payload);
                    break;
                default:
                    ServerEventBus.publish(EventKind.UNKNOWN_MESSAGE, displayName(), "type=" + msg.getType());
            }
        } catch (Exception e) {
            // Không dùng printStackTrace: log kèm ngữ cảnh để console thấy được nguyên nhân.
            ServerEventBus.publish(EventKind.INTERNAL_ERROR, displayName(),
                    "type=" + msg.getType() + " · " + e);
            sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Internal server error")));
        }
    }

    private void handleLogin(JsonNode payload) throws Exception {
        String username = payload.get("username").asText();
        String password = payload.get("password").asText();
        User u = UserRepo.findByUsername(username);

        if (u == null || !org.mindrot.jbcrypt.BCrypt.checkpw(password, u.getPasswordHash())) {
            ServerEventBus.publish(EventKind.LOGIN_FAIL, username,
                    "sai mật khẩu hoặc không tồn tại · " + remoteAddress);
            sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Invalid username or password")));
            return;
        }

        this.user = u;
        if (ServerManager.registerUser(u, this)) {
            ServerEventBus.publish(EventKind.LOGIN_OK, u.getUsername(), "#" + u.getId() + " · " + remoteAddress);
            ProfileView profile = ProfileRepo.getProfile(u.getId());
            sendMessage(new Message(MessageType.LOGIN_RESP, JsonUtil.valueToTree(profile != null ? profile : u)));
            ConversationHandler.pushConversationsAndUnread(this);
        } else {
            ServerEventBus.publish(EventKind.LOGIN_FAIL, u.getUsername(), "server không nhận phiên mới");
            this.user = null;
            sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("User already online")));
        }
    }

    private void handleRegister(JsonNode payload) throws Exception {
        String username = payload.get("username").asText();
        String password = payload.get("password").asText();
        
        User existingUser = UserRepo.findByUsername(username);
        if (existingUser != null) {
            ServerEventBus.publish(EventKind.REGISTER_FAIL, username, "tên đã tồn tại");
            sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Username already exists")));
            return;
        }
        
        String passwordHash = org.mindrot.jbcrypt.BCrypt.hashpw(password, org.mindrot.jbcrypt.BCrypt.gensalt());
        User u = UserRepo.createUser(username, passwordHash);
        
        if (u != null) {
            ServerEventBus.publish(EventKind.REGISTER_OK, username, "#" + u.getId() + " · " + remoteAddress);
            sendMessage(new Message(MessageType.REGISTER_RESP, JsonUtil.valueToTree(u)));
        } else {
            ServerEventBus.publish(EventKind.REGISTER_FAIL, username, "không tạo được user trong DB");
            sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Failed to create user")));
        }
    }

    private void handleCreateGroup(JsonNode payload) throws Exception {
        String name = payload.path("name").asText("").trim();
        if (name.isEmpty() || name.length() > 100) {
            sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Group name must be 1–100 characters")));
            return;
        }
        Group group = GroupRepo.createGroup(name, user.getId());
        if (group == null) {
            sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Cannot create group")));
            return;
        }

        // Payload mới (UI v2) có thêm mô tả + chính sách join + cờ public.
        String description = payload.path("description").asText(null);
        String joinPolicy = payload.path("joinPolicy").asText("OPEN");
        boolean isPublic = payload.path("isPublic").asBoolean(true);
        GroupRepo.updateGroupSettings(group.getId(), name, description, joinPolicy, isPublic, null);

        sendMessage(new Message(MessageType.CREATE_GROUP_RESP, JsonUtil.valueToTree(group)));
    }

    private void handleGroupInvite(JsonNode payload) throws Exception {
        int groupId = payload.get("groupId").asInt();
        int userId = payload.get("userId").asInt();
        GroupRepo.addUserToGroup(groupId, userId);
        
        // Notify the invited user if online
        ObjectNode notifyNode = JsonUtil.valueToTree(new Object()).deepCopy();
        notifyNode.put("groupId", groupId);
        ServerManager.sendToUser(userId, new Message(MessageType.GROUP_INVITE_RESP, notifyNode));
    }

    private void handleCreateChannel(JsonNode payload) throws Exception {
        int groupId = payload.get("groupId").asInt();
        String name = payload.get("name").asText();
        Channel channel = GroupRepo.createChannel(groupId, name);
        
        List<Integer> members = GroupRepo.getGroupMembers(groupId);
        ServerManager.sendToUsers(members, new Message(MessageType.CREATE_CHANNEL_RESP, JsonUtil.valueToTree(channel)));
    }

    private void handleChatMessage(MessageType type, JsonNode payload) throws Exception {
        int receiverId = payload.get("receiverId").asInt();
        String content = payload.get("content").asText();
        String t = type == MessageType.SEND_DM ? "DM" : "GROUP";
        String kind = payload.hasNonNull("kind") ? payload.get("kind").asText("TEXT") : "TEXT";
        
        ChatMessage chatMsg = MessageRepo.saveMessage(user.getId(), t, receiverId, content, kind);
        chatMsg.setSenderName(user.getUsername());
        chatMsg.setSenderDisplayName(user.getDisplayName());
        chatMsg.setSenderAvatarPath(user.getAvatarPath());
        ServerManager.clearTyping(user.getId(), t, receiverId);

        String target = type == MessageType.SEND_DM ? "#" + receiverId : "nhóm #" + receiverId;
        ServerEventBus.publish(type == MessageType.SEND_DM ? EventKind.CHAT_DM : EventKind.CHAT_GROUP,
                user.getUsername(), "→ " + target + ": " + preview(content));
        
        Message notifyMsg = new Message(MessageType.NEW_MESSAGE_NOTIFY, JsonUtil.valueToTree(chatMsg));
        
        if (type == MessageType.SEND_DM) {
            ServerManager.sendToUser(receiverId, notifyMsg);
            // Send back to sender too
            sendMessage(notifyMsg);
            ConversationHandler.onNewMessageSent(user.getId(), "DM", receiverId, chatMsg.getId());
        } else {
            if (receiverId == 1) { // General Channel
                ServerManager.broadcast(notifyMsg);
            } else {
                // Với tin nhắn GROUP, receiverId là channel_id -> cần tra group_id từ ChannelRepo.
                ChannelItem channel = ChannelRepo.getChannel(receiverId);
                int targetGroupId = (channel != null && channel.getGroupId() > 0) ? channel.getGroupId() : receiverId;
                if (targetGroupId == 1) {
                    ServerManager.broadcast(notifyMsg);
                } else {
                    List<Integer> members = GroupRepo.getGroupMembers(targetGroupId);
                    ServerManager.sendToUsers(members, notifyMsg);
                    if (!members.contains(user.getId())) {
                        sendMessage(notifyMsg);
                    }
                }
            }
        }
    }

    // Simplified File Transfer handling (In Phase 1, server receives chunks and writes to disk)
    private void handleUploadInit(JsonNode payload) throws Exception {
        String originalName = payload.get("filename").asText();
        long fileSize = payload.get("size").asLong();
        String contextType = payload.get("contextType").asText();
        int contextId = payload.get("contextId").asInt();

        if (fileSize > FileRepo.MAX_FILE_SIZE) {
            ServerEventBus.publish(EventKind.FILE_UPLOAD_START, user.getUsername(),
                    originalName + " · " + humanSize(fileSize) + " · TỪ CHỐI: quá "
                            + (FileRepo.MAX_FILE_SIZE / (1024 * 1024)) + " MB");
            sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("File vuot gioi han " + (FileRepo.MAX_FILE_SIZE / (1024 * 1024)) + " MB")));
            return;
        }

        String storedName = UUID.randomUUID().toString() + "_" + originalName;
        FileMetadata meta = FileRepo.saveFileMetadata(user.getId(), contextType, contextId, originalName, storedName, fileSize);
        meta.setUploaderName(user.getUsername());

        ServerEventBus.publish(EventKind.FILE_UPLOAD_START, user.getUsername(),
                originalName + " · " + humanSize(fileSize) + " · " + contextType + " #" + contextId);
        sendMessage(new Message(MessageType.UPLOAD_FILE_RESP, JsonUtil.valueToTree(meta)));
    }

    private void handleFileChunk(JsonNode payload) throws Exception {
        int fileId = payload.get("fileId").asInt();
        byte[] chunk = payload.get("chunk").binaryValue(); // Base64 decoded automatically by Jackson

        FileMetadata meta = FileRepo.getFileMetadata(fileId);
        if (meta != null) {
            Path path = Paths.get(STORAGE_DIR, meta.getStoredName());
            if (path.getParent() != null && !Files.exists(path.getParent())) {
                Files.createDirectories(path.getParent());
            }
            Files.write(path, chunk, StandardOpenOption.CREATE, StandardOpenOption.APPEND);

            if (Files.size(path) >= meta.getFileSize()) {
                // Re-fetch to include uploaderName from DB join
                meta = FileRepo.getFileMetadata(fileId);
                // Không phát sự kiện cho từng chunk: 5 MB = 10 chunk × N client sẽ làm nghẽn UI.
                ServerEventBus.publish(EventKind.FILE_UPLOAD_DONE, user.getUsername(),
                        meta.getOriginalName() + " · " + humanSize(meta.getFileSize()));
                ObjectNode notifyNode = (ObjectNode) JsonUtil.valueToTree(meta);

                // Send FILE_UPLOAD_COMPLETE back to uploader
                sendMessage(new Message(MessageType.FILE_UPLOAD_COMPLETE, notifyNode));

                // Broadcast FILE_UPLOAD_NOTIFY to others in the conversation
                Message notifyMsg = new Message(MessageType.FILE_UPLOAD_NOTIFY, notifyNode);
                if (meta.getContextType().equals("DM")) {
                    ServerManager.sendToUser(meta.getContextId(), notifyMsg);
                } else {
                    if (meta.getContextId() == 1) { // General Channel
                        ServerManager.broadcastExcluding(user.getId(), notifyMsg);
                    } else {
                        ChannelItem channel = ChannelRepo.getChannel(meta.getContextId());
                        int targetGroupId = (channel != null && channel.getGroupId() > 0)
                                ? channel.getGroupId() : meta.getContextId();
                        if (targetGroupId == 1) {
                            ServerManager.broadcastExcluding(user.getId(), notifyMsg);
                        } else {
                            List<Integer> members = GroupRepo.getGroupMembers(targetGroupId);
                            // Exclude uploader from notify (they already got FILE_UPLOAD_COMPLETE)
                            for (int memberId : members) {
                                if (memberId != user.getId()) {
                                    ServerManager.sendToUser(memberId, notifyMsg);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private void handleDownloadReq(JsonNode payload) throws Exception {
        int fileId = payload.get("fileId").asInt();
        FileMetadata meta = FileRepo.getFileMetadata(fileId);
        if (meta != null) {
            Path path = Paths.get(STORAGE_DIR, meta.getStoredName());
            if (Files.exists(path)) {
                // Read and send in chunks (simplified: send whole file in one chunk for phase 1 demo, or small chunks)
                byte[] data = Files.readAllBytes(path);
                ServerEventBus.publish(EventKind.FILE_DOWNLOAD, user.getUsername(),
                        meta.getOriginalName() + " · " + humanSize(data.length));
                ObjectNode respNode = (ObjectNode) JsonUtil.valueToTree(meta);
                respNode.put("data", data);
                sendMessage(new Message(MessageType.DOWNLOAD_FILE_RESP, respNode));
            }
        }
    }

    private void handleStreamStart(JsonNode payload) throws Exception {
        int channelId = payload.get("channelId").asInt();
        int groupId = payload.get("groupId").asInt();
        
        String ip = ServerManager.getMulticastIpForChannel(channelId);
        int port = 9999;
        byte senderId = ServerManager.assignSenderId(channelId, user.getId());
        
        ServerManager.addActiveStreamer(channelId, senderId, user.getUsername());
        Map<Byte, String> streamers = ServerManager.getActiveStreamers(channelId);
        
        ObjectNode notifyNode = JsonUtil.createObjectNode();
        notifyNode.put("channelId", channelId);
        notifyNode.put("groupId", groupId);
        notifyNode.put("multicastIp", ip);
        notifyNode.put("multicastPort", port);
        notifyNode.put("senderId", senderId);
        notifyNode.put("userId", user.getId());
        notifyNode.set("streamerNames", JsonUtil.valueToTree(streamers));
        
        List<Integer> members = GroupRepo.getGroupMembers(groupId);
        // Ensure streamer gets notified even if not in members list (though they usually are)
        if (!members.contains(user.getId())) {
            members.add(user.getId());
        }

        ServerEventBus.publish(EventKind.LIVE_START, user.getUsername(),
                "nhóm #" + groupId + " · kênh #" + channelId + " · " + ip + ":" + port + " · senderId " + senderId);
        
        Message startMsg = new Message(MessageType.STREAM_STARTED, notifyNode);
        if (groupId == 1) { // General Channel
            ServerManager.broadcast(startMsg);
        } else {
            ServerManager.sendToUsers(members, startMsg);
        }
    }

    private void handleStreamStop(JsonNode payload) throws Exception {
        int channelId = payload.get("channelId").asInt();
        int groupId = payload.get("groupId").asInt();
        byte senderId = (byte) payload.get("senderId").asInt();
        String contextType = payload.has("contextType") ? payload.get("contextType").asText() : "GROUP";
        
        ServerManager.removeActiveStreamer(channelId, senderId);

        ServerEventBus.publish(EventKind.LIVE_STOP, user.getUsername(),
                "kênh #" + channelId + " · senderId " + senderId);
        
        ObjectNode notifyNode = JsonUtil.createObjectNode();
        notifyNode.put("channelId", channelId);
        notifyNode.put("groupId", groupId);
        notifyNode.put("senderId", senderId);
        
        Message msg = new Message(MessageType.STREAM_STOPPED, notifyNode);
        
        if ("DM".equals(contextType)) {
            if (groupId > 0) {
                ServerManager.sendToUser(groupId, msg);
            }
            if (!ServerManager.isStreamActive(channelId)) {
                ServerManager.releaseMulticastIpForChannel(channelId);
            }
        } else {
            if (groupId == 1) { // General Channel
                ServerManager.broadcast(msg);
            } else {
                List<Integer> members = GroupRepo.getGroupMembers(groupId);
                ServerManager.sendToUsers(members, msg);
            }
        }
    }

    private void handleCallRequest(JsonNode payload) throws Exception {
        int receiverId = payload.get("receiverId").asInt();
        boolean withVideo = payload.has("withVideo") && payload.get("withVideo").asBoolean();

        ServerEventBus.publish(EventKind.CALL_REQUEST, user.getUsername(),
                "→ #" + receiverId + (withVideo ? " (video)" : " (thoại)"));

        ObjectNode notifyNode = JsonUtil.createObjectNode();
        notifyNode.put("callerId", user.getId());
        notifyNode.put("callerName", user.getUsername());
        notifyNode.put("withVideo", withVideo);
        
        ServerManager.sendToUser(receiverId, new Message(MessageType.CALL_INCOMING, notifyNode));
    }

    private void handleCallAccept(JsonNode payload) throws Exception {
        int callerId = payload.get("callerId").asInt();
        int receiverId = user.getId();

        ServerEventBus.publish(EventKind.CALL_ACCEPT, user.getUsername(), "nhận cuộc gọi từ #" + callerId);
        
        // We use callerId as the channelId for DMs for simplicity
        int channelId = callerId;
        
        String ip = ServerManager.getMulticastIpForChannel(channelId);
        int port = 9999;

        // Notify Caller – their own separate payload with their userId
        ObjectNode callerNode = JsonUtil.createObjectNode();
        callerNode.put("channelId", channelId);
        callerNode.put("groupId", 0);           // 0 = DM
        callerNode.put("multicastIp", ip);
        callerNode.put("multicastPort", port);
        callerNode.put("senderId", ServerManager.assignSenderId(channelId, callerId));
        callerNode.put("userId", callerId);     // tells client this stream session belongs to callerId
        callerNode.put("otherUserId", receiverId); // the other person in the call
        ServerManager.sendToUser(callerId, new Message(MessageType.STREAM_STARTED, callerNode));

        // Notify Receiver – separate payload with receiver's userId
        ObjectNode receiverNode = JsonUtil.createObjectNode();
        receiverNode.put("channelId", channelId);
        receiverNode.put("groupId", 0);         // 0 = DM
        receiverNode.put("multicastIp", ip);
        receiverNode.put("multicastPort", port);
        receiverNode.put("senderId", ServerManager.assignSenderId(channelId, receiverId));
        receiverNode.put("userId", receiverId);  // tells client this stream session belongs to receiverId
        receiverNode.put("otherUserId", callerId); // the other person in the call
        ServerManager.sendToUser(receiverId, new Message(MessageType.STREAM_STARTED, receiverNode));
    }

    private void handleCallReject(JsonNode payload) throws Exception {
        int callerId = payload.get("callerId").asInt();

        ServerEventBus.publish(EventKind.CALL_REJECT, user.getUsername(), "từ chối cuộc gọi từ #" + callerId);

        ObjectNode notifyNode = JsonUtil.createObjectNode();
        notifyNode.put("receiverId", user.getId());
        notifyNode.put("receiverName", user.getUsername());
        
        ServerManager.sendToUser(callerId, new Message(MessageType.CALL_REJECTED, notifyNode));
    }

    private void handleGetChatHistory(JsonNode payload) throws Exception {
        String type = payload.path("type").asText("DM");
        // v1 gửi contextId, v2 gửi receiverId — nhận cả hai để không phá client cũ.
        int contextId = payload.hasNonNull("contextId")
                ? payload.get("contextId").asInt()
                : payload.path("receiverId").asInt();
        List<ChatMessage> history = MessageRepo.getChatHistory(type, user.getId(), contextId);

        ServerEventBus.publish(EventKind.HISTORY_LOAD, user.getUsername(),
                type + " #" + contextId + " · " + history.size() + " tin");

        ObjectNode resp = JsonUtil.createObjectNode();
        resp.put("type", type);
        resp.put("contextId", contextId);
        resp.put("peerLastReadMessageId",
                ConversationReadRepo.getPeerLastReadMessageId(type, user.getId(), contextId));
        resp.set("messages", JsonUtil.valueToTree(history));

        sendMessage(new Message(MessageType.CHAT_HISTORY_RESP, resp));

        // If it's a GROUP and there's an active stream, notify the user so they can join/see the UI
        if (type.equals("GROUP") && ServerManager.isStreamActive(contextId)) {
            String ip = ServerManager.getMulticastIpForChannel(contextId);
            byte senderId = ServerManager.assignSenderId(contextId, user.getId());
            Map<Byte, String> streamers = ServerManager.getActiveStreamers(contextId);
            
            ObjectNode notifyNode = JsonUtil.createObjectNode();
            notifyNode.put("channelId", contextId);
            notifyNode.put("groupId", contextId);
            notifyNode.put("multicastIp", ip);
            notifyNode.put("multicastPort", 9999);
            notifyNode.put("senderId", senderId);
            notifyNode.put("userId", -1); // -1 = join-existing-stream event; client joins as viewer only
            notifyNode.set("streamerNames", JsonUtil.valueToTree(streamers));
            
            sendMessage(new Message(MessageType.STREAM_STARTED, notifyNode));
        }
    }

    private void handleGetFilesInContext(JsonNode payload) throws Exception {
        String contextType = payload.get("contextType").asText();
        int contextId = payload.get("contextId").asInt();
        List<FileMetadata> files = FileRepo.getFilesInContext(contextType, user.getId(), contextId);

        ObjectNode resp = JsonUtil.createObjectNode();
        resp.put("contextType", contextType);
        resp.put("contextId", contextId);
        resp.set("files", JsonUtil.valueToTree(files));

        sendMessage(new Message(MessageType.FILES_IN_CONTEXT_RESP, resp));
    }

    private void handleTyping(boolean typing, JsonNode payload) {
        if (payload == null) {
            return;
        }
        String contextType = payload.path("contextType").asText("DM");
        int contextId = payload.path("contextId").asInt(0);
        if (contextId <= 0) {
            return;
        }
        String normType = "DM".equalsIgnoreCase(contextType) ? "DM" : "GROUP";
        if (!ServerManager.shouldForwardTyping(user.getId(), normType, contextId, typing)) {
            return;
        }
        TypingStatus status = new TypingStatus(normType, contextId, user.getId(), user.getDisplayName(), typing);
        Message outMsg = new Message(typing ? MessageType.TYPING_START : MessageType.TYPING_STOP,
                JsonUtil.valueToTree(status));

        if ("DM".equals(normType)) {
            ServerManager.sendToUser(contextId, outMsg);
        } else if (contextId == 1) {
            ServerManager.broadcastExcluding(user.getId(), outMsg);
        } else {
            int groupId = ServerManager.getGroupIdForChannelCached(contextId);
            if (groupId == 1) {
                ServerManager.broadcastExcluding(user.getId(), outMsg);
            } else {
                for (int memberId : ServerManager.getGroupMembersCached(groupId)) {
                    if (memberId != user.getId()) {
                        ServerManager.sendToUser(memberId, outMsg);
                    }
                }
            }
        }
    }

    private void handleMessageReaction(JsonNode payload) throws Exception {
        if (payload == null) {
            return;
        }
        int messageId = payload.path("messageId").asInt(0);
        String reaction = payload.path("reaction").asText("").trim().toUpperCase(Locale.ROOT);
        if (messageId <= 0 || (!"HEART".equals(reaction) && !"HAHA".equals(reaction)
                && !"ANGRY".equals(reaction) && !"SAD".equals(reaction))) {
            return;
        }

        ChatMessage targetMsg = MessageRepo.getMessageById(messageId);
        if (targetMsg == null || targetMsg.getSenderId() == user.getId()) {
            return;
        }

        List<MessageReaction> updated = ReactionRepo.toggleReaction(messageId, user.getId(), reaction);
        String ctxType = "DM".equalsIgnoreCase(targetMsg.getType()) ? "DM" : "GROUP";
        int ctxId = targetMsg.getReceiverId();

        ObjectNode notify = JsonUtil.createObjectNode();
        notify.put("messageId", messageId);
        notify.put("contextType", ctxType);
        notify.put("contextId", ctxId);
        notify.put("senderId", targetMsg.getSenderId());
        notify.set("reactions", JsonUtil.valueToTree(updated));
        Message outMsg = new Message(MessageType.MESSAGE_REACTION_NOTIFY, notify);

        if ("DM".equals(ctxType)) {
            ServerManager.sendToUser(targetMsg.getSenderId(), outMsg);
            if (targetMsg.getReceiverId() != targetMsg.getSenderId()) {
                ServerManager.sendToUser(targetMsg.getReceiverId(), outMsg);
            }
        } else if (ctxId == 1) {
            ServerManager.broadcast(outMsg);
        } else {
            int groupId = ServerManager.getGroupIdForChannelCached(ctxId);
            if (groupId == 1) {
                ServerManager.broadcast(outMsg);
            } else {
                List<Integer> members = ServerManager.getGroupMembersCached(groupId);
                ServerManager.sendToUsers(members, outMsg);
                if (!members.contains(user.getId())) {
                    sendMessage(outMsg);
                }
            }
        }
    }

    private String displayName() {
        return user == null ? "chưa đăng nhập" : user.getUsername();
    }

    /** Rút gọn nội dung tin nhắn cho dòng log: bỏ xuống dòng, tối đa 120 ký tự. */
    private static String preview(String content) {
        if (content == null) {
            return "";
        }
        String flat = content.replace('\n', ' ').replace('\r', ' ').trim();
        if (flat.length() <= PREVIEW_LIMIT) {
            return flat;
        }
        return flat.substring(0, PREVIEW_LIMIT) + "…";
    }

    private static String humanSize(long bytes) {
        if (bytes >= 1024L * 1024L) {
            return String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0));
        }
        if (bytes >= 1024L) {
            return String.format(Locale.US, "%.0f KB", bytes / 1024.0);
        }
        return bytes + " B";
    }
}
