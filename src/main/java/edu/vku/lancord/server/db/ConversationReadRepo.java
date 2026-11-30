package edu.vku.lancord.server.db;

import edu.vku.lancord.common.model.CallLogFormatter;
import edu.vku.lancord.common.model.ConversationItem;
import edu.vku.lancord.server.core.ServerManager;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ConversationReadRepo {

    public static void markRead(int userId, String contextType, int contextId, int lastMessageId) throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        String sql = "INSERT INTO conversation_reads (user_id, context_type, context_id, last_read_message_id) " +
                "VALUES (?, ?, ?, ?) " +
                "ON DUPLICATE KEY UPDATE last_read_message_id = GREATEST(last_read_message_id, VALUES(last_read_message_id)), " +
                "updated_at = CURRENT_TIMESTAMP";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setString(2, contextType);
            stmt.setInt(3, contextId);
            stmt.setInt(4, lastMessageId);
            stmt.executeUpdate();
        }
    }

    public static int getLastReadMessageId(int userId, String contextType, int contextId) throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        String sql = "SELECT last_read_message_id FROM conversation_reads " +
                "WHERE user_id = ? AND context_type = ? AND context_id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setString(2, contextType);
            stmt.setInt(3, contextId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("last_read_message_id");
                }
            }
        }
        return 0;
    }

    public static int getUnreadCount(int userId, String contextType, int contextId) throws SQLException {
        int lastReadId = getLastReadMessageId(userId, contextType, contextId);
        Connection conn = DatabaseManager.getConnection();
        if ("DM".equalsIgnoreCase(contextType)) {
            String sql = "SELECT COUNT(*) FROM messages " +
                    "WHERE type = 'DM' AND receiver_id = ? AND sender_id = ? AND id > ?";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, userId);
                stmt.setInt(2, contextId);
                stmt.setInt(3, lastReadId);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        return rs.getInt(1);
                    }
                }
            }
        } else {
            String sql = "SELECT COUNT(*) FROM messages " +
                    "WHERE type = 'GROUP' AND receiver_id = ? AND (sender_id IS NULL OR sender_id <> ?) AND id > ?";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, contextId);
                stmt.setInt(2, userId);
                stmt.setInt(3, lastReadId);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        return rs.getInt(1);
                    }
                }
            }
        }
        return 0;
    }

    /**
     * ID tin nhắn mới nhất mà phía bên kia đã đọc trong hội thoại.
     * - DM: bản ghi của chính đối phương ({@code user_id = contextId, context_id = viewerId}).
     * - GROUP: {@code MAX(last_read_message_id)} của các thành viên ACTIVE khác trong channel.
     */
    public static int getPeerLastReadMessageId(String contextType, int viewerId, int contextId) throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        if ("DM".equalsIgnoreCase(contextType)) {
            return getLastReadMessageId(contextId, "DM", viewerId);
        }
        String sql = "SELECT COALESCE(MAX(cr.last_read_message_id), 0) FROM conversation_reads cr "
                + "JOIN channels c ON c.id = cr.context_id "
                + "JOIN group_members gm ON gm.group_id = c.group_id AND gm.user_id = cr.user_id AND gm.status = 'ACTIVE' "
                + "WHERE cr.context_type = 'GROUP' AND cr.context_id = ? AND cr.user_id <> ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, contextId);
            stmt.setInt(2, viewerId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        return 0;
    }

    public static List<ConversationItem> getConversations(int userId) throws SQLException {
        List<ConversationItem> result = new ArrayList<>();
        Connection conn = DatabaseManager.getConnection();

        // 1. DM conversations: find peers from messages
        String dmPeersSql = "SELECT DISTINCT CASE WHEN sender_id = ? THEN receiver_id ELSE sender_id END AS peer_id " +
                "FROM messages WHERE type = 'DM' AND (sender_id = ? OR receiver_id = ?)";
        List<Integer> peerIds = new ArrayList<>();
        try (PreparedStatement stmt = conn.prepareStatement(dmPeersSql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, userId);
            stmt.setInt(3, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    int pid = rs.getInt("peer_id");
                    if (pid > 0 && pid != userId) {
                        peerIds.add(pid);
                    }
                }
            }
        }

        for (int peerId : peerIds) {
            String peerSql = "SELECT username, display_name, avatar_path FROM users WHERE id = ?";
            String username = "";
            String displayName = "";
            String avatarPath = "";
            boolean peerFound = false;
            try (PreparedStatement stmt = conn.prepareStatement(peerSql)) {
                stmt.setInt(1, peerId);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        peerFound = true;
                        username = rs.getString("username");
                        displayName = rs.getString("display_name");
                        avatarPath = rs.getString("avatar_path");
                    }
                }
            }
            if (!peerFound) {
                continue;
            }

            // Latest message
            String lastMsgSql = "SELECT id, sender_id, content, kind, created_at FROM messages " +
                    "WHERE type = 'DM' AND ((sender_id = ? AND receiver_id = ?) OR (sender_id = ? AND receiver_id = ?)) " +
                    "ORDER BY id DESC LIMIT 1";
            int lastMsgId = 0;
            String preview = "";
            Timestamp lastMsgAt = null;
            try (PreparedStatement stmt = conn.prepareStatement(lastMsgSql)) {
                stmt.setInt(1, userId);
                stmt.setInt(2, peerId);
                stmt.setInt(3, peerId);
                stmt.setInt(4, userId);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        lastMsgId = rs.getInt("id");
                        int senderId = rs.getInt("sender_id");
                        String kind = rs.getString("kind");
                        String rawContent = rs.getString("content");
                        if ("STICKER".equalsIgnoreCase(kind)) {
                            preview = "Đã gửi một sticker";
                        } else if (CallLogFormatter.isCallLog(rawContent)) {
                            preview = CallLogFormatter.formatPreview(rawContent, senderId == userId);
                        } else {
                            preview = rawContent;
                        }
                        lastMsgAt = rs.getTimestamp("created_at");
                    }
                }
            }

            int unread = getUnreadCount(userId, "DM", peerId);
            boolean online = ServerManager.isUserOnline(peerId);
            String title = (displayName != null && !displayName.isBlank()) ? displayName : username;

            result.add(new ConversationItem(
                    "DM", peerId, 0, title, avatarPath, preview, lastMsgAt, lastMsgId, unread, online
            ));
        }

        // 2. Group text channel conversations where user is an ACTIVE member
        String groupChannelSql = "SELECT c.id AS channel_id, c.name AS channel_name, g.id AS group_id, g.name AS group_name, g.avatar_path " +
                "FROM group_members gm " +
                "JOIN chat_groups g ON gm.group_id = g.id " +
                "JOIN channels c ON c.group_id = g.id AND c.kind = 'TEXT' " +
                "WHERE gm.user_id = ? AND gm.status = 'ACTIVE'";
        try (PreparedStatement stmt = conn.prepareStatement(groupChannelSql)) {
            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    int channelId = rs.getInt("channel_id");
                    int groupId = rs.getInt("group_id");
                    String channelName = rs.getString("channel_name");
                    String groupName = rs.getString("group_name");
                    String avatarPath = rs.getString("avatar_path");

                    int lastMsgId = 0;
                    String preview = "";
                    Timestamp lastMsgAt = null;
                    String lastGroupMsgSql = "SELECT m.id, m.sender_id, m.content, m.kind, m.created_at, " +
                            "COALESCE(NULLIF(u.display_name, ''), u.username) AS sender_label " +
                            "FROM messages m LEFT JOIN users u ON m.sender_id = u.id " +
                            "WHERE m.type = 'GROUP' AND m.receiver_id = ? ORDER BY m.id DESC LIMIT 1";
                    try (PreparedStatement msgStmt = conn.prepareStatement(lastGroupMsgSql)) {
                        msgStmt.setInt(1, channelId);
                        try (ResultSet mrs = msgStmt.executeQuery()) {
                            if (mrs.next()) {
                                lastMsgId = mrs.getInt("id");
                                int senderId = mrs.getInt("sender_id");
                                String kind = mrs.getString("kind");
                                String raw = mrs.getString("content");
                                String senderLabel = senderId == userId ? "Bạn" : mrs.getString("sender_label");
                                String body = "STICKER".equalsIgnoreCase(kind)
                                        ? "đã gửi sticker"
                                        : (CallLogFormatter.isCallLog(raw)
                                            ? CallLogFormatter.formatPreview(raw, senderId == userId)
                                            : (raw != null ? raw : ""));
                                preview = (senderLabel != null && !senderLabel.isBlank()) ? (senderLabel + ": " + body) : body;
                                lastMsgAt = mrs.getTimestamp("created_at");
                            }
                        }
                    }

                    int unread = getUnreadCount(userId, "GROUP", channelId);
                    String title = groupName + " · #" + channelName;
                    result.add(new ConversationItem(
                            "GROUP", channelId, groupId, title, avatarPath, preview, lastMsgAt, lastMsgId, unread, false
                    ));
                }
            }
        }

        // Sort by lastMessageAt descending
        result.sort((a, b) -> {
            if (a.getLastMessageAt() == null && b.getLastMessageAt() == null) return 0;
            if (a.getLastMessageAt() == null) return 1;
            if (b.getLastMessageAt() == null) return -1;
            return b.getLastMessageAt().compareTo(a.getLastMessageAt());
        });

        return result;
    }

    public static int getTotalUnread(int userId) throws SQLException {
        List<ConversationItem> convs = getConversations(userId);
        int total = 0;
        for (ConversationItem item : convs) {
            total += item.getUnreadCount();
        }
        return total;
    }
}
