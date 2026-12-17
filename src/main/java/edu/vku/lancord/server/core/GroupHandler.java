package edu.vku.lancord.server.core;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import edu.vku.lancord.common.model.*;
import edu.vku.lancord.common.protocol.JsonUtil;
import edu.vku.lancord.common.protocol.Message;
import edu.vku.lancord.common.protocol.MessageType;
import edu.vku.lancord.server.db.ChannelRepo;
import edu.vku.lancord.server.db.GroupRepo;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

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
        if (detail != null && !isActiveMember(groupId, currentUserId)) {
            if (!detail.isPublic()) {
                client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Group is private")));
                return;
            }
            detail.setChannels(List.of());
        }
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

        GroupRepo.MembershipInfo info = GroupRepo.getMembershipInfo(groupId, currentUserId);
        if (info != null) {
            if (info.isBanned()) {
                client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("You are banned from this group")));
                return;
            }
            if (info.isActive()) {
                ObjectNode res = JsonUtil.createObjectNode();
                res.put("groupId", groupId);
                res.put("status", "JOINED");
                client.sendMessage(new Message(MessageType.GROUP_JOIN_RESP, res));
                return;
            }
            if (info.isPending()) {
                ObjectNode res = JsonUtil.createObjectNode();
                res.put("groupId", groupId);
                res.put("status", "PENDING");
                client.sendMessage(new Message(MessageType.GROUP_JOIN_RESP, res));
                return;
            }
        }

        String policy = detail.getJoinPolicy() != null ? detail.getJoinPolicy() : "OPEN";
        ObjectNode res = JsonUtil.createObjectNode();
        res.put("groupId", groupId);

        if ("OPEN".equalsIgnoreCase(policy)) {
            GroupRepo.addUserToGroup(groupId, currentUserId);
            ServerManager.invalidateGroupCache(groupId);
            res.put("status", "JOINED");
            client.sendMessage(new Message(MessageType.GROUP_JOIN_RESP, res));
        } else if ("APPROVAL".equalsIgnoreCase(policy)) {
            boolean inserted = GroupRepo.requestJoin(groupId, currentUserId);
            res.put("status", "PENDING");
            client.sendMessage(new Message(MessageType.GROUP_JOIN_RESP, res));
            if (inserted) {
                String displayName = client.getUser().getDisplayName();
                notifyManagersJoinState(groupId, detail.getOwnerId(), detail.getName(),
                        currentUserId, client.getUser().getUsername(), displayName, false);
            }
        } else {
            client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Group is invite only")));
        }
    }

    public static void handleGroupJoinCancel(ClientHandler client, JsonNode payload) throws Exception {
        int groupId = payload.path("groupId").asInt();
        int currentUserId = client.getUser().getId();
        boolean cancelled = GroupRepo.cancelJoinRequest(groupId, currentUserId);

        ObjectNode res = JsonUtil.createObjectNode();
        res.put("groupId", groupId);

        if (cancelled) {
            res.put("status", "NONE");
            client.sendMessage(new Message(MessageType.GROUP_JOIN_RESP, res));

            GroupDetail detail = GroupRepo.getGroupDetail(groupId, currentUserId);
            int ownerId = detail != null ? detail.getOwnerId() : 0;
            String groupName = detail != null ? detail.getName() : "group";
            notifyManagersJoinState(groupId, ownerId, groupName,
                    currentUserId, client.getUser().getUsername(), client.getUser().getDisplayName(), true);
            return;
        }

        // Nếu không có request PENDING để hủy: trả về trạng thái thật (vd đã được duyệt JOINED)
        GroupRepo.MembershipInfo info = GroupRepo.getMembershipInfo(groupId, currentUserId);
        if (info != null && info.isActive()) {
            res.put("status", "JOINED");
            client.sendMessage(new Message(MessageType.GROUP_JOIN_RESP, res));
        } else if (info != null && info.isBanned()) {
            client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("You are banned from this group")));
        } else {
            res.put("status", "NONE");
            client.sendMessage(new Message(MessageType.GROUP_JOIN_RESP, res));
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
        GroupDetail detail = GroupRepo.getGroupDetail(groupId, client.getUser().getId());
        int ownerId = detail != null ? detail.getOwnerId() : 0;
        String groupName = detail != null ? detail.getName() : "group";

        if (ok) {
            ServerManager.invalidateGroupCache(groupId);
            ObjectNode notify = JsonUtil.createObjectNode();
            notify.put("groupId", groupId);
            notify.put("approved", approve);
            ServerManager.sendToUser(targetUserId, new Message(MessageType.GROUP_JOIN_DECISION_NOTIFY, notify));
        } else {
            client.sendMessage(new Message(MessageType.ERROR,
                    JsonUtil.valueToTree("Join request was already cancelled or handled")));
        }
        notifyManagersJoinState(groupId, ownerId, groupName, targetUserId, null, null, true);
    }

    private static void notifyManagersJoinState(int groupId, int fallbackOwnerId, String groupName,
                                                int targetUserId, String username, String displayName,
                                                boolean cancelled) throws Exception {
        List<Integer> managers = GroupRepo.getGroupManagers(groupId);
        if (managers.isEmpty() && fallbackOwnerId > 0) {
            managers = List.of(fallbackOwnerId);
        }
        List<JoinRequestItem> latestRequests = GroupRepo.getJoinRequests(groupId);
        ObjectNode listResp = JsonUtil.createObjectNode();
        listResp.put("groupId", groupId);
        listResp.put("push", true);
        listResp.set("requests", JsonUtil.valueToTree(latestRequests));
        Message listMsg = new Message(MessageType.GROUP_JOIN_REQUESTS_RESP, listResp);

        for (int managerId : managers) {
            ClientHandler mh = ServerManager.getHandler(managerId);
            if (mh == null) {
                continue;
            }
            mh.sendMessage(listMsg);
            int pendingTotal = GroupRepo.countPendingJoinRequestsForManager(managerId);
            ObjectNode notify = JsonUtil.createObjectNode();
            notify.put("groupId", groupId);
            if (groupName != null) {
                notify.put("groupName", groupName);
            }
            notify.put("userId", targetUserId);
            notify.put("cancelled", cancelled);
            notify.put("pendingTotal", pendingTotal);
            if (username != null) {
                notify.put("username", username);
            }
            if (displayName != null && !displayName.isBlank()) {
                notify.put("displayName", displayName);
            }
            mh.sendMessage(new Message(MessageType.GROUP_JOIN_REQUEST_NOTIFY, notify));
        }
    }

    public static void handleGroupMembers(ClientHandler client, JsonNode payload) throws Exception {
        int groupId = payload.path("groupId").asInt();
        if (!isActiveMember(groupId, client.getUser().getId())) {
            client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("You are not a member of this group")));
            return;
        }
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
        int actorId = client.getUser().getId();
        if (targetUserId <= 0 || targetUserId == actorId) {
            client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Invalid target member")));
            return;
        }

        String role = GroupRepo.getMemberRole(groupId, actorId);
        if (!"OWNER".equalsIgnoreCase(role) && !"ADMIN".equalsIgnoreCase(role)) {
            client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Permission denied")));
            return;
        }
        String targetRole = GroupRepo.getMemberRole(groupId, targetUserId);
        if (targetRole == null) {
            client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("User is not a member of this group")));
            return;
        }
        if ("OWNER".equalsIgnoreCase(targetRole)
                || ("ADMIN".equalsIgnoreCase(role) && "ADMIN".equalsIgnoreCase(targetRole))) {
            client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Insufficient role to kick this member")));
            return;
        }

        boolean kicked = GroupRepo.kickMember(groupId, targetUserId);
        if (!kicked) {
            client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Cannot remove member")));
            return;
        }
        ServerManager.invalidateGroupCache(groupId);
        ServerManager.evictUserFromGroupRooms(groupId, targetUserId);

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
        String role = GroupRepo.getMemberRole(groupId, userId);
        if (role == null) {
            client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("You are not a member of this group")));
            return;
        }
        if ("OWNER".equalsIgnoreCase(role)) {
            client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Group owner cannot leave the group")));
            return;
        }
        if (!GroupRepo.leaveGroup(groupId, userId)) {
            return;
        }
        ServerManager.invalidateGroupCache(groupId);
        ServerManager.evictUserFromGroupRooms(groupId, userId);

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

        String name = payload.path("name").asText("").trim();
        if (name.isEmpty() || name.length() > 100) {
            client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Group name must be 1-100 characters")));
            return;
        }
        String desc = payload.path("description").asText(null);
        if (desc != null && desc.length() > 200) {
            desc = desc.substring(0, 200);
        }
        String rawPolicy = payload.path("joinPolicy").asText("OPEN");
        String policy = ("APPROVAL".equalsIgnoreCase(rawPolicy) || "INVITE_ONLY".equalsIgnoreCase(rawPolicy))
                ? rawPolicy.toUpperCase() : "OPEN";
        boolean isPublic = payload.path("isPublic").asBoolean(true);
        String avatarPath = payload.hasNonNull("avatarPath") ? payload.get("avatarPath").asText().trim() : null;
        if (avatarPath != null && (avatarPath.length() > 255 || avatarPath.contains(".."))) {
            client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Invalid avatar path")));
            return;
        }

        GroupRepo.updateGroupSettings(groupId, name, desc, policy, isPublic, avatarPath);
        handleGroupDetail(client, payload);
    }

    public static void handleChannelList(ClientHandler client, JsonNode payload) throws Exception {
        int groupId = payload.path("groupId").asInt();
        if (!isActiveMember(groupId, client.getUser().getId())) {
            client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("You are not a member of this group")));
            return;
        }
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

    /** Tạo kênh text hoặc room; chỉ OWNER được phép. */
    public static void handleChannelCreate(ClientHandler client, JsonNode payload) throws Exception {
        int groupId = payload.path("groupId").asInt();
        String role = GroupRepo.getMemberRole(groupId, client.getUser().getId());
        if (!"OWNER".equalsIgnoreCase(role)) {
            client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Only group owner can create channels or rooms")));
            return;
        }
        String name = payload.path("name").asText("").trim();
        String rawKind = payload.path("kind").asText("TEXT");
        String kind = "ROOM".equalsIgnoreCase(rawKind) ? "ROOM" : "TEXT";
        boolean isPrivate = payload.path("isPrivate").asBoolean(false);
        String topic = payload.path("topic").asText(null);
        if (name.isEmpty() || name.length() > 100) {
            client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Channel name must be 1-100 characters")));
            return;
        }
        if (topic != null && topic.length() > 255) {
            topic = topic.substring(0, 255);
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
        ChannelItem ch = ChannelRepo.getChannel(channelId);
        if (ch == null || !"ROOM".equalsIgnoreCase(ch.getKind()) || ch.getGroupId() <= 0) {
            client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Room not found")));
            return;
        }
        int groupId = ch.getGroupId();
        User u = client.getUser();
        if (!isActiveMember(groupId, u.getId())) {
            client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("You are not a member of this group")));
            return;
        }

        RoomParticipant p = new RoomParticipant(u.getId(), u.getUsername(), u.getDisplayName(), 0, false, false, false);
        RoomState state = ServerManager.joinRoom(channelId, groupId, p);
        String ip = ServerManager.getMulticastIpForChannel(channelId);
        String mediaKey = ServerManager.getMediaKeyForChannel(channelId);

        ObjectNode res = JsonUtil.createObjectNode();
        res.put("channelId", channelId);
        res.put("groupId", groupId);
        res.put("multicastIp", ip);
        res.put("mediaKey", mediaKey);
        res.put("senderId", p.getSenderId());
        res.set("roomState", JsonUtil.valueToTree(state));

        // Gửi thông tin IP và RoomState cho client tham gia, broadcast cho các thành viên khác
        ObjectNode selfRes = res.deepCopy();
        selfRes.set("peerIps", JsonUtil.valueToTree(resolveRoomPeerIps(state, u.getId(), client)));
        client.sendMessage(new Message(MessageType.ROOM_STATE, selfRes));
        for (int memberId : GroupRepo.getGroupMembers(groupId)) {
            if (memberId != u.getId()) {
                ClientHandler memberHandler = ServerManager.getHandler(memberId);
                if (memberHandler != null) {
                    ObjectNode memberRes = res.deepCopy();
                    memberRes.set("peerIps", JsonUtil.valueToTree(resolveRoomPeerIps(state, memberId, memberHandler)));
                    memberHandler.sendMessage(new Message(MessageType.ROOM_STATE, memberRes));
                }
            }
        }
    }

    public static void handleRoomLeave(ClientHandler client, JsonNode payload) throws Exception {
        int channelId = payload.path("channelId").asInt();
        RoomState existing = ServerManager.getRoomState(channelId);
        ChannelItem ch = ChannelRepo.getChannel(channelId);
        int groupId = existing != null && existing.getGroupId() > 0
                ? existing.getGroupId()
                : (ch != null ? ch.getGroupId() : 0);
        int userId = client.getUser().getId();
        if (groupId <= 0 || !isActiveMember(groupId, userId) || !ServerManager.isUserInRoom(channelId, userId)) {
            return;
        }
        RoomState remaining = ServerManager.leaveRoom(channelId, userId);

        ObjectNode res = JsonUtil.createObjectNode();
        res.put("channelId", channelId);
        res.put("groupId", groupId);
        if (remaining != null) {
            res.put("mediaKey", ServerManager.getMediaKeyForChannel(channelId));
        }
        RoomState statePayload = remaining != null
                ? remaining
                : new RoomState(channelId, groupId, List.of(), 0);
        res.set("roomState", JsonUtil.valueToTree(statePayload));
        ServerManager.invalidateGroupCache(groupId);
        for (int memberId : GroupRepo.getGroupMembers(groupId)) {
            ClientHandler memberHandler = ServerManager.getHandler(memberId);
            if (memberHandler != null) {
                ObjectNode memberRes = res.deepCopy();
                memberRes.set("peerIps", JsonUtil.valueToTree(resolveRoomPeerIps(statePayload, memberId, memberHandler)));
                memberHandler.sendMessage(new Message(MessageType.ROOM_STATE, memberRes));
            }
        }
    }

    private static List<String> resolveRoomPeerIps(RoomState state, int recipientUserId, ClientHandler recipientHandler) {
        if (state == null || state.getParticipants() == null || state.getParticipants().isEmpty()) {
            return List.of();
        }
        Set<String> uniqueIps = new LinkedHashSet<>();
        for (RoomParticipant p : state.getParticipants()) {
            if (p.getUserId() == recipientUserId) {
                continue;
            }
            ClientHandler other = ServerManager.getHandler(p.getUserId());
            String ip = ClientHandler.resolvePeerLanIp(other, recipientHandler);
            if (ip != null && !ip.isBlank()) {
                uniqueIps.add(ip);
            }
        }
        return new ArrayList<>(uniqueIps);
    }

    /** Đồng bộ trạng thái Mic/Cam/Share Screen của thành viên trong bất kỳ Room nào. */
    public static void handleRoomMediaUpdate(ClientHandler client, JsonNode payload) throws Exception {
        int channelId = payload.path("channelId").asInt();
        boolean camOn = payload.path("camOn").asBoolean(false);
        boolean micOn = payload.path("micOn").asBoolean(false);
        boolean sharing = payload.path("sharing").asBoolean(false);

        ChannelItem ch = ChannelRepo.getChannel(channelId);
        if (ch == null || !"ROOM".equalsIgnoreCase(ch.getKind()) || ch.getGroupId() <= 0) {
            return;
        }
        int resolvedGroupId = ch.getGroupId();
        if (!isActiveMember(resolvedGroupId, client.getUser().getId())) {
            return;
        }

        RoomState state = ServerManager.updateParticipantMedia(channelId, client.getUser().getId(), camOn, micOn, sharing);
        if (state == null) {
            return;
        }
        ObjectNode res = JsonUtil.createObjectNode();
        res.put("channelId", channelId);
        res.put("groupId", resolvedGroupId);
        res.set("roomState", JsonUtil.valueToTree(state));
        broadcastToGroup(resolvedGroupId, new Message(MessageType.ROOM_STATE, res));
    }

    private static boolean isActiveMember(int groupId, int userId) throws Exception {
        return groupId > 0 && userId > 0 && GroupRepo.getMemberRole(groupId, userId) != null;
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
