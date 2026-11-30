package edu.vku.lancord.server.core;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import edu.vku.lancord.common.model.ConversationItem;
import edu.vku.lancord.common.model.ReadReceipt;
import edu.vku.lancord.common.protocol.JsonUtil;
import edu.vku.lancord.common.protocol.Message;
import edu.vku.lancord.common.protocol.MessageType;
import edu.vku.lancord.server.db.ConversationReadRepo;

import java.sql.Timestamp;
import java.util.List;

/**
 * Dedicated handler for Conversations, Unread counts, and Read Receipts (UI v2).
 */
public class ConversationHandler {

    public static void handleGetConversations(ClientHandler client, JsonNode payload) throws Exception {
        int userId = client.getUser().getId();
        List<ConversationItem> convs = ConversationReadRepo.getConversations(userId);
        int totalUnread = ConversationReadRepo.getTotalUnread(userId);

        ObjectNode resp = JsonUtil.createObjectNode();
        resp.set("conversations", JsonUtil.valueToTree(convs));
        resp.put("totalUnread", totalUnread);
        client.sendMessage(new Message(MessageType.CONVERSATIONS_RESP, resp));
    }

    public static void handleMarkRead(ClientHandler client, JsonNode payload) throws Exception {
        int userId = client.getUser().getId();
        String contextType = payload.hasNonNull("contextType") ? payload.get("contextType").asText() : "DM";
        int contextId = payload.hasNonNull("contextId") ? payload.get("contextId").asInt() : 0;
        int lastMessageId = payload.hasNonNull("lastMessageId") ? payload.get("lastMessageId").asInt() : 0;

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
            List<Integer> members = groupId == 1 ? List.of() : ServerManager.getGroupMembersCached(groupId);
            ReadReceipt receipt = new ReadReceipt(
                    "GROUP", contextId, userId, lastMessageId, new Timestamp(System.currentTimeMillis())
            );
            Message msg = new Message(MessageType.READ_RECEIPT, JsonUtil.valueToTree(receipt));
            if (contextId == 1 || groupId == 1) {
                ServerManager.broadcastExcluding(userId, msg);
            } else {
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
        }
    }
}
