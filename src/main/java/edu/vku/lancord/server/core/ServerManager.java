package edu.vku.lancord.server.core;

import edu.vku.lancord.common.model.ChannelItem;
import edu.vku.lancord.common.model.FileMetadata;
import edu.vku.lancord.common.model.RoomParticipant;
import edu.vku.lancord.common.model.RoomState;
import edu.vku.lancord.common.model.User;
import edu.vku.lancord.common.protocol.JsonUtil;
import edu.vku.lancord.common.protocol.MediaCipher;
import edu.vku.lancord.common.protocol.Message;
import edu.vku.lancord.common.protocol.MessageType;
import edu.vku.lancord.server.db.ChannelRepo;
import edu.vku.lancord.server.db.FileRepo;
import edu.vku.lancord.server.db.GroupRepo;
import edu.vku.lancord.server.observe.EventKind;
import edu.vku.lancord.server.observe.ServerEventBus;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ServerManager {
    // Map of userId to their connected ClientHandler
    private static final Map<Integer, ClientHandler> onlineUsers = new ConcurrentHashMap<>();

    // ADR #22 Multicast IP Pool: 230.0.0.1 -> 230.0.0.254 via BitSet(255)
    private static final BitSet multicastPool = new BitSet(255);
    private static final Map<String, String> allocatedMulticastIps = new ConcurrentHashMap<>();
    // ADR #35 AES-128-GCM media key per active multicast session ("CH:id" / "DM:min_max")
    private static final Map<String, String> allocatedMediaKeys = new ConcurrentHashMap<>();

    private static final Map<Integer, Map<Integer, Byte>> channelSenderIds = new ConcurrentHashMap<>();
    // channelId -> {senderId -> username}
    private static final Map<Integer, Map<Byte, String>> activeStreamersByChannel = new ConcurrentHashMap<>();

    // RAM RoomState: channelId -> RoomState
    private static final Map<Integer, RoomState> activeRooms = new ConcurrentHashMap<>();
    // Pending & active DM calls: "callerId:receiverId" -> expiresAtMs, "min_max" -> true
    private static final Map<String, Long> pendingDmCalls = new ConcurrentHashMap<>();
    private static final Map<String, Boolean> activeDmCalls = new ConcurrentHashMap<>();
    private static final long DM_CALL_TIMEOUT_MS = 90_000L;

    // Cache nhẹ & rate limit cho Typing (giảm truy vấn DB và chống spam server)
    private static final long GROUP_CACHE_TTL_MS = 30_000L;
    private static final long TYPING_MIN_INTERVAL_MS = 2_000L;
    private static final Map<Integer, CachedValue<Integer>> channelGroupCache = new ConcurrentHashMap<>();
    private static final Map<Integer, CachedValue<List<Integer>>> groupMembersCache = new ConcurrentHashMap<>();
    private static final Map<String, Long> typingThrottleMap = new ConcurrentHashMap<>();
    private static final Map<String, Boolean> activeTypingKeys = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, Path> avatarFileCache = new ConcurrentHashMap<>();

    private static final class CachedValue<T> {
        final T value;
        final long expiresAt;
        CachedValue(T value, long expiresAt) {
            this.value = value;
            this.expiresAt = expiresAt;
        }
    }

    /**
     * Khoá hẹp bảo vệ việc cấp phát IP/senderId và cập nhật RoomState.
     */
    private static final Object streamLock = new Object();

    public static boolean registerUser(User user, ClientHandler handler) {
        synchronized (onlineUsers) {
            ClientHandler existing = onlineUsers.get(user.getId());
            if (existing != null && existing != handler) {
                if (existing.isAlive()) {
                    ServerEventBus.publish(EventKind.LOGIN_FAIL, user.getUsername(),
                            "từ chối đăng nhập trùng (đang online tại " + existing.getRemoteAddress() + ")");
                    return false;
                }
                existing.closeQuietly();
            }
            onlineUsers.put(user.getId(), handler);
        }
        broadcastOnlineUsers();
        return true;
    }

    public static void removeUser(int userId, ClientHandler handler) {
        boolean removed = onlineUsers.remove(userId, handler);
        if (!removed) {
            return;
        }
        leaveAllRoomsForUser(userId);
        cleanupStreamState(userId);
        cleanupDmCallsForUser(userId);
        cleanupTypingForUser(userId);
        User connected = handler.getUser();
        ServerEventBus.publish(EventKind.CLIENT_DISCONNECT,
                connected == null ? "-" : connected.getUsername(), "ngắt kết nối");
        broadcastOnlineUsers();
    }

    public static List<ClientHandler> snapshotOnline() {
        return new ArrayList<>(onlineUsers.values());
    }

    public static ClientHandler getHandler(int userId) {
        return onlineUsers.get(userId);
    }

    public static boolean isUserOnline(int userId) {
        return onlineUsers.containsKey(userId);
    }

    private static void cleanupStreamState(int userId) {
        for (Map.Entry<Integer, Map<Integer, Byte>> entry : channelSenderIds.entrySet()) {
            Byte senderId = entry.getValue().remove(userId);
            if (senderId != null) {
                removeActiveStreamer(entry.getKey(), senderId);
            }
        }
    }

    public static void resetForRestart() {
        for (ClientHandler handler : new ArrayList<>(onlineUsers.values())) {
            User connected = handler.getUser();
            if (connected != null) {
                ServerEventBus.publish(EventKind.CLIENT_DISCONNECT, connected.getUsername(), "server dừng");
            }
            handler.closeQuietly();
        }
        onlineUsers.clear();
        channelGroupCache.clear();
        groupMembersCache.clear();
        typingThrottleMap.clear();
        activeTypingKeys.clear();
        avatarFileCache.clear();
        pendingDmCalls.clear();
        activeDmCalls.clear();
        AuthRateLimiter.resetAll();
        synchronized (streamLock) {
            allocatedMulticastIps.clear();
            allocatedMediaKeys.clear();
            multicastPool.clear();
            channelSenderIds.clear();
            activeStreamersByChannel.clear();
            activeRooms.clear();
        }
    }

    public static void broadcastOnlineUsers() {
        try {
            List<User> userList = new ArrayList<>();
            for (ClientHandler h : onlineUsers.values()) {
                if (h.getUser() != null) {
                    userList.add(h.getUser());
                }
            }
            broadcast(new Message(MessageType.ONLINE_USERS_UPDATE, JsonUtil.valueToTree(userList)));
        } catch (Exception e) {
            System.err.println("[ServerManager] broadcastOnlineUsers lỗi: " + e);
        }
    }

    public static void broadcast(Message message) {
        for (ClientHandler handler : new ArrayList<>(onlineUsers.values())) {
            safeSend(handler, message);
        }
    }

    public static void broadcastExcluding(int excludedUserId, Message message) {
        for (Map.Entry<Integer, ClientHandler> entry : new ArrayList<>(onlineUsers.entrySet())) {
            if (entry.getKey() != excludedUserId) {
                safeSend(entry.getValue(), message);
            }
        }
    }

    public static void sendToUser(int userId, Message message) {
        ClientHandler handler = onlineUsers.get(userId);
        if (handler != null) {
            safeSend(handler, message);
        }
    }

    public static void sendToUsers(List<Integer> userIds, Message message) {
        for (int userId : userIds) {
            sendToUser(userId, message);
        }
    }

    private static void safeSend(ClientHandler handler, Message message) {
        if (handler == null) return;
        try {
            handler.sendMessage(message);
        } catch (Exception e) {
            System.err.println("[ServerManager] Gửi thất bại: " + e.getMessage());
        }
    }

    // ─── ADR #22 Multicast IP Engine ────────────────────────────────────────────

    /**
     * Cấp phát IP multicast theo namespace key ("CH:channelId" hoặc "DM:min_max").
     */
    public static String allocateMulticastIp(String namespaceKey) {
        String existing = allocatedMulticastIps.get(namespaceKey);
        if (existing != null) {
            allocatedMediaKeys.computeIfAbsent(namespaceKey, k -> MediaCipher.generateKeyBase64());
            return existing;
        }
        synchronized (streamLock) {
            existing = allocatedMulticastIps.get(namespaceKey);
            if (existing != null) {
                allocatedMediaKeys.computeIfAbsent(namespaceKey, k -> MediaCipher.generateKeyBase64());
                return existing;
            }
            int octet = multicastPool.nextClearBit(1);
            if (octet > 254) {
                // Hết dải pool 1..254: reset dọn dẹp hoặc vòng lại
                for (int i = 1; i <= 254; i++) {
                    if (!multicastPool.get(i)) {
                        octet = i;
                        break;
                    }
                }
                if (octet > 254) {
                    throw new IllegalStateException("Multicast IP pool (230.0.0.1-254) exhausted");
                }
            }
            multicastPool.set(octet);
            String ip = "230.0.0." + octet;
            allocatedMulticastIps.put(namespaceKey, ip);
            allocatedMediaKeys.computeIfAbsent(namespaceKey, k -> MediaCipher.generateKeyBase64());
            return ip;
        }
    }

    /**
     * Thu hồi IP multicast và khoá AES-GCM khi room trống hoặc cuộc gọi DM kết thúc.
     */
    public static void releaseMulticastIp(String namespaceKey) {
        synchronized (streamLock) {
            allocatedMediaKeys.remove(namespaceKey);
            String ip = allocatedMulticastIps.remove(namespaceKey);
            if (ip != null) {
                try {
                    int octet = Integer.parseInt(ip.substring(ip.lastIndexOf('.') + 1));
                    multicastPool.clear(octet);
                } catch (Exception ignored) {}
            }
        }
    }

    public static String getMediaKey(String namespaceKey) {
        if (namespaceKey == null || namespaceKey.isBlank()) {
            return null;
        }
        return allocatedMediaKeys.computeIfAbsent(namespaceKey, k -> MediaCipher.generateKeyBase64());
    }

    public static String getMediaKeyForChannel(int channelId) {
        return getMediaKey("CH:" + channelId);
    }

    public static String getMulticastIpForChannel(int channelId) {
        return allocateMulticastIp("CH:" + channelId);
    }

    public static void releaseMulticastIpForChannel(int channelId) {
        releaseMulticastIp("CH:" + channelId);
    }

    // ─── Room State & Media Control ─────────────────────────────────────────────

    public static RoomState getRoomState(int channelId) {
        return activeRooms.get(channelId);
    }

    public static String dmNamespaceKey(int userA, int userB) {
        return "DM:" + Math.min(userA, userB) + "_" + Math.max(userA, userB);
    }

    public static void registerPendingDmCall(int callerId, int receiverId) {
        pendingDmCalls.put(callerId + ":" + receiverId, System.currentTimeMillis() + DM_CALL_TIMEOUT_MS);
    }

    public static boolean consumePendingDmCall(int callerId, int receiverId, boolean accept) {
        Long expires = pendingDmCalls.remove(callerId + ":" + receiverId);
        if (expires == null || expires < System.currentTimeMillis()) {
            return false;
        }
        if (accept) {
            activeDmCalls.put(Math.min(callerId, receiverId) + "_" + Math.max(callerId, receiverId), Boolean.TRUE);
        }
        return true;
    }

    public static boolean consumePendingDmCallForReject(int actorId, int otherUserId) {
        if (consumePendingDmCall(otherUserId, actorId, false)) {
            return true;
        }
        return consumePendingDmCall(actorId, otherUserId, false);
    }

    public static boolean isActiveDmCall(int userA, int userB) {
        if (userA <= 0 || userB <= 0 || userA == userB) {
            return false;
        }
        String key = Math.min(userA, userB) + "_" + Math.max(userA, userB);
        return Boolean.TRUE.equals(activeDmCalls.get(key));
    }

    public static void endActiveDmCall(int userA, int userB) {
        if (userA <= 0 || userB <= 0) {
            return;
        }
        String key = Math.min(userA, userB) + "_" + Math.max(userA, userB);
        activeDmCalls.remove(key);
        releaseMulticastIp("DM:" + key);
    }

    private static void cleanupDmCallsForUser(int userId) {
        String u = String.valueOf(userId);
        pendingDmCalls.keySet().removeIf(k -> k.startsWith(u + ":") || k.endsWith(":" + u));
        for (String key : new ArrayList<>(activeDmCalls.keySet())) {
            String[] parts = key.split("_");
            if (parts.length == 2 && (parts[0].equals(u) || parts[1].equals(u))) {
                activeDmCalls.remove(key);
                releaseMulticastIp("DM:" + key);
            }
        }
    }

    public static RoomState joinRoom(int channelId, int groupId, RoomParticipant participant) {
        synchronized (streamLock) {
            allocateMulticastIp("CH:" + channelId);
            byte senderId = assignSenderId(channelId, participant.getUserId());
            participant.setSenderId(senderId);

            RoomState state = activeRooms.computeIfAbsent(channelId,
                    id -> new RoomState(channelId, groupId, new ArrayList<>(), 0));

            // Xoá participant cũ nếu có (re-join)
            state.getParticipants().removeIf(p -> p.getUserId() == participant.getUserId());
            state.getParticipants().add(participant);
            return snapshotRoom(state);
        }
    }

    public static RoomState leaveRoom(int channelId, int userId) {
        synchronized (streamLock) {
            RoomState state = activeRooms.get(channelId);
            if (state == null) {
                return null;
            }
            boolean removed = state.getParticipants().removeIf(p -> p.getUserId() == userId);
            if (!removed) {
                return snapshotRoom(state);
            }
            if (state.getSharingUserId() == userId) {
                state.setSharingUserId(0);
            }
            Byte senderId = channelSenderIds.computeIfAbsent(channelId, k -> new ConcurrentHashMap<>()).remove(userId);
            if (senderId != null) {
                removeActiveStreamer(channelId, senderId);
            }
            if (state.getParticipants().isEmpty()) {
                activeRooms.remove(channelId);
                releaseMulticastIp("CH:" + channelId);
                channelSenderIds.remove(channelId);
                return null;
            }
            return snapshotRoom(state);
        }
    }

    public static boolean isUserInRoom(int channelId, int userId) {
        synchronized (streamLock) {
            RoomState state = activeRooms.get(channelId);
            if (state == null) {
                return false;
            }
            for (RoomParticipant p : state.getParticipants()) {
                if (p.getUserId() == userId) {
                    return true;
                }
            }
            return false;
        }
    }

    public static RoomState updateParticipantMedia(int channelId, int userId, boolean camOn, boolean micOn, boolean sharing) {
        synchronized (streamLock) {
            RoomState state = activeRooms.get(channelId);
            if (state == null) return null;
            boolean found = false;
            for (RoomParticipant p : state.getParticipants()) {
                if (p.getUserId() == userId) {
                    p.setCamOn(camOn);
                    p.setMicOn(micOn);
                    p.setSharing(sharing);
                    found = true;
                    break;
                }
            }
            if (!found) {
                return null;
            }
            if (sharing) {
                state.setSharingUserId(userId);
            } else if (state.getSharingUserId() == userId) {
                state.setSharingUserId(0);
            }
            return snapshotRoom(state);
        }
    }

    private static RoomState snapshotRoom(RoomState state) {
        List<RoomParticipant> copy = new ArrayList<>();
        for (RoomParticipant p : state.getParticipants()) {
            copy.add(new RoomParticipant(
                    p.getUserId(), p.getUsername(), p.getDisplayName(),
                    p.getSenderId(), p.isCamOn(), p.isMicOn(), p.isSharing()));
        }
        return new RoomState(state.getChannelId(), state.getGroupId(), copy, state.getSharingUserId());
    }

    public static void evictUserFromGroupRooms(int groupId, int userId) {
        if (groupId <= 0 || userId <= 0) {
            return;
        }
        List<Integer> channelIds = new ArrayList<>();
        synchronized (streamLock) {
            for (Map.Entry<Integer, RoomState> entry : activeRooms.entrySet()) {
                if (entry.getValue().getGroupId() == groupId) {
                    for (RoomParticipant p : entry.getValue().getParticipants()) {
                        if (p.getUserId() == userId) {
                            channelIds.add(entry.getKey());
                            break;
                        }
                    }
                }
            }
        }
        notifyUserLeftChannels(channelIds, groupId, userId);
    }

    public static void leaveAllRoomsForUser(int userId) {
        Map<Integer, Integer> channelToGroup = new LinkedHashMap<>();
        synchronized (streamLock) {
            for (Map.Entry<Integer, RoomState> entry : activeRooms.entrySet()) {
                for (RoomParticipant p : entry.getValue().getParticipants()) {
                    if (p.getUserId() == userId) {
                        channelToGroup.put(entry.getKey(), entry.getValue().getGroupId());
                        break;
                    }
                }
            }
        }
        for (Map.Entry<Integer, Integer> e : channelToGroup.entrySet()) {
            notifyUserLeftChannels(List.of(e.getKey()), e.getValue(), userId);
        }
    }

    private static void notifyUserLeftChannels(List<Integer> channelIds, int knownGroupId, int userId) {
        for (int chId : channelIds) {
            int groupId = knownGroupId > 0 ? knownGroupId : getGroupIdForChannelCached(chId);
            RoomState remaining = leaveRoom(chId, userId);
            try {
                RoomState payload = remaining != null ? remaining : new RoomState(chId, groupId, new ArrayList<>(), 0);
                Message msg = new Message(MessageType.ROOM_STATE, JsonUtil.valueToTree(payload));
                if (groupId > 0) {
                    sendToUsers(GroupRepo.getGroupMembers(groupId), msg);
                }
            } catch (Exception e) {
                System.err.println("[ServerManager] notifyUserLeftChannels error: " + e.getMessage());
            }
        }
    }

    public static byte assignSenderId(int channelId, int userId) {
        synchronized (streamLock) {
            Map<Integer, Byte> senders = channelSenderIds.computeIfAbsent(channelId, k -> new ConcurrentHashMap<>());
            Byte existing = senders.get(userId);
            if (existing != null) {
                return existing;
            }
            Set<Byte> used = new HashSet<>(senders.values());
            for (int id = 1; id <= 127; id++) {
                if (!used.contains((byte) id)) {
                    byte newId = (byte) id;
                    senders.put(userId, newId);
                    return newId;
                }
            }
            throw new IllegalStateException("No available senderId in channel " + channelId);
        }
    }

    public static Byte getAssignedSenderId(int channelId, int userId) {
        Map<Integer, Byte> senders = channelSenderIds.get(channelId);
        return senders != null ? senders.get(userId) : null;
    }

    public static void addActiveStreamer(int channelId, byte senderId, String username) {
        activeStreamersByChannel.computeIfAbsent(channelId, k -> new ConcurrentHashMap<>()).put(senderId, username);
    }

    public static void removeActiveStreamer(int channelId, byte senderId) {
        Map<Byte, String> streamers = activeStreamersByChannel.get(channelId);
        if (streamers != null) {
            streamers.remove(senderId);
            if (streamers.isEmpty()) {
                activeStreamersByChannel.remove(channelId);
            }
        }
    }

    public static Map<Byte, String> getActiveStreamers(int channelId) {
        return activeStreamersByChannel.getOrDefault(channelId, new ConcurrentHashMap<>());
    }

    public static boolean isStreamActive(int channelId) {
        Map<Byte, String> streamers = activeStreamersByChannel.get(channelId);
        return streamers != null && !streamers.isEmpty();
    }

    // ─── Typing Cache & Throttle (Anti-Overload) ─────────────────────────────────

    public static int getGroupIdForChannelCached(int channelId) {
        if (channelId <= 0) {
            return 0;
        }
        long now = System.currentTimeMillis();
        CachedValue<Integer> cached = channelGroupCache.get(channelId);
        if (cached != null && cached.expiresAt > now) {
            return cached.value;
        }
        try {
            ChannelItem ch = ChannelRepo.getChannel(channelId);
            int groupId = (ch != null && ch.getGroupId() > 0) ? ch.getGroupId() : 0;
            if (groupId > 0) {
                channelGroupCache.put(channelId, new CachedValue<>(groupId, now + GROUP_CACHE_TTL_MS));
            }
            return groupId;
        } catch (Exception e) {
            return 0;
        }
    }

    public static List<Integer> getGroupMembersCached(int groupId) {
        if (groupId <= 0) {
            return List.of();
        }
        long now = System.currentTimeMillis();
        CachedValue<List<Integer>> cached = groupMembersCache.get(groupId);
        if (cached != null && cached.expiresAt > now) {
            return cached.value;
        }
        try {
            List<Integer> members = GroupRepo.getGroupMembers(groupId);
            List<Integer> copy = members == null ? List.of() : List.copyOf(members);
            groupMembersCache.put(groupId, new CachedValue<>(copy, now + GROUP_CACHE_TTL_MS));
            return copy;
        } catch (Exception e) {
            return List.of();
        }
    }

    public static void invalidateGroupCache(int groupId) {
        if (groupId > 0) {
            groupMembersCache.remove(groupId);
        }
    }

    public static boolean shouldForwardTyping(int userId, String contextType, int contextId, boolean typing) {
        String key = userId + ":" + contextType + ":" + contextId;
        long now = System.currentTimeMillis();
        if (typing) {
            Long last = typingThrottleMap.get(key);
            if (last != null && (now - last) < TYPING_MIN_INTERVAL_MS) {
                return false;
            }
            typingThrottleMap.put(key, now);
            activeTypingKeys.put(key, Boolean.TRUE);
            return true;
        } else {
            typingThrottleMap.remove(key);
            return Boolean.TRUE.equals(activeTypingKeys.remove(key));
        }
    }

    public static void clearTyping(int userId, String contextType, int contextId) {
        String key = userId + ":" + contextType + ":" + contextId;
        typingThrottleMap.remove(key);
        activeTypingKeys.remove(key);
    }

    private static void cleanupTypingForUser(int userId) {
        String prefix = userId + ":";
        typingThrottleMap.keySet().removeIf(k -> k.startsWith(prefix));
        activeTypingKeys.keySet().removeIf(k -> k.startsWith(prefix));
    }

    /** Phân giải đường dẫn avatar trong thư mục lưu trữ server cho Admin Console. */
    public static Path resolveAvatarFile(String avatarPath) {
        if (avatarPath == null || avatarPath.isBlank() || avatarPath.contains("..")) {
            return null;
        }
        String trimmed = avatarPath.trim();
        Path cached = avatarFileCache.get(trimmed);
        if (cached != null && Files.isRegularFile(cached)) {
            return cached;
        }
        Path resolved = null;
        try {
            if (trimmed.startsWith("avatar-file:")) {
                int fileId = Integer.parseInt(trimmed.substring("avatar-file:".length()).trim());
                FileMetadata meta = FileRepo.getFileMetadata(fileId);
                if (meta != null && meta.getStoredName() != null && !meta.getStoredName().contains("..")) {
                    Path candidate = Paths.get(ClientHandler.STORAGE_DIR, meta.getStoredName()).normalize();
                    if (Files.isRegularFile(candidate)) {
                        resolved = candidate;
                    }
                }
            } else {
                Path storageRoot = Paths.get(ClientHandler.STORAGE_DIR).toAbsolutePath().normalize();
                Path candidate = Paths.get(trimmed).toAbsolutePath().normalize();
                if (candidate.startsWith(storageRoot) && Files.isRegularFile(candidate)) {
                    resolved = candidate;
                }
            }
        } catch (Exception e) {
            System.err.println("[ServerManager] Không phân giải được avatar '" + trimmed + "': " + e.getMessage());
        }
        if (resolved != null) {
            if (avatarFileCache.size() > 512) {
                avatarFileCache.clear();
            }
            avatarFileCache.put(trimmed, resolved);
        }
        return resolved;
    }
}
