package edu.vku.lancord.server.core;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import edu.vku.lancord.common.model.ChannelItem;
import edu.vku.lancord.common.model.ConversationItem;
import edu.vku.lancord.common.model.ReadReceipt;
import edu.vku.lancord.common.protocol.JsonUtil;
import edu.vku.lancord.common.protocol.Message;
import edu.vku.lancord.common.protocol.MessageType;
import edu.vku.lancord.server.db.ChannelRepo;
import edu.vku.lancord.server.db.ConversationReadRepo;
import edu.vku.lancord.server.db.GroupRepo;

import java.sql.Timestamp;
import java.util.List;

/**
 * Dedicated handler for Conversations, Unread counts, and Read Receipts (UI v2).
 */
public class ConversationHandler {

    public static void handleGetConversations(ClientHandler client, JsonNode payload) throws Exception {
        int userId = client.getUser().getId();
        List<ConversationItem> convs = ConversationReadRepo.getConversations(userId);
        int totalUnread = 0;
        for (ConversationItem item : convs) {
            totalUnread += item.getUnreadCount();
        }

        ObjectNode resp = JsonUtil.createObjectNode();
        resp.set("conversations", JsonUtil.valueToTree(convs));
        resp.put("totalUnread", totalUnread);
        client.sendMessage(new Message(MessageType.CONVERSATIONS_RESP, resp));
    }

    public static void handleMarkRead(ClientHandler client, JsonNode payload) throws Exception {
        int userId = client.getUser().getId();
        String rawType = payload != null ? payload.path("contextType").asText("DM") : "DM";
        String contextType = "GROUP".equalsIgnoreCase(rawType) ? "GROUP" : "DM";
        int contextId = payload != null ? payload.path("contextId").asInt(0) : 0;
        int lastMessageId = payload != null ? payload.path("lastMessageId").asInt(0) : 0;

        if (contextId <= 0 || lastMessageId <= 0) {
            return;
        }
        if ("DM".equals(contextType)) {
            if (contextId == userId) {
                return;
            }
        } else {
            ChannelItem ch = ChannelRepo.getChannel(contextId);
            if (ch == null || ch.getGroupId() <= 0 || GroupRepo.getMemberRole(ch.getGroupId(), userId) == null) {
                client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("You are not a member of this group")));
                return;
            }
        }

        ConversationReadRepo.markRead(userId, contextType, contextId, lastMessageId);

        // Notify DM peer or online GROUP members that messages were seen
        if ("DM".equalsIgnoreCase(contextType)) {
            ClientHandler peerHandler = ServerManager.getHandler(contextId);
            if (peerHandler != null) {
                ReadReceipt receipt = new ReadReceipt(
                        "DM", userId, userId, lastMessageId, new Timestamp(System.currentTimeMillis())
                );
                peerHandler.sendMessage(new Message(MessageType.READ_RECEIPT, JsonUtil.valueToTree(receipt)));
            }
        } else if ("GROUP".equalsIgnoreCase(contextType) && contextId > 0) {
            int groupId = ServerManager.getGroupIdForChannelCached(contextId);
            if (groupId > 0) {
                List<Integer> members = ServerManager.getGroupMembersCached(groupId);
                ReadReceipt receipt = new ReadReceipt(
                        "GROUP", contextId, userId, lastMessageId, new Timestamp(System.currentTimeMillis())
                );
                Message msg = new Message(MessageType.READ_RECEIPT, JsonUtil.valueToTree(receipt));
                for (int memberId : members) {
                    if (memberId != userId) {
                        ServerManager.sendToUser(memberId, msg);
                    }
                }
            }
        }

        // Send unread update back to current client (now 0)
        ObjectNode update = JsonUtil.createObjectNode();
        update.put("contextType", contextType);
        update.put("contextId", contextId);
        update.put("unreadCount", 0);
        client.sendMessage(new Message(MessageType.UNREAD_UPDATE, update));
    }

    public static void pushConversationsAndUnread(ClientHandler client) {
        try {
            handleGetConversations(client, null);
        } catch (Exception e) {
            System.err.println("[ConversationHandler] Failed to push conversations: " + e.getMessage());
        }
    }

    public static void onNewMessageSent(int senderId, String contextType, int receiverId, int messageId) {
        if ("DM".equalsIgnoreCase(contextType)) {
            ClientHandler peer = ServerManager.getHandler(receiverId);
            if (peer != null) {
                try {
                    int unread = ConversationReadRepo.getUnreadCount(receiverId, "DM", senderId);
                    ObjectNode update = JsonUtil.createObjectNode();
                    update.put("contextType", "DM");
                    update.put("contextId", senderId);
                    update.put("unreadCount", unread);
                    peer.sendMessage(new Message(MessageType.UNREAD_UPDATE, update));
                } catch (Exception e) {
                    System.err.println("[ConversationHandler] Failed to update unread: " + e.getMessage());
                }
            }
        } else if ("GROUP".equalsIgnoreCase(contextType) && receiverId > 0) {
            int groupId = ServerManager.getGroupIdForChannelCached(receiverId);
            if (groupId <= 0) {
                return;
            }
            for (int memberId : ServerManager.getGroupMembersCached(groupId)) {
                if (memberId == senderId) {
                    continue;
                }
                ClientHandler memberHandler = ServerManager.getHandler(memberId);
                if (memberHandler != null) {
                    try {
                        int unread = ConversationReadRepo.getUnreadCount(memberId, "GROUP", receiverId);
                        ObjectNode update = JsonUtil.createObjectNode();
                        update.put("contextType", "GROUP");
                        update.put("contextId", receiverId);
                        update.put("unreadCount", unread);
                        memberHandler.sendMessage(new Message(MessageType.UNREAD_UPDATE, update));
                    } catch (Exception e) {
                        System.err.println("[ConversationHandler] Failed to update group unread: " + e.getMessage());
                    }
                }
            }
        }
    }
}
