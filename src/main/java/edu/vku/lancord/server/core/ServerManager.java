package edu.vku.lancord.server.core;

import edu.vku.lancord.common.model.User;
import edu.vku.lancord.common.protocol.JsonUtil;
import edu.vku.lancord.common.protocol.Message;
import edu.vku.lancord.common.protocol.MessageType;
import edu.vku.lancord.server.observe.EventKind;
import edu.vku.lancord.server.observe.ServerEventBus;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ServerManager {
    // Map of userId to their connected ClientHandler
    private static final Map<Integer, ClientHandler> onlineUsers = new ConcurrentHashMap<>();

    // Cấp IP multicast cho kênh: 230.0.0.1, 230.0.0.2, ...
    private static int nextMulticastOctet = 1;
    private static final Map<Integer, String> channelMulticastMap = new ConcurrentHashMap<>();
    private static final Map<Integer, Map<Integer, Byte>> channelSenderIds = new ConcurrentHashMap<>();

    // channelId -> {senderId -> username}
    private static final Map<Integer, Map<Byte, String>> activeStreamersByChannel = new ConcurrentHashMap<>();

    /**
     * Khoá hẹp chỉ bảo vệ việc cấp phát IP/senderId.
     * Trước đây khoá là cả class (synchronized method) nên một client chậm giữ khoá làm mọi
     * thao tác stream/login của client khác bị chặn.
     */
    private static final Object streamLock = new Object();

    /**
     * Đăng nhập. Nếu user đã có session cũ (client crash, tắt máy, rút mạng) thì đá session cũ
     * và cho session mới vào — không bắt người dùng restart server giữa buổi demo.
     */
    public static boolean registerUser(User user, ClientHandler handler) {
        ClientHandler old = onlineUsers.put(user.getId(), handler);
        if (old != null && old != handler) {
            ServerEventBus.publish(EventKind.SESSION_REPLACED, user.getUsername(),
                    "phiên cũ bị đá (từ " + old.getRemoteAddress() + ")");
            old.closeQuietly();
        }
        broadcastOnlineUsers();
        return true;
    }

    /**
     * Xoá phiên khi client ngắt. Dùng {@code remove(key, value)} để một thread cũ đang kết thúc
     * không xoá nhầm phiên mới của cùng user (xảy ra khi Stop/Start rồi login lại thật nhanh).
     */
    public static void removeUser(int userId, ClientHandler handler) {
        boolean removed = onlineUsers.remove(userId, handler);
        if (!removed) {
            return;
        }
        cleanupStreamState(userId);
        User connected = handler.getUser();
        ServerEventBus.publish(EventKind.CLIENT_DISCONNECT,
                connected == null ? "-" : connected.getUsername(), "ngắt kết nối");
        broadcastOnlineUsers();
    }

    /** Ảnh chụp danh sách phiên đang online — bảng "Đang online" của server console đọc từ đây. */
    public static List<ClientHandler> snapshotOnline() {
        return new ArrayList<>(onlineUsers.values());
    }

    /** Dọn trạng thái live của user vừa ngắt kết nối, tránh kẹt "đang live" cho người vào sau. */
    private static void cleanupStreamState(int userId) {
        for (Map.Entry<Integer, Map<Integer, Byte>> entry : channelSenderIds.entrySet()) {
            Byte senderId = entry.getValue().remove(userId);
            if (senderId != null) {
                removeActiveStreamer(entry.getKey(), senderId);
            }
        }
    }

    /**
     * Đóng mọi phiên và xoá sạch trạng thái tĩnh — gọi khi Stop server.
     * Không có bước này thì lần Start sau vẫn còn user ma, IP multicast cũ và senderId cũ.
     */
    public static void resetForRestart() {
        for (ClientHandler handler : new ArrayList<>(onlineUsers.values())) {
            User connected = handler.getUser();
            if (connected != null) {
                ServerEventBus.publish(EventKind.CLIENT_DISCONNECT, connected.getUsername(), "server dừng");
            }
            handler.closeQuietly();
        }
        onlineUsers.clear();
        channelMulticastMap.clear();
        channelSenderIds.clear();
        activeStreamersByChannel.clear();
        synchronized (streamLock) {
            nextMulticastOctet = 1;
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

    /**
     * Gửi cho mọi client. Lặp trên snapshot của ConcurrentHashMap và bắt lỗi từng client:
     * một máy treo/không đọc socket không được làm đứng cả phòng.
     */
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

    public static String getMulticastIpForChannel(int channelId) {
        String existing = channelMulticastMap.get(channelId);
        if (existing != null) {
            return existing;
        }
        synchronized (streamLock) {
            return channelMulticastMap.computeIfAbsent(channelId, id -> {
                String ip = "230.0.0." + nextMulticastOctet;
                nextMulticastOctet = (nextMulticastOctet >= 254) ? 1 : nextMulticastOctet + 1;
                return ip;
            });
        }
    }

    public static byte assignSenderId(int channelId, int userId) {
        synchronized (streamLock) {
            Map<Integer, Byte> senders = channelSenderIds.computeIfAbsent(channelId, k -> new ConcurrentHashMap<>());
            Byte existing = senders.get(userId);
            if (existing != null) {
                return existing;
            }
            byte newId = (byte) (senders.size() + 1);
            senders.put(userId, newId);
            return newId;
        }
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
}
