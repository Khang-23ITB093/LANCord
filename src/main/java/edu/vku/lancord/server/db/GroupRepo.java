package edu.vku.lancord.server.db;

import edu.vku.lancord.common.model.*;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class GroupRepo {

    public static class MembershipInfo {
        public final String role;
        public final String status;

        public MembershipInfo(String role, String status) {
            this.role = role;
            this.status = status;
        }

        public boolean isActive() {
            return "ACTIVE".equalsIgnoreCase(status);
        }

        public boolean isPending() {
            return "PENDING".equalsIgnoreCase(status);
        }

        public boolean isBanned() {
            return "BANNED".equalsIgnoreCase(status);
        }
    }

    public static MembershipInfo getMembershipInfo(int groupId, int userId) throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        String sql = "SELECT role, status FROM group_members WHERE group_id = ? AND user_id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, groupId);
            stmt.setInt(2, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return new MembershipInfo(rs.getString("role"), rs.getString("status"));
                }
            }
        }
        return null;
    }

    public static Group createGroup(String name, int createdBy) throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        String sql = "INSERT INTO chat_groups (name, created_by, join_policy, is_public) VALUES (?, ?, 'OPEN', 1)";
        try (PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, name);
            stmt.setInt(2, createdBy);
            stmt.executeUpdate();
            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) {
                    int groupId = rs.getInt(1);
                    // Add creator as OWNER
                    addMemberWithRole(groupId, createdBy, "OWNER", "ACTIVE");
                    // Create default general text channel
                    ChannelRepo.createChannel(groupId, "general", "TEXT", false, "Kênh thảo luận chung");
                    return new Group(groupId, name, createdBy);
                }
            }
        }
        return null;
    }

    public static synchronized void addUserToGroup(int groupId, int userId) throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        // Chỉ thêm thành viên mới hoặc duyệt PENDING -> ACTIVE; không hạ cấp OWNER/ADMIN và không tự gỡ BANNED.
        String sql = "INSERT INTO group_members (group_id, user_id, role, status) VALUES (?, ?, 'MEMBER', 'ACTIVE') " +
                "ON DUPLICATE KEY UPDATE status = IF(status = 'PENDING', 'ACTIVE', status)";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, groupId);
            stmt.setInt(2, userId);
            stmt.executeUpdate();
        }
    }

    public static void addMemberWithRole(int groupId, int userId, String role, String status) throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        String sql = "INSERT INTO group_members (group_id, user_id, role, status) VALUES (?, ?, ?, ?) " +
                "ON DUPLICATE KEY UPDATE role = VALUES(role), status = VALUES(status)";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, groupId);
            stmt.setInt(2, userId);
            stmt.setString(3, role != null ? role : "MEMBER");
            stmt.setString(4, status != null ? status : "ACTIVE");
            stmt.executeUpdate();
        }
    }

    public static List<Integer> getGroupMembers(int groupId) throws SQLException {
        List<Integer> members = new ArrayList<>();
        Connection conn = DatabaseManager.getConnection();
        String sql = "SELECT user_id FROM group_members WHERE group_id = ? AND status = 'ACTIVE'";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, groupId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    members.add(rs.getInt("user_id"));
                }
            }
        }
        return members;
    }

    public static List<GroupSummary> searchGroups(String query, int currentUserId, boolean onlyPublic) throws SQLException {
        List<GroupSummary> list = new ArrayList<>();
        Connection conn = DatabaseManager.getConnection();
        StringBuilder sb = new StringBuilder();
        sb.append("SELECT g.id, g.name, g.description, g.avatar_path, g.join_policy, g.is_public, ");
        sb.append("(SELECT COUNT(*) FROM group_members gm WHERE gm.group_id = g.id AND gm.status = 'ACTIVE') AS member_count, ");
        sb.append("(SELECT COUNT(*) FROM channels c WHERE c.group_id = g.id AND c.kind = 'ROOM') AS room_count, ");
        sb.append("(SELECT role FROM group_members gm2 WHERE gm2.group_id = g.id AND gm2.user_id = ? AND gm2.status = 'ACTIVE') AS my_role, ");
        sb.append("(SELECT status FROM group_members gm3 WHERE gm3.group_id = g.id AND gm3.user_id = ?) AS my_status ");
        sb.append("FROM chat_groups g WHERE 1=1 ");

        if (onlyPublic) {
            sb.append("AND g.is_public = 1 ");
        } else {
            sb.append("AND (g.is_public = 1 OR EXISTS (SELECT 1 FROM group_members gm_vis WHERE gm_vis.group_id = g.id AND gm_vis.user_id = ? AND gm_vis.status = 'ACTIVE')) ");
        }
        if (query != null && !query.trim().isEmpty()) {
            sb.append("AND (g.name LIKE ? OR g.description LIKE ?) ");
        }
        sb.append("ORDER BY g.name ASC LIMIT 50");

        try (PreparedStatement stmt = conn.prepareStatement(sb.toString())) {
            int p = 1;
            stmt.setInt(p++, currentUserId);
            stmt.setInt(p++, currentUserId);
            if (!onlyPublic) {
                stmt.setInt(p++, currentUserId);
            }
            if (query != null && !query.trim().isEmpty()) {
                String escaped = query.trim()
                        .replace("\\", "\\\\")
                        .replace("%", "\\%")
                        .replace("_", "\\_");
                String pattern = "%" + escaped + "%";
                stmt.setString(p++, pattern);
                stmt.setString(p++, pattern);
            }
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    String role = rs.getString("my_role");
                    String status = rs.getString("my_status");
                    String membership = role != null
                            ? role
                            : ("PENDING".equalsIgnoreCase(status) ? "PENDING"
                            : ("BANNED".equalsIgnoreCase(status) ? "BANNED" : "NONE"));
                    list.add(new GroupSummary(
                            rs.getInt("id"),
                            rs.getString("name"),
                            rs.getString("description"),
                            rs.getString("avatar_path"),
                            rs.getString("join_policy"),
                            rs.getBoolean("is_public"),
                            rs.getInt("member_count"),
                            rs.getInt("room_count"),
                            membership
                    ));
                }
            }
        }
        return list;
    }

    public static GroupDetail getGroupDetail(int groupId, int currentUserId) throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        String sql = "SELECT g.id, g.name, g.description, g.avatar_path, g.join_policy, g.is_public, g.created_by, " +
                "COALESCE(NULLIF(u.display_name, ''), u.username) AS owner_name, u.avatar_path AS owner_avatar_path, " +
                "(SELECT COUNT(*) FROM group_members gm WHERE gm.group_id = g.id AND gm.status = 'ACTIVE') AS member_count, " +
                "(SELECT COUNT(*) FROM channels c WHERE c.group_id = g.id AND c.kind = 'ROOM') AS room_count, " +
                "(SELECT role FROM group_members gm2 WHERE gm2.group_id = g.id AND gm2.user_id = ? AND gm2.status = 'ACTIVE') AS my_role, " +
                "(SELECT status FROM group_members gm3 WHERE gm3.group_id = g.id AND gm3.user_id = ?) AS my_status " +
                "FROM chat_groups g " +
                "LEFT JOIN users u ON g.created_by = u.id " +
                "WHERE g.id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, currentUserId);
            stmt.setInt(2, currentUserId);
            stmt.setInt(3, groupId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    String role = rs.getString("my_role");
                    String status = rs.getString("my_status");
                    String membership = role != null
                            ? role
                            : ("PENDING".equalsIgnoreCase(status) ? "PENDING"
                            : ("BANNED".equalsIgnoreCase(status) ? "BANNED" : "NONE"));
                    List<ChannelItem> channels = ChannelRepo.getChannels(groupId);
                    return new GroupDetail(
                            rs.getInt("id"),
                            rs.getString("name"),
                            rs.getString("description"),
                            rs.getString("avatar_path"),
                            rs.getString("join_policy"),
                            rs.getBoolean("is_public"),
                            rs.getInt("member_count"),
                            rs.getInt("room_count"),
                            membership,
                            rs.getInt("created_by"),
                            rs.getString("owner_name"),
                            rs.getString("owner_avatar_path"),
                            channels
                    );
                }
            }
        }
        return null;
    }

    public static List<MemberItem> getGroupMembersDetailed(int groupId) throws SQLException {
        List<MemberItem> list = new ArrayList<>();
        Connection conn = DatabaseManager.getConnection();
        String sql = "SELECT gm.user_id, u.username, u.display_name, u.avatar_path, gm.role, gm.status, gm.joined_at " +
                "FROM group_members gm " +
                "JOIN users u ON gm.user_id = u.id " +
                "WHERE gm.group_id = ? AND gm.status = 'ACTIVE' " +
                "ORDER BY CASE gm.role WHEN 'OWNER' THEN 1 WHEN 'ADMIN' THEN 2 ELSE 3 END, u.username ASC";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, groupId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(new MemberItem(
                            rs.getInt("user_id"),
                            rs.getString("username"),
                            rs.getString("display_name"),
                            rs.getString("avatar_path"),
                            rs.getString("role"),
                            rs.getString("status"),
                            rs.getTimestamp("joined_at"),
                            false
                    ));
                }
            }
        }
        return list;
    }

    public static void updateGroupSettings(int groupId, String name, String desc, String policy, boolean isPublic, String avatarPath) throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        String safePolicy = ("APPROVAL".equalsIgnoreCase(policy) || "INVITE_ONLY".equalsIgnoreCase(policy))
                ? policy.toUpperCase() : "OPEN";
        String sql = "UPDATE chat_groups SET name = ?, description = ?, join_policy = ?, is_public = ?, avatar_path = COALESCE(?, avatar_path) WHERE id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, name);
            stmt.setString(2, desc);
            stmt.setString(3, safePolicy);
            stmt.setBoolean(4, isPublic);
            stmt.setString(5, avatarPath);
            stmt.setInt(6, groupId);
            stmt.executeUpdate();
        }
    }

    public static synchronized boolean requestJoin(int groupId, int userId) throws SQLException {
        if (getMembershipInfo(groupId, userId) != null) {
            return false;
        }
        Connection conn = DatabaseManager.getConnection();
        String sql = "INSERT IGNORE INTO group_members (group_id, user_id, role, status) VALUES (?, ?, 'MEMBER', 'PENDING')";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, groupId);
            stmt.setInt(2, userId);
            return stmt.executeUpdate() > 0;
        }
    }

    public static boolean cancelJoinRequest(int groupId, int userId) throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        String sql = "DELETE FROM group_members WHERE group_id = ? AND user_id = ? AND status = 'PENDING'";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, groupId);
            stmt.setInt(2, userId);
            return stmt.executeUpdate() > 0;
        }
    }

    public static List<Integer> getGroupManagers(int groupId) throws SQLException {
        List<Integer> ids = new ArrayList<>();
        Connection conn = DatabaseManager.getConnection();
        String sql = "SELECT user_id FROM group_members WHERE group_id = ? AND status = 'ACTIVE' AND role IN ('OWNER', 'ADMIN')";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, groupId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getInt("user_id"));
                }
            }
        }
        return ids;
    }

    public static int countPendingJoinRequestsForManager(int userId) throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        String sql = "SELECT COUNT(*) FROM group_members gm " +
                "JOIN group_members my ON gm.group_id = my.group_id " +
                "WHERE my.user_id = ? AND my.status = 'ACTIVE' AND my.role IN ('OWNER', 'ADMIN') " +
                "AND gm.status = 'PENDING'";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        return 0;
    }

    public static List<JoinRequestItem> getJoinRequests(int groupId) throws SQLException {
        List<JoinRequestItem> list = new ArrayList<>();
        Connection conn = DatabaseManager.getConnection();
        String sql = "SELECT gm.group_id, gm.user_id, u.username, u.display_name, u.avatar_path, gm.joined_at " +
                "FROM group_members gm " +
                "JOIN users u ON gm.user_id = u.id " +
                "WHERE gm.group_id = ? AND gm.status = 'PENDING' ORDER BY gm.joined_at ASC";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, groupId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(new JoinRequestItem(
                            rs.getInt("group_id"),
                            rs.getInt("user_id"),
                            rs.getString("username"),
                            rs.getString("display_name"),
                            rs.getString("avatar_path"),
                            rs.getTimestamp("joined_at")
                    ));
                }
            }
        }
        return list;
    }

    public static boolean decideJoin(int groupId, int userId, boolean approve) throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        if (approve) {
            String sql = "UPDATE group_members SET status = 'ACTIVE' WHERE group_id = ? AND user_id = ? AND status = 'PENDING'";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, groupId);
                stmt.setInt(2, userId);
                return stmt.executeUpdate() > 0;
            }
        } else {
            String sql = "DELETE FROM group_members WHERE group_id = ? AND user_id = ? AND status = 'PENDING'";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, groupId);
                stmt.setInt(2, userId);
                return stmt.executeUpdate() > 0;
            }
        }
    }

    public static boolean kickMember(int groupId, int userId) throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        String sql = "DELETE FROM group_members WHERE group_id = ? AND user_id = ? AND status = 'ACTIVE' AND role <> 'OWNER'";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, groupId);
            stmt.setInt(2, userId);
            return stmt.executeUpdate() > 0;
        }
    }

    public static boolean leaveGroup(int groupId, int userId) throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        String sql = "DELETE FROM group_members WHERE group_id = ? AND user_id = ? AND status = 'ACTIVE' AND role <> 'OWNER'";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, groupId);
            stmt.setInt(2, userId);
            return stmt.executeUpdate() > 0;
        }
    }

    public static String getMemberRole(int groupId, int userId) throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        String sql = "SELECT role FROM group_members WHERE group_id = ? AND user_id = ? AND status = 'ACTIVE'";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, groupId);
            stmt.setInt(2, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("role");
                }
            }
        }
        return null;
    }

    public static Channel createChannel(int groupId, String name) throws SQLException {
        ChannelItem item = ChannelRepo.createChannel(groupId, name, "TEXT", false, null);
        if (item != null) {
            return new Channel(item.getId(), groupId, item.getName());
        }
        return null;
    }
}
