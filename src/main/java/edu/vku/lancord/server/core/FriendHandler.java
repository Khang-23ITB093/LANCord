package edu.vku.lancord.server.core;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import edu.vku.lancord.common.model.FriendItem;
import edu.vku.lancord.common.model.FriendRequestItem;
import edu.vku.lancord.common.model.User;
import edu.vku.lancord.common.protocol.JsonUtil;
import edu.vku.lancord.common.protocol.Message;
import edu.vku.lancord.common.protocol.MessageType;
import edu.vku.lancord.server.db.FriendRepo;
import edu.vku.lancord.server.observe.EventKind;
import edu.vku.lancord.server.observe.ServerEventBus;

import java.util.List;

/**
 * Dedicated handler for Friends & Directory management messages (UI v2).
 */
public class FriendHandler {

    public static void handleUserSearch(ClientHandler client, JsonNode payload) throws Exception {
        String query = payload.hasNonNull("query") ? payload.get("query").asText() : "";
        List<User> users = FriendRepo.searchUsers(query, client.getUser().getId());

        ObjectNode resp = JsonUtil.createObjectNode();
        resp.set("users", JsonUtil.valueToTree(users));
        client.sendMessage(new Message(MessageType.USER_SEARCH_RESP, resp));
    }

    public static void handleFriendRequestSend(ClientHandler client, JsonNode payload) throws Exception {
        int toUserId = payload.hasNonNull("userId") ? payload.get("userId").asInt() : 0;
        if (toUserId <= 0 || toUserId == client.getUser().getId()) {
            client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Invalid target user ID")));
            return;
        }

        FriendRequestItem item = FriendRepo.sendRequest(client.getUser().getId(), toUserId);
        if (item != null) {
            // Notify target user if online
            ClientHandler targetHandler = ServerManager.getHandler(toUserId);
            if (targetHandler != null) {
                targetHandler.sendMessage(new Message(MessageType.FRIEND_REQUEST_NOTIFY, JsonUtil.valueToTree(item)));
            }
            handleFriendList(client, payload);
            ServerEventBus.publish(EventKind.SERVER_START, client.getUser().getUsername(),
                    "Sent friend request to userId #" + toUserId);
        } else {
            client.sendMessage(new Message(MessageType.ERROR,
                    JsonUtil.valueToTree("Cannot send friend request (already friends, pending, or blocked)")));
        }
    }

    public static void handleFriendRequestCancel(ClientHandler client, JsonNode payload) throws Exception {
        int toUserId = payload.hasNonNull("userId") ? payload.get("userId").asInt() : 0;
        if (toUserId <= 0) {
            client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Invalid target user ID")));
            return;
        }
        boolean cancelled = FriendRepo.cancelRequest(client.getUser().getId(), toUserId);
        if (cancelled) {
            ServerEventBus.publish(EventKind.SERVER_START, client.getUser().getUsername(),
                    "Cancelled friend request to userId #" + toUserId);
            handleFriendList(client, payload);
            ClientHandler targetHandler = ServerManager.getHandler(toUserId);
            if (targetHandler != null) {
                ObjectNode notify = JsonUtil.createObjectNode();
                notify.put("cancelled", true);
                notify.put("fromUserId", client.getUser().getId());
                targetHandler.sendMessage(new Message(MessageType.FRIEND_REQUEST_NOTIFY, notify));
                handleFriendList(targetHandler, payload);
            }
        } else {
            client.sendMessage(new Message(MessageType.ERROR,
                    JsonUtil.valueToTree("Friend request was already handled or cancelled")));
            handleFriendList(client, payload);
        }
    }

    public static void handleFriendRespond(ClientHandler client, JsonNode payload) throws Exception {
        int requestId = payload.hasNonNull("requestId") ? payload.get("requestId").asInt() : 0;
        boolean accept = payload.hasNonNull("accept") && payload.get("accept").asBoolean();

        int requesterId = FriendRepo.getRequestSenderId(requestId);
        boolean updated = FriendRepo.respondRequest(requestId, client.getUser().getId(), accept);
        if (updated) {
            ServerEventBus.publish(EventKind.SERVER_START, client.getUser().getUsername(),
                    (accept ? "Accepted" : "Declined") + " friend request #" + requestId);
            handleFriendList(client, payload);
            if (requesterId > 0) {
                ClientHandler requesterHandler = ServerManager.getHandler(requesterId);
                if (requesterHandler != null) {
                    handleFriendList(requesterHandler, payload);
                }
            }
        } else {
            client.sendMessage(new Message(MessageType.ERROR,
                    JsonUtil.valueToTree("Friend request was cancelled or no longer exists")));
            handleFriendList(client, payload);
        }
    }

    public static void handleFriendList(ClientHandler client, JsonNode payload) throws Exception {
        int userId = client.getUser().getId();
        List<FriendItem> friends = FriendRepo.getFriends(userId);
        List<FriendRequestItem> incoming = FriendRepo.getIncomingRequests(userId);
        List<Integer> outgoing = FriendRepo.getOutgoingRequestUserIds(userId);

        ObjectNode resp = JsonUtil.createObjectNode();
        resp.set("friends", JsonUtil.valueToTree(friends));
        resp.set("incoming", JsonUtil.valueToTree(incoming));
        resp.set("outgoing", JsonUtil.valueToTree(outgoing));
        client.sendMessage(new Message(MessageType.FRIEND_LIST_RESP, resp));
    }
}
