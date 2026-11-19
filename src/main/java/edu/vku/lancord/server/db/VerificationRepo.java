package edu.vku.lancord.server.db;

import org.mindrot.jbcrypt.BCrypt;

import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;

public class VerificationRepo {

    public enum VerifyResult {
        SUCCESS,
        INVALID_CODE,
        EXPIRED,
        BLOCKED_ATTEMPTS
    }

    private static final SecureRandom RANDOM = new SecureRandom();

    public static String generateAndSaveCode(int userId, String purpose, String target) throws SQLException {
        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        String codeHash = BCrypt.hashpw(code, BCrypt.gensalt());
        Timestamp expiresAt = new Timestamp(System.currentTimeMillis() + 10 * 60 * 1000); // 10 minutes

        Connection conn = DatabaseManager.getConnection();
        String sql = "INSERT INTO verification_codes (user_id, purpose, target, code_hash, attempts, expires_at) " +
                "VALUES (?, ?, ?, ?, 0, ?)";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setString(2, purpose);
            stmt.setString(3, target);
            stmt.setString(4, codeHash);
            stmt.setTimestamp(5, expiresAt);
            stmt.executeUpdate();
        }
        return code;
    }

    public static VerifyResult verifyCode(int userId, String purpose, String rawCode) throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        String query = "SELECT id, code_hash, attempts FROM verification_codes " +
                "WHERE user_id = ? AND purpose = ? AND consumed_at IS NULL AND expires_at > CURRENT_TIMESTAMP " +
                "ORDER BY id DESC LIMIT 1";

        int codeId = -1;
        String hash = null;
        int attempts = 0;

        try (PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setInt(1, userId);
            stmt.setString(2, purpose);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    codeId = rs.getInt("id");
                    hash = rs.getString("code_hash");
                    attempts = rs.getInt("attempts");
                } else {
                    return VerifyResult.EXPIRED;
                }
            }
        }

        if (attempts >= 5) {
            return VerifyResult.BLOCKED_ATTEMPTS;
        }

        // Increment attempt count
        String incSql = "UPDATE verification_codes SET attempts = attempts + 1 WHERE id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(incSql)) {
            stmt.setInt(1, codeId);
            stmt.executeUpdate();
        }

        if (rawCode != null && hash != null && BCrypt.checkpw(rawCode, hash)) {
            // Mark as consumed
            String consumeSql = "UPDATE verification_codes SET consumed_at = CURRENT_TIMESTAMP WHERE id = ?";
            try (PreparedStatement stmt = conn.prepareStatement(consumeSql)) {
                stmt.setInt(1, codeId);
                stmt.executeUpdate();
            }
            return VerifyResult.SUCCESS;
        }

        return (attempts + 1 >= 5) ? VerifyResult.BLOCKED_ATTEMPTS : VerifyResult.INVALID_CODE;
    }
}
