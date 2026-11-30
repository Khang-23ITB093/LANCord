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

    public static class VerifyOutcome {
        public final VerifyResult result;
        public final String target;

        public VerifyOutcome(VerifyResult result, String target) {
            this.result = result;
            this.target = target;
        }
    }

    private static final SecureRandom RANDOM = new SecureRandom();

    public static synchronized String generateAndSaveCode(int userId, String purpose, String target) throws SQLException {
        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        String codeHash = BCrypt.hashpw(code, BCrypt.gensalt());

        Connection conn = DatabaseManager.getConnection();
        // Vô hiệu hóa mọi OTP cũ chưa dùng của cùng user + purpose để tránh hồi sinh mã cũ.
        String invalidateSql = "UPDATE verification_codes SET consumed_at = CURRENT_TIMESTAMP " +
                "WHERE user_id = ? AND purpose = ? AND consumed_at IS NULL";
        try (PreparedStatement invStmt = conn.prepareStatement(invalidateSql)) {
            invStmt.setInt(1, userId);
            invStmt.setString(2, purpose);
            invStmt.executeUpdate();
        }

        String sql = "INSERT INTO verification_codes (user_id, purpose, target, code_hash, attempts, expires_at) " +
                "VALUES (?, ?, ?, ?, 0, DATE_ADD(CURRENT_TIMESTAMP, INTERVAL 10 MINUTE))";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setString(2, purpose);
            stmt.setString(3, target);
            stmt.setString(4, codeHash);
            stmt.executeUpdate();
        }
        return code;
    }

    public static VerifyResult verifyCode(int userId, String purpose, String rawCode) throws SQLException {
        return verifyCodeWithTarget(userId, purpose, rawCode, true).result;
    }

    public static VerifyOutcome verifyCodeWithTarget(int userId, String purpose, String rawCode) throws SQLException {
        return verifyCodeWithTarget(userId, purpose, rawCode, true);
    }

    public static synchronized VerifyOutcome verifyCodeWithTarget(int userId, String purpose, String rawCode, boolean consumeOnSuccess) throws SQLException {
        Connection conn = DatabaseManager.getConnection();
        String query = "SELECT id, target, code_hash, attempts FROM verification_codes " +
                "WHERE user_id = ? AND purpose = ? AND consumed_at IS NULL AND expires_at > CURRENT_TIMESTAMP " +
                "ORDER BY id DESC LIMIT 1";

        int codeId = -1;
        String target = null;
        String hash = null;
        int attempts = 0;

        try (PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setInt(1, userId);
            stmt.setString(2, purpose);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    codeId = rs.getInt("id");
                    target = rs.getString("target");
                    hash = rs.getString("code_hash");
                    attempts = rs.getInt("attempts");
                } else {
                    return new VerifyOutcome(VerifyResult.EXPIRED, null);
                }
            }
        }

        if (attempts >= 5) {
            return new VerifyOutcome(VerifyResult.BLOCKED_ATTEMPTS, target);
        }

        if (rawCode != null && hash != null && BCrypt.checkpw(rawCode, hash)) {
            if (consumeOnSuccess) {
                String consumeSql = "UPDATE verification_codes SET consumed_at = CURRENT_TIMESTAMP " +
                        "WHERE id = ? AND consumed_at IS NULL AND attempts < 5";
                try (PreparedStatement stmt = conn.prepareStatement(consumeSql)) {
                    stmt.setInt(1, codeId);
                    if (stmt.executeUpdate() != 1) {
                        return new VerifyOutcome(VerifyResult.EXPIRED, null);
                    }
                }
            }
            return new VerifyOutcome(VerifyResult.SUCCESS, target);
        }

        // Chỉ tăng attempts khi nhập sai mã
        String incSql = "UPDATE verification_codes SET attempts = attempts + 1 WHERE id = ? AND consumed_at IS NULL AND attempts < 5";
        try (PreparedStatement stmt = conn.prepareStatement(incSql)) {
            stmt.setInt(1, codeId);
            stmt.executeUpdate();
        }

        VerifyResult res = (attempts + 1 >= 5) ? VerifyResult.BLOCKED_ATTEMPTS : VerifyResult.INVALID_CODE;
        return new VerifyOutcome(res, target);
    }
}
