package edu.vku.lancord.server.db;

import edu.vku.lancord.common.model.ProfileView;
import edu.vku.lancord.common.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class ProfileRepo {

    public static ProfileView getProfile(int userId) throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        String sql = "SELECT id, username, display_name, avatar_path, email, email_verified, created_at FROM users WHERE id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    public static ProfileView getProfileByUsername(String username) throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        String sql = "SELECT id, username, display_name, avatar_path, email, email_verified, created_at FROM users WHERE username = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    public static boolean updateDisplayName(int userId, String displayName) throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        String sql = "UPDATE users SET display_name = ? WHERE id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, displayName);
            stmt.setInt(2, userId);
            return stmt.executeUpdate() > 0;
        }
    }

    public static boolean updateAvatar(int userId, String avatarPath) throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        String sql = "UPDATE users SET avatar_path = ? WHERE id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, avatarPath);
            stmt.setInt(2, userId);
            return stmt.executeUpdate() > 0;
        }
    }

    public static boolean bindEmail(int userId, String email) throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        String sql = "UPDATE users SET email = ?, email_verified = 1 WHERE id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, email);
            stmt.setInt(2, userId);
            return stmt.executeUpdate() > 0;
        }
    }

    public static boolean updatePassword(int userId, String passwordHash) throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        String sql = "UPDATE users SET password_hash = ? WHERE id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, passwordHash);
            stmt.setInt(2, userId);
            return stmt.executeUpdate() > 0;
        }
    }

    public static boolean isAvatarFileId(int fileId) throws SQLException {
        if (fileId <= 0) {
            return false;
        }
        Connection conn = DatabaseManager.getConnection();
        String sql = "SELECT 1 FROM users WHERE avatar_path = ? LIMIT 1";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, "avatar-file:" + fileId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    public static User findByEmail(String email) throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        String sql = "SELECT id, username, display_name, avatar_path, email, email_verified, created_at " +
                "FROM users WHERE email = ? AND email IS NOT NULL AND email_verified = 1";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, email);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    private static ProfileView mapRow(ResultSet rs) throws SQLException {
        ProfileView pv = new ProfileView();
        pv.setId(rs.getInt("id"));
        pv.setUsername(rs.getString("username"));
        pv.setDisplayName(rs.getString("display_name"));
        pv.setAvatarPath(rs.getString("avatar_path"));
        pv.setEmail(rs.getString("email"));
        pv.setEmailVerified(rs.getInt("email_verified") == 1);
        pv.setCreatedAt(rs.getTimestamp("created_at"));
        return pv;
    }
}
