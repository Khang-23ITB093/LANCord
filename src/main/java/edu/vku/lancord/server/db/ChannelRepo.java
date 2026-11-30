package edu.vku.lancord.server.db;

import edu.vku.lancord.common.model.ChannelItem;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ChannelRepo {

    public static ChannelItem createChannel(int groupId, String name, String kind, boolean isPrivate, String topic) throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        String safeKind = "ROOM".equalsIgnoreCase(kind) ? "ROOM" : "TEXT";
        String sql = "INSERT INTO channels (group_id, name, kind, is_private, topic, position) VALUES (?, ?, ?, ?, ?, 0)";
        try (PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, groupId);
            stmt.setString(2, name);
            stmt.setString(3, safeKind);
            stmt.setBoolean(4, isPrivate);
            stmt.setString(5, topic);
            stmt.executeUpdate();
            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) {
                    int id = rs.getInt(1);
                    return new ChannelItem(id, groupId, name, safeKind, topic, isPrivate, 0, 0, 0);
                }
            }
        }
        return null;
    }

    public static List<ChannelItem> getChannels(int groupId) throws SQLException {
        List<ChannelItem> list = new ArrayList<>();
        Connection conn = DatabaseManager.getConnection();
        String sql = "SELECT id, group_id, name, kind, is_private, topic, position FROM channels WHERE group_id = ? ORDER BY position ASC, id ASC";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, groupId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(new ChannelItem(
                            rs.getInt("id"),
                            rs.getInt("group_id"),
                            rs.getString("name"),
                            rs.getString("kind"),
                            rs.getString("topic"),
                            rs.getBoolean("is_private"),
                            rs.getInt("position"),
                            0, 0
                    ));
                }
            }
        }
        return list;
    }

    public static ChannelItem getChannel(int channelId) throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        String sql = "SELECT id, group_id, name, kind, is_private, topic, position FROM channels WHERE id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, channelId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return new ChannelItem(
                            rs.getInt("id"),
                            rs.getInt("group_id"),
                            rs.getString("name"),
                            rs.getString("kind"),
                            rs.getString("topic"),
                            rs.getBoolean("is_private"),
                            rs.getInt("position"),
                            0, 0
                    );
                }
            }
        }
        return null;
    }

    public static boolean deleteChannel(int channelId) throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        String sql = "DELETE FROM channels WHERE id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, channelId);
            return stmt.executeUpdate() > 0;
        }
    }
}
