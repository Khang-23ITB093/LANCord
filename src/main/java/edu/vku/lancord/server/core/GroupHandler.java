package edu.vku.lancord.server.core;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import edu.vku.lancord.common.model.*;
import edu.vku.lancord.common.protocol.JsonUtil;
import edu.vku.lancord.common.protocol.Message;
import edu.vku.lancord.common.protocol.MessageType;
import edu.vku.lancord.server.db.ChannelRepo;
import edu.vku.lancord.server.db.GroupRepo;

import java.util.List;

public class GroupHandler {

    public static void handleGroupSearch(ClientHandler client, JsonNode payload) throws Exception {
        String query = payload.hasNonNull("query") ? payload.get("query").asText("") : "";
        boolean onlyPublic = !payload.has("onlyPublic") || payload.get("onlyPublic").asBoolean();
        int currentUserId = client.getUser() != null ? client.getUser().getId() : 0;

        List<GroupSummary> groups = GroupRepo.searchGroups(query, currentUserId, onlyPublic);
        ObjectNode res = JsonUtil.createObjectNode();
        res.set("groups", JsonUtil.valueToTree(groups));
        client.sendMessage(new Message(MessageType.GROUP_SEARCH_RESP, res));
    }

    public static void handleGroupDetail(ClientHandler client, JsonNode payload) throws Exception {
        int groupId = payload.path("groupId").asInt();
        int currentUserId = client.getUser() != null ? client.getUser().getId() : 0;

        GroupDetail detail = GroupRepo.getGroupDetail(groupId, currentUserId);
        ObjectNode res = JsonUtil.createObjectNode();
        if (detail != null) {
            res.set("group", JsonUtil.valueToTree(detail));
        }
        client.sendMessage(new Message(MessageType.GROUP_DETAIL_RESP, res));
    }

    public static void handleGroupJoin(ClientHandler client, JsonNode payload) throws Exception {
        int groupId = payload.path("groupId").asInt();
        int currentUserId = client.getUser().getId();
        GroupDetail detail = GroupRepo.getGroupDetail(groupId, currentUserId);
        if (detail == null) {
            client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Group not found")));
            return;
        }

        String policy = detail.getJoinPolicy() != null ? detail.getJoinPolicy() : "OPEN";
        ObjectNode res = JsonUtil.createObjectNode();
        res.put("groupId", groupId);

        if ("OPEN".equalsIgnoreCase(policy)) {
            GroupRepo.addUserToGroup(groupId, currentUserId);
            res.put("status", "JOINED");
            client.sendMessage(new Message(MessageType.GROUP_JOIN_RESP, res));
        } else if ("APPROVAL".equalsIgnoreCase(policy)) {
            GroupRepo.requestJoin(groupId, currentUserId);
            res.put("status", "PENDING");
            client.sendMessage(new Message(MessageType.GROUP_JOIN_RESP, res));

            // Thông báo owner
            ObjectNode notify = JsonUtil.createObjectNode();
            notify.put("groupId", groupId);
            notify.put("userId", currentUserId);
            notify.put("username", client.getUser().getUsername());
            ServerManager.sendToUser(detail.getOwnerId(), new Message(MessageType.GROUP_JOIN_REQUEST_NOTIFY, notify));
        } else {
            client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Group is invite only")));
        }
    }

    public static void handleGroupJoinDecision(ClientHandler client, JsonNode payload) throws Exception {
        int groupId = payload.path("groupId").asInt();
        int targetUserId = payload.path("userId").asInt();
        boolean approve = payload.path("approve").asBoolean();

        String role = GroupRepo.getMemberRole(groupId, client.getUser().getId());
        if (!"OWNER".equalsIgnoreCase(role) && !"ADMIN".equalsIgnoreCase(role)) {
            client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Permission denied")));
            return;
        }

        boolean ok = GroupRepo.decideJoin(groupId, targetUserId, approve);
        if (ok) {
            ObjectNode notify = JsonUtil.createObjectNode();
            notify.put("groupId", groupId);
            notify.put("approved", approve);
            ServerManager.sendToUser(targetUserId, new Message(MessageType.GROUP_JOIN_DECISION_NOTIFY, notify));
        }
    }

    public static void handleGroupMembers(ClientHandler client, JsonNode payload) throws Exception {
        int groupId = payload.path("groupId").asInt();
        List<MemberItem> members = GroupRepo.getGroupMembersDetailed(groupId);
        for (MemberItem m : members) {
            m.setOnline(ServerManager.isUserOnline(m.getUserId()));
        }
        ObjectNode res = JsonUtil.createObjectNode();
        res.put("groupId", groupId);
        res.set("members", JsonUtil.valueToTree(members));
        client.sendMessage(new Message(MessageType.GROUP_MEMBERS_RESP, res));
    }

    public static void handleGroupKick(ClientHandler client, JsonNode payload) throws Exception {
        int groupId = payload.path("groupId").asInt();
        int targetUserId = payload.path("userId").asInt();

        String role = GroupRepo.getMemberRole(groupId, client.getUser().getId());
        if (!"OWNER".equalsIgnoreCase(role) && !"ADMIN".equalsIgnoreCase(role)) {
            client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Permission denied")));
            return;
        }

        GroupRepo.kickMember(groupId, targetUserId);
        ObjectNode notify = JsonUtil.createObjectNode();
        notify.put("groupId", groupId);
        ServerManager.sendToUser(targetUserId, new Message(MessageType.GROUP_KICK_NOTIFY, notify));

        ObjectNode leftNotify = JsonUtil.createObjectNode();
        leftNotify.put("groupId", groupId);
        leftNotify.put("userId", targetUserId);
        broadcastToGroup(groupId, new Message(MessageType.GROUP_MEMBER_LEFT, leftNotify));
    }

    public static void handleGroupLeave(ClientHandler client, JsonNode payload) throws Exception {
        int groupId = payload.path("groupId").asInt();
        int userId = client.getUser().getId();
        GroupRepo.leaveGroup(groupId, userId);

        ObjectNode leftNotify = JsonUtil.createObjectNode();
        leftNotify.put("groupId", groupId);
        leftNotify.put("userId", userId);
        broadcastToGroup(groupId, new Message(MessageType.GROUP_MEMBER_LEFT, leftNotify));
    }

    public static void handleGroupSettingsUpdate(ClientHandler client, JsonNode payload) throws Exception {
        int groupId = payload.path("groupId").asInt();
        String role = GroupRepo.getMemberRole(groupId, client.getUser().getId());
        if (!"OWNER".equalsIgnoreCase(role) && !"ADMIN".equalsIgnoreCase(role)) {
            client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Permission denied")));
            return;
        }

        String name = payload.path("name").asText();
        String desc = payload.path("description").asText(null);
        String policy = payload.path("joinPolicy").asText("OPEN");
        boolean isPublic = payload.path("isPublic").asBoolean(true);
        String avatarPath = payload.path("avatarPath").asText(null);

        GroupRepo.updateGroupSettings(groupId, name, desc, policy, isPublic, avatarPath);
        handleGroupDetail(client, payload);
    }

    public static void handleChannelList(ClientHandler client, JsonNode payload) throws Exception {
        int groupId = payload.path("groupId").asInt();
        List<ChannelItem> channels = ChannelRepo.getChannels(groupId);
        ObjectNode res = JsonUtil.createObjectNode();
        res.put("groupId", groupId);
        res.set("channels", JsonUtil.valueToTree(channels));
        client.sendMessage(new Message(MessageType.CHANNEL_LIST_RESP, res));
    }

    /** Danh sách yêu cầu vào group đang chờ — chỉ OWNER/ADMIN. */
    public static void handleJoinRequests(ClientHandler client, JsonNode payload) throws Exception {
        int groupId = payload.path("groupId").asInt();
        String role = GroupRepo.getMemberRole(groupId, client.getUser().getId());
        if (!"OWNER".equalsIgnoreCase(role) && !"ADMIN".equalsIgnoreCase(role)) {
            client.sendMessage(new Message(MessageType.GROUP_JOIN_REQUESTS_RESP,
                    JsonUtil.createObjectNode().put("groupId", groupId)));
            return;
        }
        ObjectNode res = JsonUtil.createObjectNode();
        res.put("groupId", groupId);
        res.set("requests", JsonUtil.valueToTree(GroupRepo.getJoinRequests(groupId)));
        client.sendMessage(new Message(MessageType.GROUP_JOIN_REQUESTS_RESP, res));
    }

    /** Tạo kênh text hoặc room; trả {@code ChannelItem} cho cả group. */
    public static void handleChannelCreate(ClientHandler client, JsonNode payload) throws Exception {
        int groupId = payload.path("groupId").asInt();
        String role = GroupRepo.getMemberRole(groupId, client.getUser().getId());
        if (!"OWNER".equalsIgnoreCase(role) && !"ADMIN".equalsIgnoreCase(role)) {
            client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Permission denied")));
            return;
        }
        String name = payload.path("name").asText("").trim();
        String kind = payload.path("kind").asText("TEXT");
        boolean isPrivate = payload.path("isPrivate").asBoolean(false);
        String topic = payload.path("topic").asText(null);
        if (name.isEmpty()) {
            client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Channel name is required")));
            return;
        }

        ChannelItem created = ChannelRepo.createChannel(groupId, name, kind, isPrivate, topic);
        if (created == null) {
            client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Cannot create channel")));
            return;
        }

        ObjectNode res = JsonUtil.createObjectNode();
        res.put("groupId", groupId);
        res.set("channel", JsonUtil.valueToTree(created));
        broadcastToGroup(groupId, new Message(MessageType.CHANNEL_LIST_RESP,
                channelListPayload(groupId)));
        client.sendMessage(new Message(MessageType.CHANNEL_CREATE, res));
    }

    private static ObjectNode channelListPayload(int groupId) throws Exception {
        ObjectNode payload = JsonUtil.createObjectNode();
        payload.put("groupId", groupId);
        payload.set("channels", JsonUtil.valueToTree(ChannelRepo.getChannels(groupId)));
        return payload;
    }

    public static void handleRoomJoin(ClientHandler client, JsonNode payload) throws Exception {
        int channelId = payload.path("channelId").asInt();
        int groupId = payload.path("groupId").asInt();
        if (groupId <= 0) {
            ChannelItem ch = ChannelRepo.getChannel(channelId);
            if (ch != null) {
                groupId = ch.getGroupId();
            }
        }
        User u = client.getUser();

        RoomParticipant p = new RoomParticipant(u.getId(), u.getUsername(), u.getDisplayName(), 0, false, false, false);
        RoomState state = ServerManager.joinRoom(channelId, groupId, p);
        String ip = ServerManager.getMulticastIpForChannel(channelId);

        ObjectNode res = JsonUtil.createObjectNode();
        res.put("channelId", channelId);
        res.put("groupId", groupId);
        res.put("multicastIp", ip);
        res.put("senderId", p.getSenderId());
        res.set("roomState", JsonUtil.valueToTree(state));

        // Gửi thông tin IP và RoomState cho client tham gia
        client.sendMessage(new Message(MessageType.ROOM_STATE, res));
        // Broadcast trạng thái mới cho các client khác trong group
        if (groupId > 0) {
            broadcastToGroup(groupId, new Message(MessageType.ROOM_STATE, res));
        }
    }

    public static void handleRoomLeave(ClientHandler client, JsonNode payload) throws Exception {
        int channelId = payload.path("channelId").asInt();
        int groupId = payload.path("groupId").asInt();
        if (groupId <= 0) {
            RoomState existing = ServerManager.getRoomState(channelId);
            if (existing != null && existing.getGroupId() > 0) {
                groupId = existing.getGroupId();
            } else {
                ChannelItem ch = ChannelRepo.getChannel(channelId);
                if (ch != null) {
                    groupId = ch.getGroupId();
                }
            }
        }
        RoomState remaining = ServerManager.leaveRoom(channelId, client.getUser().getId());

        ObjectNode res = JsonUtil.createObjectNode();
        res.put("channelId", channelId);
        res.put("groupId", groupId);
        if (remaining != null) {
            res.set("roomState", JsonUtil.valueToTree(remaining));
        } else {
            res.set("roomState", JsonUtil.valueToTree(new RoomState(channelId, groupId, List.of(), 0)));
        }
        if (groupId > 0) {
            broadcastToGroup(groupId, new Message(MessageType.ROOM_STATE, res));
        } else {
            client.sendMessage(new Message(MessageType.ROOM_STATE, res));
        }
    }

    /** Đồng bộ trạng thái Mic/Cam/Share Screen của thành viên trong bất kỳ Room nào. */
    public static void handleRoomMediaUpdate(ClientHandler client, JsonNode payload) throws Exception {
        int channelId = payload.path("channelId").asInt();
        boolean camOn = payload.path("camOn").asBoolean(false);
        boolean micOn = payload.path("micOn").asBoolean(false);
        boolean sharing = payload.path("sharing").asBoolean(false);

        RoomState state = ServerManager.updateParticipantMedia(channelId, client.getUser().getId(), camOn, micOn, sharing);
        if (state == null) {
            return;
        }
        int groupId = state.getGroupId();
        if (groupId <= 0) {
            ChannelItem ch = ChannelRepo.getChannel(channelId);
            if (ch != null) {
                groupId = ch.getGroupId();
            }
        }
        ObjectNode res = JsonUtil.createObjectNode();
        res.put("channelId", channelId);
        res.put("groupId", groupId);
        res.set("roomState", JsonUtil.valueToTree(state));
        if (groupId > 0) {
            broadcastToGroup(groupId, new Message(MessageType.ROOM_STATE, res));
        } else {
            client.sendMessage(new Message(MessageType.ROOM_STATE, res));
        }
    }

    private static void broadcastToGroup(int groupId, Message message) {
        try {
            ServerManager.invalidateGroupCache(groupId);
            List<Integer> memberIds = GroupRepo.getGroupMembers(groupId);
            ServerManager.sendToUsers(memberIds, message);
        } catch (Exception e) {
            System.err.println("[GroupHandler] broadcastToGroup error: " + e.getMessage());
        }
    }
}
