package edu.vku.lancord.server.db;

import edu.vku.lancord.common.model.MessageReaction;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Lưu và truy vấn cảm xúc thả trên tin nhắn ({@code message_reactions}).
 */
public class ReactionRepo {

    private static volatile boolean schemaChecked = false;

    public static void ensureTable() throws SQLException {
        if (schemaChecked) {
            return;
        }
        synchronized (ReactionRepo.class) {
            if (schemaChecked) {
                return;
            }
            Connection conn = DatabaseManager.getConnection();
            String sql = "CREATE TABLE IF NOT EXISTS message_reactions ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY, "
                    + "message_id INT NOT NULL, "
                    + "user_id INT NOT NULL, "
                    + "reaction VARCHAR(16) NOT NULL, "
                    + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                    + "UNIQUE KEY uq_msg_user_reaction (message_id, user_id), "
                    + "KEY idx_mr_message (message_id), "
                    + "CONSTRAINT fk_mr_message FOREIGN KEY (message_id) REFERENCES messages(id) ON DELETE CASCADE, "
                    + "CONSTRAINT fk_mr_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE"
                    + ")";
            try (Statement st = conn.createStatement()) {
                st.execute(sql);
            }
            schemaChecked = true;
        }
    }

    /**
     * Bật/tắt hoặc đổi cảm xúc cho 1 tin nhắn.
     * Nếu người dùng đã thả đúng icon đó thì gỡ bỏ; nếu chưa hoặc thả icon khác thì lưu mới.
     */
    public static List<MessageReaction> toggleReaction(int messageId, int userId, String reaction) throws SQLException {
        ensureTable();
        Connection conn = DatabaseManager.getConnection();
        String existing = null;
        String checkSql = "SELECT reaction FROM message_reactions WHERE message_id = ? AND user_id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(checkSql)) {
            stmt.setInt(1, messageId);
            stmt.setInt(2, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    existing = rs.getString("reaction");
                }
            }
        }

        if (reaction != null && reaction.equalsIgnoreCase(existing)) {
            String delSql = "DELETE FROM message_reactions WHERE message_id = ? AND user_id = ?";
            try (PreparedStatement stmt = conn.prepareStatement(delSql)) {
                stmt.setInt(1, messageId);
                stmt.setInt(2, userId);
                stmt.executeUpdate();
            }
        } else {
            String upsertSql = "INSERT INTO message_reactions (message_id, user_id, reaction) VALUES (?, ?, ?) "
                    + "ON DUPLICATE KEY UPDATE reaction = VALUES(reaction), created_at = CURRENT_TIMESTAMP";
            try (PreparedStatement stmt = conn.prepareStatement(upsertSql)) {
                stmt.setInt(1, messageId);
                stmt.setInt(2, userId);
                stmt.setString(3, reaction);
                stmt.executeUpdate();
            }
        }
        return getReactionsForMessage(messageId);
    }

    public static List<MessageReaction> getReactionsForMessage(int messageId) throws SQLException {
        ensureTable();
        Map<Integer, List<MessageReaction>> map = getReactionsForMessages(List.of(messageId));
        return map.getOrDefault(messageId, new ArrayList<>());
    }

    public static Map<Integer, List<MessageReaction>> getReactionsForMessages(List<Integer> messageIds) throws SQLException {
        Map<Integer, List<MessageReaction>> result = new HashMap<>();
        if (messageIds == null || messageIds.isEmpty()) {
            return result;
        }
        ensureTable();
        Connection conn = DatabaseManager.getConnection();
        StringBuilder placeholders = new StringBuilder();
        for (int i = 0; i < messageIds.size(); i++) {
            if (i > 0) placeholders.append(',');
            placeholders.append('?');
        }
        String sql = "SELECT mr.message_id, mr.user_id, u.username, u.display_name, mr.reaction "
                + "FROM message_reactions mr "
                + "LEFT JOIN users u ON mr.user_id = u.id "
                + "WHERE mr.message_id IN (" + placeholders + ") ORDER BY mr.id ASC";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            for (int i = 0; i < messageIds.size(); i++) {
                stmt.setInt(i + 1, messageIds.get(i));
            }
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    int msgId = rs.getInt("message_id");
                    MessageReaction r = new MessageReaction(
                            msgId,
                            rs.getInt("user_id"),
                            rs.getString("username"),
                            rs.getString("display_name"),
                            rs.getString("reaction")
                    );
                    result.computeIfAbsent(msgId, k -> new ArrayList<>()).add(r);
                }
            }
        }
        return result;
    }
}
