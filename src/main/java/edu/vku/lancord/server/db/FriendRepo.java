package edu.vku.lancord.server.db;

import edu.vku.lancord.common.model.FriendItem;
import edu.vku.lancord.common.model.FriendRequestItem;
import edu.vku.lancord.common.model.User;
import edu.vku.lancord.server.core.ServerManager;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class FriendRepo {

    public static List<User> searchUsers(String query, int excludeUserId) throws SQLException {
        List<User> list = new ArrayList<>();
        Connection conn = DatabaseManager.getConnection();
        String sql = "SELECT id, username, display_name, avatar_path FROM users " +
                "WHERE (username LIKE ? OR display_name LIKE ?) AND id <> ? LIMIT 30";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            String trimmed = query != null ? query.trim() : "";
            String escaped = trimmed.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
            String wildcard = "%" + escaped + "%";
            stmt.setString(1, wildcard);
            stmt.setString(2, wildcard);
            stmt.setInt(3, excludeUserId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(new User(
                            rs.getInt("id"),
                            rs.getString("username"),
                            rs.getString("display_name"),
                            rs.getString("avatar_path")
                    ));
                }
            }
        }
        return list;
    }

    public static synchronized boolean isBlockedBetween(int userA, int userB) throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        String sql = "SELECT 1 FROM friendships WHERE ((requester_id = ? AND addressee_id = ?) " +
                "OR (requester_id = ? AND addressee_id = ?)) AND status = 'BLOCKED' LIMIT 1";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userA);
            stmt.setInt(2, userB);
            stmt.setInt(3, userB);
            stmt.setInt(4, userA);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    public static synchronized FriendRequestItem sendRequest(int fromUserId, int toUserId) throws SQLException {
        if (fromUserId <= 0 || toUserId <= 0 || fromUserId == toUserId) {
            return null;
        }
        Connection conn = DatabaseManager.getConnection();
        // Kiểm tra người nhận tồn tại trước khi chèn khóa ngoại
        try (PreparedStatement existsStmt = conn.prepareStatement("SELECT 1 FROM users WHERE id = ?")) {
            existsStmt.setInt(1, toUserId);
            try (ResultSet rs = existsStmt.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
            }
        }
        // Check if already friends or request pending or blocked in either direction
        String checkSql = "SELECT id, status FROM friendships WHERE (requester_id = ? AND addressee_id = ?) " +
                "OR (requester_id = ? AND addressee_id = ?)";
        try (PreparedStatement stmt = conn.prepareStatement(checkSql)) {
            stmt.setInt(1, fromUserId);
            stmt.setInt(2, toUserId);
            stmt.setInt(3, toUserId);
            stmt.setInt(4, fromUserId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return null; // Already exists
                }
            }
        }

        String insertSql = "INSERT INTO friendships (requester_id, addressee_id, status) VALUES (?, ?, 'PENDING')";
        int reqId = 0;
        try (PreparedStatement stmt = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, fromUserId);
            stmt.setInt(2, toUserId);
            stmt.executeUpdate();
            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) {
                    reqId = rs.getInt(1);
                }
            }
        } catch (SQLIntegrityConstraintViolationException dup) {
            return null;
        }

        // Load details for notify
        String userSql = "SELECT username, display_name, avatar_path FROM users WHERE id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(userSql)) {
            stmt.setInt(1, fromUserId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return new FriendRequestItem(
                            reqId,
                            fromUserId,
                            rs.getString("username"),
                            rs.getString("display_name"),
                            rs.getString("avatar_path"),
                            new Timestamp(System.currentTimeMillis())
                    );
                }
            }
        }
        return null;
    }

    public static int getRequestSenderId(int requestId) throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        String sql = "SELECT requester_id FROM friendships WHERE id = ? AND status = 'PENDING'";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, requestId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("requester_id");
                }
            }
        }
        return 0;
    }

    public static boolean respondRequest(int requestId, int currentUserId, boolean accept) throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        if (accept) {
            String sql = "UPDATE friendships SET status = 'ACCEPTED' WHERE id = ? AND addressee_id = ? AND status = 'PENDING'";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, requestId);
                stmt.setInt(2, currentUserId);
                return stmt.executeUpdate() > 0;
            }
        } else {
            String sql = "DELETE FROM friendships WHERE id = ? AND addressee_id = ? AND status = 'PENDING'";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, requestId);
                stmt.setInt(2, currentUserId);
                return stmt.executeUpdate() > 0;
            }
        }
    }

    public static List<FriendItem> getFriends(int userId) throws SQLException {
        List<FriendItem> list = new ArrayList<>();
        Connection conn = DatabaseManager.getConnection();
        String sql = "SELECT f.updated_at AS since, u.id, u.username, u.display_name, u.avatar_path " +
                "FROM friendships f " +
                "JOIN users u ON (u.id = CASE WHEN f.requester_id = ? THEN f.addressee_id ELSE f.requester_id END) " +
                "WHERE (f.requester_id = ? OR f.addressee_id = ?) AND f.status = 'ACCEPTED'";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, userId);
            stmt.setInt(3, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    int peerId = rs.getInt("id");
                    boolean online = ServerManager.isUserOnline(peerId);
                    list.add(new FriendItem(
                            peerId,
                            rs.getString("username"),
                            rs.getString("display_name"),
                            rs.getString("avatar_path"),
                            online,
                            rs.getTimestamp("since")
                    ));
                }
            }
        }
        return list;
    }

    public static List<FriendRequestItem> getIncomingRequests(int userId) throws SQLException {
        List<FriendRequestItem> list = new ArrayList<>();
        Connection conn = DatabaseManager.getConnection();
        String sql = "SELECT f.id AS req_id, f.created_at, u.id AS from_id, u.username, u.display_name, u.avatar_path " +
                "FROM friendships f JOIN users u ON f.requester_id = u.id " +
                "WHERE f.addressee_id = ? AND f.status = 'PENDING'";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(new FriendRequestItem(
                            rs.getInt("req_id"),
                            rs.getInt("from_id"),
                            rs.getString("username"),
                            rs.getString("display_name"),
                            rs.getString("avatar_path"),
                            rs.getTimestamp("created_at")
                    ));
                }
            }
        }
        return list;
    }

    public static List<Integer> getOutgoingRequestUserIds(int userId) throws SQLException {
        List<Integer> list = new ArrayList<>();
        Connection conn = DatabaseManager.getConnection();
        String sql = "SELECT addressee_id FROM friendships WHERE requester_id = ? AND status = 'PENDING'";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(rs.getInt("addressee_id"));
                }
            }
        }
        return list;
    }

    public static boolean cancelRequest(int fromUserId, int toUserId) throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        String sql = "DELETE FROM friendships WHERE requester_id = ? AND addressee_id = ? AND status = 'PENDING'";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, fromUserId);
            stmt.setInt(2, toUserId);
            return stmt.executeUpdate() > 0;
        }
    }
}
