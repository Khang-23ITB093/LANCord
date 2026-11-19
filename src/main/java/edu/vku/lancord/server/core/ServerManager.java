package edu.vku.lancord.server.core;

import edu.vku.lancord.common.model.RoomParticipant;
import edu.vku.lancord.common.model.RoomState;
import edu.vku.lancord.common.model.User;
import edu.vku.lancord.common.protocol.JsonUtil;
import edu.vku.lancord.common.protocol.Message;
import edu.vku.lancord.common.protocol.MessageType;
import edu.vku.lancord.server.observe.EventKind;
import edu.vku.lancord.server.observe.ServerEventBus;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ServerManager {
    // Map of userId to their connected ClientHandler
    private static final Map<Integer, ClientHandler> onlineUsers = new ConcurrentHashMap<>();

    // ADR #22 Multicast IP Pool: 230.0.0.1 -> 230.0.0.254 via BitSet(255)
    private static final BitSet multicastPool = new BitSet(255);
    private static final Map<String, String> allocatedMulticastIps = new ConcurrentHashMap<>();

    private static final Map<Integer, Map<Integer, Byte>> channelSenderIds = new ConcurrentHashMap<>();
    // channelId -> {senderId -> username}
    private static final Map<Integer, Map<Byte, String>> activeStreamersByChannel = new ConcurrentHashMap<>();

    // RAM RoomState: channelId -> RoomState
    private static final Map<Integer, RoomState> activeRooms = new ConcurrentHashMap<>();

    /**
     * Khoá hẹp bảo vệ việc cấp phát IP/senderId và cập nhật RoomState.
     */
    private static final Object streamLock = new Object();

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

    public static void removeUser(int userId, ClientHandler handler) {
        boolean removed = onlineUsers.remove(userId, handler);
        if (!removed) {
            return;
        }
        leaveAllRoomsForUser(userId);
        cleanupStreamState(userId);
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
        synchronized (streamLock) {
            allocatedMulticastIps.clear();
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
            return existing;
        }
        synchronized (streamLock) {
            existing = allocatedMulticastIps.get(namespaceKey);
            if (existing != null) {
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
            return ip;
        }
    }

    /**
     * Thu hồi IP multicast khi room trống hoặc cuộc gọi DM kết thúc.
     */
    public static void releaseMulticastIp(String namespaceKey) {
        synchronized (streamLock) {
            String ip = allocatedMulticastIps.remove(namespaceKey);
            if (ip != null) {
                try {
                    int octet = Integer.parseInt(ip.substring(ip.lastIndexOf('.') + 1));
                    multicastPool.clear(octet);
                } catch (Exception ignored) {}
            }
        }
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
            return state;
        }
    }

    public static RoomState leaveRoom(int channelId, int userId) {
        synchronized (streamLock) {
            RoomState state = activeRooms.get(channelId);
            if (state == null) {
                return null;
            }
            state.getParticipants().removeIf(p -> p.getUserId() == userId);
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
            return state;
        }
    }

    public static RoomState updateParticipantMedia(int channelId, int userId, boolean camOn, boolean micOn, boolean sharing) {
        synchronized (streamLock) {
            RoomState state = activeRooms.get(channelId);
            if (state == null) return null;
            for (RoomParticipant p : state.getParticipants()) {
                if (p.getUserId() == userId) {
                    p.setCamOn(camOn);
                    p.setMicOn(micOn);
                    p.setSharing(sharing);
                    break;
                }
            }
            if (sharing) {
                state.setSharingUserId(userId);
            } else if (state.getSharingUserId() == userId) {
                state.setSharingUserId(0);
            }
            return state;
        }
    }

    public static void leaveAllRoomsForUser(int userId) {
        List<Integer> channelIdsToNotify = new ArrayList<>();
        synchronized (streamLock) {
            for (Map.Entry<Integer, RoomState> entry : activeRooms.entrySet()) {
                boolean contains = entry.getValue().getParticipants().stream().anyMatch(p -> p.getUserId() == userId);
                if (contains) {
                    channelIdsToNotify.add(entry.getKey());
                }
            }
        }
        for (int chId : channelIdsToNotify) {
            RoomState remaining = leaveRoom(chId, userId);
            try {
                if (remaining != null) {
                    broadcast(new Message(MessageType.ROOM_STATE, JsonUtil.valueToTree(remaining)));
                } else {
                    RoomState empty = new RoomState(chId, 0, new ArrayList<>(), 0);
                    broadcast(new Message(MessageType.ROOM_STATE, JsonUtil.valueToTree(empty)));
                }
            } catch (Exception ignored) {}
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
