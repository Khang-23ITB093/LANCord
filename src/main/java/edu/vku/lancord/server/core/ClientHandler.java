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
import edu.vku.lancord.server.db.FriendRepo;
import edu.vku.lancord.server.db.GroupRepo;
import edu.vku.lancord.server.db.MessageRepo;
import edu.vku.lancord.server.db.ProfileRepo;
import edu.vku.lancord.server.db.ReactionRepo;
import edu.vku.lancord.server.db.UserRepo;
import edu.vku.lancord.server.observe.EventKind;
import edu.vku.lancord.server.observe.ServerEventBus;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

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
    private final int remotePort;

    public ClientHandler(Socket socket) {
        this.socket = socket;
        this.remoteAddress = (socket == null || socket.getInetAddress() == null)
                ? "?" : socket.getInetAddress().getHostAddress();
        this.remotePort = (socket == null) ? -1 : socket.getPort();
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

    /** IP cục bộ trên socket server đang tiếp nhận client này. */
    public String getLocalAddress() {
        if (socket == null || socket.getLocalAddress() == null) {
            return null;
        }
        return socket.getLocalAddress().getHostAddress();
    }

    /**
     * Phân giải IP LAN của {@code peer} đứng từ góc nhìn của {@code recipient}.
     * Nếu {@code peer} nối qua loopback (cùng máy với server) thì thay bằng IP local
     * trên socket của {@code recipient} để máy LAN kia gửi UDP Unicast về đúng máy server.
     */
    public static String resolvePeerLanIp(ClientHandler peer, ClientHandler recipient) {
        if (peer == null) {
            return null;
        }
        String peerIp = peer.getRemoteAddress();
        if (peerIp == null || peerIp.isBlank() || "?".equals(peerIp)) {
            return null;
        }
        if (isLoopbackIp(peerIp)) {
            String recipientLocal = recipient == null ? null : recipient.getLocalAddress();
            if (recipientLocal != null && !recipientLocal.isBlank() && !isLoopbackIp(recipientLocal)) {
                return recipientLocal;
            }
            return null;
        }
        return peerIp;
    }

    private static boolean isLoopbackIp(String ip) {
        String s = ip.trim();
        return s.startsWith("127.") || "::1".equals(s) || "0:0:0:0:0:0:0:1".equals(s);
    }

    /** Cổng TCP phía client của socket kết nối hiện tại. */
    public int getRemotePort() {
        return remotePort;
    }

    /** Chuỗi IP:port dùng để hiển thị chi tiết endpoint trên console. */
    public String getRemoteEndpoint() {
        return remotePort > 0 ? remoteAddress + ":" + remotePort : remoteAddress;
    }

    /** Thời điểm mở socket (ms) — console dùng để tính thời lượng kết nối. */
    public long getConnectedAt() {
        return connectedAt;
    }

    public boolean isAlive() {
        return socket != null && !socket.isClosed() && socket.isConnected();
    }

    @Override
    public void run() {
        try {
            if (socket instanceof javax.net.ssl.SSLSocket ssl) {
                socket.setSoTimeout(10_000);
                ssl.startHandshake();
                socket.setSoTimeout(0);
            }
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
        } catch (javax.net.ssl.SSLException e) {
            ServerEventBus.publish(EventKind.SERVER_ERROR, remoteAddress,
                    "Lỗi TLS handshake (lệch phiên bản TLS/plaintext hoặc cert bị từ chối): " + e.getMessage());
            System.err.println("[ClientHandler] TLS handshake thất bại từ " + remoteAddress + ": " + e);
        } catch (java.net.SocketTimeoutException e) {
            ServerEventBus.publish(EventKind.SERVER_ERROR, remoteAddress,
                    "Timeout TLS handshake (client không gửi dữ liệu bắt tay): " + e.getMessage());
            System.err.println("[ClientHandler] Handshake timeout từ " + remoteAddress + ": " + e);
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
                case FRIEND_REQUEST_CANCEL:
                    FriendHandler.handleFriendRequestCancel(this, payload);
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
                case GROUP_JOIN_CANCEL:
                    GroupHandler.handleGroupJoinCancel(this, payload);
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

    private static final Map<Integer, Object> fileChunkLocks = new ConcurrentHashMap<>();

    private void handleLogin(JsonNode payload) throws Exception {
        if (this.user != null) {
            sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Already logged in")));
            return;
        }
        String username = payload.path("username").asText("").trim();
        String password = payload.path("password").asText("");
        if (username.isEmpty() || password.isEmpty()) {
            sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Username and password are required")));
            return;
        }
        long retryAfterSec = AuthRateLimiter.checkLoginRetryAfterSec(remoteAddress, username);
        if (retryAfterSec > 0) {
            ServerEventBus.publish(EventKind.LOGIN_FAIL, username,
                    "bị tạm khoá do thử sai nhiều lần · " + remoteAddress);
            sendMessage(new Message(MessageType.ERROR,
                    JsonUtil.valueToTree("Too many failed login attempts. Try again in " + retryAfterSec + " seconds")));
            return;
        }
        User u = UserRepo.findByUsername(username);

        if (u == null || !org.mindrot.jbcrypt.BCrypt.checkpw(password, u.getPasswordHash())) {
            AuthRateLimiter.recordLoginFailure(remoteAddress, username);
            ServerEventBus.publish(EventKind.LOGIN_FAIL, username,
                    "sai mật khẩu hoặc không tồn tại · " + remoteAddress);
            sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Invalid username or password")));
            return;
        }

        this.user = u;
        if (ServerManager.registerUser(u, this)) {
            AuthRateLimiter.resetLogin(remoteAddress, username);
            ServerEventBus.publish(EventKind.LOGIN_OK, u.getUsername(), "#" + u.getId() + " · " + remoteAddress);
            ProfileView profile = ProfileRepo.getProfile(u.getId());
            sendMessage(new Message(MessageType.LOGIN_RESP, JsonUtil.valueToTree(profile != null ? profile : u)));
            ConversationHandler.pushConversationsAndUnread(this);
        } else {
            ServerEventBus.publish(EventKind.LOGIN_FAIL, u.getUsername(), "tài khoản đang đăng nhập ở nơi khác");
            this.user = null;
            sendMessage(new Message(MessageType.ERROR,
                    JsonUtil.valueToTree("Account is already logged in on another device")));
        }
    }

    private void handleRegister(JsonNode payload) throws Exception {
        if (this.user != null) {
            sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Already logged in")));
            return;
        }
        String username = payload.path("username").asText("").trim();
        String password = payload.path("password").asText("");
        if (AuthRateLimiter.checkAndRecordRegister(remoteAddress) > 0) {
            ServerEventBus.publish(EventKind.REGISTER_FAIL, username,
                    "vượt giới hạn đăng ký từ " + remoteAddress);
            sendMessage(new Message(MessageType.ERROR,
                    JsonUtil.valueToTree("Too many registration attempts. Please try again later")));
            return;
        }
//        if (username.length() < 3 || username.length() > 50 || username.contains(" ")) {
//            sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Username must be 3-50 non-space characters")));
//            return;
//        }
//        if (password.trim().isEmpty() || password.length() < 6 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
//            sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Password must be 6-72 non-blank characters")));
//            return;
//        }
        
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
            sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Username already exists or failed to create")));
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
        if (description != null && description.length() > 200) {
            description = description.substring(0, 200);
        }
        String joinPolicy = payload.path("joinPolicy").asText("OPEN");
        boolean isPublic = payload.path("isPublic").asBoolean(true);
        GroupRepo.updateGroupSettings(group.getId(), name, description, joinPolicy, isPublic, null);

        sendMessage(new Message(MessageType.CREATE_GROUP_RESP, JsonUtil.valueToTree(group)));
    }

    private void handleGroupInvite(JsonNode payload) throws Exception {
        int groupId = payload.path("groupId").asInt();
        int userId = payload.path("userId").asInt();
        String role = GroupRepo.getMemberRole(groupId, user.getId());
        if (!"OWNER".equalsIgnoreCase(role) && !"ADMIN".equalsIgnoreCase(role)) {
            sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Permission denied")));
            return;
        }
        if (userId <= 0 || !UserRepo.existsById(userId)) {
            sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Invalid user")));
            return;
        }
        GroupRepo.MembershipInfo info = GroupRepo.getMembershipInfo(groupId, userId);
        if (info != null) {
            if (info.isBanned()) {
                sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("User is banned from this group")));
                return;
            }
            if (info.isActive()) {
                sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("User is already a member")));
                return;
            }
        }
        GroupRepo.addUserToGroup(groupId, userId);
        ServerManager.invalidateGroupCache(groupId);
        
        // Notify the invited user if online
        ObjectNode notifyNode = JsonUtil.valueToTree(new Object()).deepCopy();
        notifyNode.put("groupId", groupId);
        ServerManager.sendToUser(userId, new Message(MessageType.GROUP_INVITE_RESP, notifyNode));
    }

    private void handleCreateChannel(JsonNode payload) throws Exception {
        int groupId = payload.path("groupId").asInt();
        String role = GroupRepo.getMemberRole(groupId, user.getId());
        if (!"OWNER".equalsIgnoreCase(role)) {
            sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Only group owner can create channels")));
            return;
        }
        String name = payload.path("name").asText("").trim();
        if (name.isEmpty() || name.length() > 100) {
            sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Channel name must be 1-100 characters")));
            return;
        }
        Channel channel = GroupRepo.createChannel(groupId, name);
        if (channel == null) {
            sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Cannot create channel")));
            return;
        }
        
        List<Integer> members = GroupRepo.getGroupMembers(groupId);
        ServerManager.sendToUsers(members, new Message(MessageType.CREATE_CHANNEL_RESP, JsonUtil.valueToTree(channel)));
    }

    private void handleChatMessage(MessageType type, JsonNode payload) throws Exception {
        int receiverId = payload.path("receiverId").asInt();
        String content = payload.path("content").asText("");
        String t = type == MessageType.SEND_DM ? "DM" : "GROUP";
        String rawKind = payload.path("kind").asText("TEXT");
        String kind = "STICKER".equalsIgnoreCase(rawKind) ? "STICKER" : "TEXT";

        if (receiverId <= 0 || content.trim().isEmpty()) {
            sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Invalid message")));
            return;
        }

        ChannelItem groupChannel = null;
        if ("DM".equals(t)) {
            if (receiverId == user.getId() || !UserRepo.existsById(receiverId)) {
                sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Invalid recipient")));
                return;
            }
            if (FriendRepo.isBlockedBetween(user.getId(), receiverId)) {
                sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Cannot message a blocked user")));
                return;
            }
        } else {
            groupChannel = ChannelRepo.getChannel(receiverId);
            boolean validKind = groupChannel != null
                    && ("TEXT".equalsIgnoreCase(groupChannel.getKind()) || "ROOM".equalsIgnoreCase(groupChannel.getKind()));
            if (!validKind || groupChannel.getGroupId() <= 0 || !isGroupMember(groupChannel.getGroupId())) {
                sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("You are not a member of this group")));
                return;
            }
        }
        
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
            int targetGroupId = groupChannel.getGroupId();
            List<Integer> members = GroupRepo.getGroupMembers(targetGroupId);
            ServerManager.sendToUsers(members, notifyMsg);
            if (!members.contains(user.getId())) {
                sendMessage(notifyMsg);
            }
            ConversationHandler.onNewMessageSent(user.getId(), "GROUP", receiverId, chatMsg.getId());
        }
    }

    // Simplified File Transfer handling (In Phase 1, server receives chunks and writes to disk)
    private void handleUploadInit(JsonNode payload) throws Exception {
        String rawName = payload.path("filename").asText("");
        String originalName = sanitizeFilename(rawName);
        long fileSize = payload.path("size").asLong();
        String rawContextType = payload.path("contextType").asText("DM");
        String contextType = "GROUP".equalsIgnoreCase(rawContextType) ? "GROUP" : "DM";
        int contextId = payload.path("contextId").asInt();

        if (originalName.isEmpty() || contextId <= 0) {
            sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Invalid upload request")));
            return;
        }
        if ("DM".equals(contextType)) {
            if (!UserRepo.existsById(contextId)
                    || (contextId != user.getId() && FriendRepo.isBlockedBetween(user.getId(), contextId))) {
                sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Invalid file recipient")));
                return;
            }
        } else if (!canAccessContext("GROUP", contextId)) {
            sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("You are not a member of this group")));
            return;
        }

        if (fileSize <= 0 || fileSize > FileRepo.MAX_FILE_SIZE) {
            ServerEventBus.publish(EventKind.FILE_UPLOAD_START, user.getUsername(),
                    originalName + " · " + humanSize(fileSize) + " · TỪ CHỐI: kích thước không hợp lệ");
            sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("File size must be between 1B and " + (FileRepo.MAX_FILE_SIZE / (1024 * 1024)) + " MB")));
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
        int fileId = payload.path("fileId").asInt();
        byte[] chunk = payload.hasNonNull("chunk") ? payload.get("chunk").binaryValue() : null; // Base64 decoded automatically by Jackson
        if (fileId <= 0 || chunk == null || chunk.length == 0) {
            return;
        }

        FileMetadata meta = FileRepo.getFileMetadata(fileId);
        if (meta == null) {
            return;
        }
        if (meta.getUploaderId() != user.getId()) {
            sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Permission denied")));
            return;
        }

        Object lock = fileChunkLocks.computeIfAbsent(fileId, k -> new Object());
        boolean completedNow = false;
        synchronized (lock) {
            Path path = Paths.get(STORAGE_DIR, meta.getStoredName());
            if (path.getParent() != null && !Files.exists(path.getParent())) {
                Files.createDirectories(path.getParent());
            }
            long existingSize = Files.exists(path) ? Files.size(path) : 0L;
            if (existingSize >= meta.getFileSize()) {
                sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("File upload already completed")));
                return;
            }
            if (existingSize + chunk.length > meta.getFileSize() || existingSize + chunk.length > FileRepo.MAX_FILE_SIZE) {
                sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("File chunk exceeds declared size")));
                return;
            }
            Files.write(path, chunk, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            completedNow = Files.size(path) >= meta.getFileSize();
        }

        if (completedNow) {
            fileChunkLocks.remove(fileId);
            meta = FileRepo.getFileMetadata(fileId);
            ServerEventBus.publish(EventKind.FILE_UPLOAD_DONE, user.getUsername(),
                    meta.getOriginalName() + " · " + humanSize(meta.getFileSize()));
            ObjectNode notifyNode = (ObjectNode) JsonUtil.valueToTree(meta);
            String uploaderLabel = (user.getDisplayName() != null && !user.getDisplayName().isBlank())
                    ? user.getDisplayName() : user.getUsername();
            notifyNode.put("uploaderDisplayName", uploaderLabel);

            sendMessage(new Message(MessageType.FILE_UPLOAD_COMPLETE, notifyNode));

            Message notifyMsg = new Message(MessageType.FILE_UPLOAD_NOTIFY, notifyNode);
            if ("DM".equalsIgnoreCase(meta.getContextType())) {
                if (meta.getContextId() != user.getId()) {
                    ServerManager.sendToUser(meta.getContextId(), notifyMsg);
                }
            } else {
                ChannelItem channel = ChannelRepo.getChannel(meta.getContextId());
                int targetGroupId = (channel != null && channel.getGroupId() > 0) ? channel.getGroupId() : 0;
                if (targetGroupId > 0) {
                    notifyNode.put("groupId", targetGroupId);
                    List<Integer> members = GroupRepo.getGroupMembers(targetGroupId);
                    for (int memberId : members) {
                        if (memberId != user.getId()) {
                            ServerManager.sendToUser(memberId, notifyMsg);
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
            boolean allowed;
            if ("DM".equalsIgnoreCase(meta.getContextType())) {
                allowed = meta.getUploaderId() == user.getId()
                        || meta.getContextId() == user.getId()
                        || ProfileRepo.isAvatarFileId(fileId);
            } else {
                allowed = canAccessContext("GROUP", meta.getContextId());
            }
            if (!allowed) {
                sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Permission denied")));
                return;
            }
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
        int channelId = payload.path("channelId").asInt();
        ChannelItem ch = ChannelRepo.getChannel(channelId);
        if (ch == null || ch.getGroupId() <= 0 || !isGroupMember(ch.getGroupId())) {
            sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("You are not a member of this group")));
            return;
        }
        int groupId = ch.getGroupId();
        
        String ip = ServerManager.getMulticastIpForChannel(channelId);
        String mediaKey = ServerManager.getMediaKeyForChannel(channelId);
        int port = 9999;
        byte senderId = ServerManager.assignSenderId(channelId, user.getId());
        
        ServerManager.addActiveStreamer(channelId, senderId, user.getUsername());
        Map<Byte, String> streamers = ServerManager.getActiveStreamers(channelId);
        
        ObjectNode notifyNode = JsonUtil.createObjectNode();
        notifyNode.put("channelId", channelId);
        notifyNode.put("groupId", groupId);
        notifyNode.put("multicastIp", ip);
        notifyNode.put("multicastPort", port);
        notifyNode.put("mediaKey", mediaKey);
        notifyNode.put("senderId", senderId);
        notifyNode.put("userId", user.getId());
        notifyNode.set("streamerNames", JsonUtil.valueToTree(streamers));
        
        List<Integer> members = GroupRepo.getGroupMembers(groupId);
        if (!members.contains(user.getId())) {
            members.add(user.getId());
        }

        ServerEventBus.publish(EventKind.LIVE_START, user.getUsername(),
                "nhóm #" + groupId + " · kênh #" + channelId + " · " + ip + ":" + port + " · senderId " + senderId);
        
        Message startMsg = new Message(MessageType.STREAM_STARTED, notifyNode);
        ServerManager.sendToUsers(members, startMsg);
    }

    private void handleStreamStop(JsonNode payload) throws Exception {
        int channelId = payload.path("channelId").asInt();
        int groupId = payload.path("groupId").asInt();
        String contextType = payload.has("contextType") ? payload.path("contextType").asText("GROUP") : "GROUP";

        if ("DM".equalsIgnoreCase(contextType)) {
            int otherUserId = groupId;
            if (!ServerManager.isActiveDmCall(user.getId(), otherUserId)) {
                return;
            }
            byte dmSenderId = (byte) payload.path("senderId").asInt();
            ServerManager.removeActiveStreamer(channelId, dmSenderId);
            ServerManager.endActiveDmCall(user.getId(), otherUserId);
            ServerEventBus.publish(EventKind.LIVE_STOP, user.getUsername(),
                    "DM #" + otherUserId + " · senderId " + dmSenderId);

            ObjectNode notifyNode = JsonUtil.createObjectNode();
            notifyNode.put("channelId", channelId);
            notifyNode.put("groupId", otherUserId);
            notifyNode.put("senderId", dmSenderId);
            ServerManager.sendToUser(otherUserId, new Message(MessageType.STREAM_STOPPED, notifyNode));
            return;
        }

        ChannelItem ch = ChannelRepo.getChannel(channelId);
        int resolvedGroupId = ch != null ? ch.getGroupId() : 0;
        if (resolvedGroupId <= 0 || !isGroupMember(resolvedGroupId)) {
            sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("You are not a member of this group")));
            return;
        }
        Byte ownSender = ServerManager.getAssignedSenderId(channelId, user.getId());
        if (ownSender == null) {
            return;
        }
        byte senderId = ownSender;
        ServerManager.removeActiveStreamer(channelId, senderId);
        if (!ServerManager.isStreamActive(channelId) && ServerManager.getRoomState(channelId) == null) {
            ServerManager.releaseMulticastIpForChannel(channelId);
        }

        ServerEventBus.publish(EventKind.LIVE_STOP, user.getUsername(),
                "kênh #" + channelId + " · senderId " + senderId);
        
        ObjectNode notifyNode = JsonUtil.createObjectNode();
        notifyNode.put("channelId", channelId);
        notifyNode.put("groupId", resolvedGroupId);
        notifyNode.put("senderId", senderId);
        
        List<Integer> members = GroupRepo.getGroupMembers(resolvedGroupId);
        ServerManager.sendToUsers(members, new Message(MessageType.STREAM_STOPPED, notifyNode));
    }

    private void handleCallRequest(JsonNode payload) throws Exception {
        int receiverId = payload.path("receiverId").asInt();
        boolean withVideo = payload.has("withVideo") && payload.path("withVideo").asBoolean();
        if (receiverId <= 0 || receiverId == user.getId() || !UserRepo.existsById(receiverId)
                || FriendRepo.isBlockedBetween(user.getId(), receiverId)) {
            sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Cannot call this user")));
            return;
        }
        if (!ServerManager.isUserOnline(receiverId)) {
            sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("User is currently offline")));
            return;
        }
        ServerManager.registerPendingDmCall(user.getId(), receiverId);

        ServerEventBus.publish(EventKind.CALL_REQUEST, user.getUsername(),
                "→ #" + receiverId + (withVideo ? " (video)" : " (thoại)"));

        ObjectNode notifyNode = JsonUtil.createObjectNode();
        notifyNode.put("callerId", user.getId());
        notifyNode.put("callerName", user.getUsername());
        notifyNode.put("withVideo", withVideo);
        
        ServerManager.sendToUser(receiverId, new Message(MessageType.CALL_INCOMING, notifyNode));
    }

    private void handleCallAccept(JsonNode payload) throws Exception {
        int callerId = payload.path("callerId").asInt();
        int receiverId = user.getId();
        if (callerId <= 0 || !ServerManager.consumePendingDmCall(callerId, receiverId, true)) {
            sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("No pending call to accept")));
            return;
        }

        ServerEventBus.publish(EventKind.CALL_ACCEPT, user.getUsername(), "nhận cuộc gọi từ #" + callerId);
        
        // Giữ channelId dương tương thích payload cũ, nhưng cấp phát multicast IP theo namespace riêng "DM:min_max".
        int channelId = callerId;
        String dmNs = ServerManager.dmNamespaceKey(callerId, receiverId);
        String ip = ServerManager.allocateMulticastIp(dmNs);
        String mediaKey = ServerManager.getMediaKey(dmNs);
        int port = 9999;

        ClientHandler callerHandler = ServerManager.getHandler(callerId);
        ClientHandler receiverHandler = ServerManager.getHandler(receiverId);
        if (receiverHandler == null) {
            receiverHandler = this;
        }
        String peerIpForCaller = resolvePeerLanIp(receiverHandler, callerHandler);
        String peerIpForReceiver = resolvePeerLanIp(callerHandler, receiverHandler);

        ObjectNode callerNode = JsonUtil.createObjectNode();
        callerNode.put("channelId", channelId);
        callerNode.put("groupId", 0);           // 0 = DM
        callerNode.put("multicastIp", ip);
        callerNode.put("multicastPort", port);
        callerNode.put("mediaKey", mediaKey);
        callerNode.put("senderId", (byte) 1);
        callerNode.put("userId", callerId);
        callerNode.put("otherUserId", receiverId);
        if (peerIpForCaller != null) {
            callerNode.put("peerIp", peerIpForCaller);
        }
        ServerManager.sendToUser(callerId, new Message(MessageType.STREAM_STARTED, callerNode));

        ObjectNode receiverNode = JsonUtil.createObjectNode();
        receiverNode.put("channelId", channelId);
        receiverNode.put("groupId", 0);         // 0 = DM
        receiverNode.put("multicastIp", ip);
        receiverNode.put("multicastPort", port);
        receiverNode.put("mediaKey", mediaKey);
        receiverNode.put("senderId", (byte) 2);
        receiverNode.put("userId", receiverId);
        receiverNode.put("otherUserId", callerId);
        if (peerIpForReceiver != null) {
            receiverNode.put("peerIp", peerIpForReceiver);
        }
        ServerManager.sendToUser(receiverId, new Message(MessageType.STREAM_STARTED, receiverNode));
    }

    private void handleCallReject(JsonNode payload) throws Exception {
        int callerId = payload.path("callerId").asInt();
        if (callerId <= 0 || !ServerManager.consumePendingDmCallForReject(user.getId(), callerId)) {
            return;
        }

        ServerEventBus.publish(EventKind.CALL_REJECT, user.getUsername(), "từ chối cuộc gọi từ #" + callerId);

        ObjectNode notifyNode = JsonUtil.createObjectNode();
        notifyNode.put("receiverId", user.getId());
        notifyNode.put("receiverName", user.getUsername());
        
        ServerManager.sendToUser(callerId, new Message(MessageType.CALL_REJECTED, notifyNode));
    }

    private void handleGetChatHistory(JsonNode payload) throws Exception {
        String rawType = payload.path("type").asText("DM");
        String type = "GROUP".equalsIgnoreCase(rawType) ? "GROUP" : "DM";
        // v1 gửi contextId, v2 gửi receiverId — nhận cả hai để không phá client cũ.
        int contextId = payload.hasNonNull("contextId")
                ? payload.get("contextId").asInt()
                : payload.path("receiverId").asInt();
        if (contextId <= 0) {
            sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Invalid conversation")));
            return;
        }
        ChannelItem groupChannel = null;
        if ("GROUP".equals(type)) {
            groupChannel = ChannelRepo.getChannel(contextId);
            if (groupChannel == null || groupChannel.getGroupId() <= 0 || !isGroupMember(groupChannel.getGroupId())) {
                sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("You are not a member of this group")));
                return;
            }
        }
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
        if ("GROUP".equals(type) && ServerManager.isStreamActive(contextId)) {
            String ip = ServerManager.getMulticastIpForChannel(contextId);
            String mediaKey = ServerManager.getMediaKeyForChannel(contextId);
            Map<Byte, String> streamers = ServerManager.getActiveStreamers(contextId);
            
            ObjectNode notifyNode = JsonUtil.createObjectNode();
            notifyNode.put("channelId", contextId);
            notifyNode.put("groupId", groupChannel.getGroupId());
            notifyNode.put("multicastIp", ip);
            notifyNode.put("multicastPort", 9999);
            notifyNode.put("mediaKey", mediaKey);
            notifyNode.put("senderId", 0);
            notifyNode.put("userId", -1); // -1 = join-existing-stream event; client joins as viewer only
            notifyNode.set("streamerNames", JsonUtil.valueToTree(streamers));
            
            sendMessage(new Message(MessageType.STREAM_STARTED, notifyNode));
        }
    }

    private void handleGetFilesInContext(JsonNode payload) throws Exception {
        String contextType = payload.get("contextType").asText();
        int contextId = payload.get("contextId").asInt();
        if (!"DM".equalsIgnoreCase(contextType) && !canAccessContext("GROUP", contextId)) {
            sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("You are not a member of this group")));
            return;
        }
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
        } else {
            int groupId = ServerManager.getGroupIdForChannelCached(contextId);
            if (groupId > 0) {
                List<Integer> cachedMembers = ServerManager.getGroupMembersCached(groupId);
                if (!cachedMembers.contains(user.getId())) {
                    return;
                }
                for (int memberId : cachedMembers) {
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
        String checkCtxType = "DM".equalsIgnoreCase(targetMsg.getType()) ? "DM" : "GROUP";
        if ("DM".equals(checkCtxType)) {
            if (targetMsg.getReceiverId() != user.getId()) {
                return;
            }
        } else if (!canAccessContext("GROUP", targetMsg.getReceiverId())) {
            return;
        }

        List<MessageReaction> updated = ReactionRepo.toggleReaction(messageId, user.getId(), reaction);
        boolean added = false;
        for (MessageReaction r : updated) {
            if (r.getUserId() == user.getId() && reaction.equalsIgnoreCase(r.getReaction())) {
                added = true;
                break;
            }
        }
        String reactorName = (user.getDisplayName() != null && !user.getDisplayName().isBlank())
                ? user.getDisplayName() : user.getUsername();

        String ctxType = "DM".equalsIgnoreCase(targetMsg.getType()) ? "DM" : "GROUP";
        int ctxId = targetMsg.getReceiverId();

        ObjectNode notify = JsonUtil.createObjectNode();
        notify.put("messageId", messageId);
        notify.put("contextType", ctxType);
        notify.put("contextId", ctxId);
        notify.put("senderId", targetMsg.getSenderId());
        notify.put("reactorId", user.getId());
        notify.put("reactorName", reactorName);
        notify.put("reaction", reaction);
        notify.put("added", added);
        notify.set("reactions", JsonUtil.valueToTree(updated));
        Message outMsg = new Message(MessageType.MESSAGE_REACTION_NOTIFY, notify);

        if ("DM".equals(ctxType)) {
            ServerManager.sendToUser(targetMsg.getSenderId(), outMsg);
            if (targetMsg.getReceiverId() != targetMsg.getSenderId()) {
                ServerManager.sendToUser(targetMsg.getReceiverId(), outMsg);
            }
        } else {
            int groupId = ServerManager.getGroupIdForChannelCached(ctxId);
            if (groupId > 0) {
                notify.put("groupId", groupId);
                List<Integer> members = ServerManager.getGroupMembersCached(groupId);
                ServerManager.sendToUsers(members, outMsg);
                if (!members.contains(user.getId())) {
                    sendMessage(outMsg);
                }
            } else {
                sendMessage(outMsg);
            }
        }
    }

    private boolean isGroupMember(int groupId) throws Exception {
        return groupId > 0 && user != null && GroupRepo.getMemberRole(groupId, user.getId()) != null;
    }

    private boolean canAccessContext(String contextType, int contextId) throws Exception {
        if (user == null || contextId <= 0) {
            return false;
        }
        if ("DM".equalsIgnoreCase(contextType)) {
            return true;
        }
        ChannelItem channel = ChannelRepo.getChannel(contextId);
        return channel != null && isGroupMember(channel.getGroupId());
    }

    public static String sanitizeFilename(String rawName) {
        if (rawName == null) {
            return "";
        }
        String normalized = rawName.replace('\\', '/').trim();
        int slash = normalized.lastIndexOf('/');
        String base = slash >= 0 ? normalized.substring(slash + 1) : normalized;
        if (base.isEmpty() || ".".equals(base) || "..".equals(base) || base.contains("..")) {
            return "";
        }
        return base;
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
