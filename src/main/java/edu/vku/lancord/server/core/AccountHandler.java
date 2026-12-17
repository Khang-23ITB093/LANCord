package edu.vku.lancord.server.core;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import edu.vku.lancord.common.model.FileMetadata;
import edu.vku.lancord.common.model.ProfileView;
import edu.vku.lancord.common.model.User;
import edu.vku.lancord.common.protocol.JsonUtil;
import edu.vku.lancord.common.protocol.Message;
import edu.vku.lancord.common.protocol.MessageType;
import edu.vku.lancord.server.db.FileRepo;
import edu.vku.lancord.server.db.ProfileRepo;
import edu.vku.lancord.server.db.UserRepo;
import edu.vku.lancord.server.db.VerificationRepo;
import edu.vku.lancord.server.mail.MailService;
import edu.vku.lancord.server.observe.EventKind;
import edu.vku.lancord.server.observe.ServerEventBus;
import org.mindrot.jbcrypt.BCrypt;

import java.nio.charset.StandardCharsets;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Dedicated handler for Account & Profile management messages (UI v2).
 * Keeps ClientHandler from growing beyond the 500-line architecture limit.
 */
public class AccountHandler {
    private static final String CURRENT_EMAIL_TARGET_PREFIX = "AUTH:";
    private static final long EMAIL_CHANGE_AUTH_TTL_MS = 10 * 60 * 1000L;
    private static final long OTP_COOLDOWN_MS = 15_000L;
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Map<Integer, Long> verifiedCurrentEmailUntil = new ConcurrentHashMap<>();
    private static final Map<String, Long> otpCooldowns = new ConcurrentHashMap<>();

    public static void handleProfileUpdate(ClientHandler client, JsonNode payload) throws Exception {
        User u = client.getUser();
        if (payload.hasNonNull("displayName")) {
            String dn = payload.get("displayName").asText("").trim();
            if (dn.isEmpty() || dn.length() > 64) {
                client.sendMessage(new Message(MessageType.ERROR,
                        JsonUtil.valueToTree("Display name must be 1-64 characters")));
                return;
            }
            ProfileRepo.updateDisplayName(u.getId(), dn);
            u.setDisplayName(dn);
        }
        if (payload.hasNonNull("avatarPath")) {
            String path = payload.get("avatarPath").asText("").trim();
            if (!isValidAvatarPath(path)) {
                client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Invalid avatar path")));
                return;
            }
            ProfileRepo.updateAvatar(u.getId(), path);
            u.setAvatarPath(path);
        } else if (payload.hasNonNull("avatarFileId")) {
            int fileId = payload.get("avatarFileId").asInt();
            FileMetadata meta = FileRepo.getFileMetadata(fileId);
            if (!canUseFileAsAvatar(u.getId(), meta)) {
                client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Permission denied for avatar file")));
                return;
            }
            String path = "avatar-file:" + fileId;
            ProfileRepo.updateAvatar(u.getId(), path);
            u.setAvatarPath(path);
        }
        ProfileView pv = ProfileRepo.getProfile(u.getId());
        client.sendMessage(new Message(MessageType.PROFILE_UPDATE_RESP, JsonUtil.valueToTree(pv)));
        ServerManager.broadcastOnlineUsers();
        ServerEventBus.publish(EventKind.SERVER_START, u.getUsername(), "Updated profile: " + u.getDisplayName());
    }

    public static void handleEmailBindReq(ClientHandler client, JsonNode payload) throws Exception {
        User u = client.getUser();
        boolean verifyCurrent = payload.path("verifyCurrent").asBoolean(false);
        ProfileView currentProfile = ProfileRepo.getProfile(u.getId());

        if (verifyCurrent) {
            if (currentProfile == null || currentProfile.getEmail() == null
                    || currentProfile.getEmail().isBlank() || !currentProfile.isEmailVerified()) {
                client.sendMessage(new Message(MessageType.ERROR,
                        JsonUtil.valueToTree("No verified current email to confirm")));
                return;
            }
            if (isOnOtpCooldown("EMAIL_CUR:" + u.getId())) {
                client.sendMessage(new Message(MessageType.ERROR,
                        JsonUtil.valueToTree("Please wait a moment before requesting another code")));
                return;
            }
            String currentEmail = currentProfile.getEmail().trim();
            String code = VerificationRepo.generateAndSaveCode(
                    u.getId(), "EMAIL", CURRENT_EMAIL_TARGET_PREFIX + currentEmail);
            MailService.sendOtpAsync(currentEmail, code, "Confirm Current Email", null);

            ObjectNode resp = JsonUtil.createObjectNode();
            resp.put("maskedEmail", maskEmail(currentEmail));
            resp.put("expiresInSec", 600);
            resp.put("verifyCurrent", true);
            client.sendMessage(new Message(MessageType.EMAIL_BIND_SENT, resp));
            return;
        }

        if (currentProfile != null && currentProfile.isEmailVerified()
                && currentProfile.getEmail() != null && !currentProfile.getEmail().isBlank()) {
            Long allowedUntil = verifiedCurrentEmailUntil.get(u.getId());
            if (allowedUntil == null || System.currentTimeMillis() > allowedUntil) {
                client.sendMessage(new Message(MessageType.ERROR,
                        JsonUtil.valueToTree("Please verify your current email before changing to a new one")));
                return;
            }
        }

        if (!payload.hasNonNull("email")) {
            client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Missing email parameter")));
            return;
        }
        String email = payload.get("email").asText("").trim();
        if (!isValidEmail(email)) {
            client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Invalid email format")));
            return;
        }
        if (currentProfile != null && currentProfile.getEmail() != null
                && email.equalsIgnoreCase(currentProfile.getEmail().trim())) {
            client.sendMessage(new Message(MessageType.ERROR,
                    JsonUtil.valueToTree("New email must be different from your current email")));
            return;
        }
        User existing = ProfileRepo.findByEmail(email);
        if (existing != null && existing.getId() != u.getId()) {
            client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Email is already linked to another account")));
            return;
        }
        if (isOnOtpCooldown("EMAIL_NEW:" + u.getId())) {
            client.sendMessage(new Message(MessageType.ERROR,
                    JsonUtil.valueToTree("Please wait a moment before requesting another code")));
            return;
        }

        String code = VerificationRepo.generateAndSaveCode(u.getId(), "EMAIL", email);
        MailService.sendOtpAsync(email, code, "Link Email", null);

        ObjectNode resp = JsonUtil.createObjectNode();
        resp.put("maskedEmail", maskEmail(email));
        resp.put("expiresInSec", 600);
        client.sendMessage(new Message(MessageType.EMAIL_BIND_SENT, resp));
    }

    public static void handleEmailBindVerify(ClientHandler client, JsonNode payload) throws Exception {
        User u = client.getUser();
        String code = payload.hasNonNull("code") ? payload.get("code").asText().trim() : "";
        boolean verifyCurrent = payload.path("verifyCurrent").asBoolean(false);

        VerificationRepo.VerifyOutcome outcome = VerificationRepo.verifyCodeWithTarget(u.getId(), "EMAIL", code);
        switch (outcome.result) {
            case SUCCESS -> {
                if (verifyCurrent) {
                    if (outcome.target == null || !outcome.target.startsWith(CURRENT_EMAIL_TARGET_PREFIX)) {
                        client.sendMessage(new Message(MessageType.ERROR,
                                JsonUtil.valueToTree("Invalid verification code.")));
                        return;
                    }
                    verifiedCurrentEmailUntil.put(u.getId(), System.currentTimeMillis() + EMAIL_CHANGE_AUTH_TTL_MS);
                    ObjectNode resp = JsonUtil.createObjectNode();
                    resp.put("currentVerified", true);
                    resp.put("maskedEmail", "");
                    client.sendMessage(new Message(MessageType.EMAIL_BIND_SENT, resp));
                    return;
                }

                // Luôn gắn chính email đã phát OTP (outcome.target), không cho client tự thay bằng email khác.
                String targetEmail = outcome.target;
                if (targetEmail == null || targetEmail.isBlank()
                        || targetEmail.startsWith(CURRENT_EMAIL_TARGET_PREFIX)
                        || !isValidEmail(targetEmail)) {
                    client.sendMessage(new Message(MessageType.ERROR,
                            JsonUtil.valueToTree("Please enter and verify your new email address.")));
                    return;
                }
                User existing = ProfileRepo.findByEmail(targetEmail);
                if (existing != null && existing.getId() != u.getId()) {
                    client.sendMessage(new Message(MessageType.ERROR,
                            JsonUtil.valueToTree("Email is already linked to another account")));
                    return;
                }
                try {
                    ProfileRepo.bindEmail(u.getId(), targetEmail);
                } catch (SQLIntegrityConstraintViolationException dup) {
                    client.sendMessage(new Message(MessageType.ERROR,
                            JsonUtil.valueToTree("Email is already linked to another account")));
                    return;
                }
                verifiedCurrentEmailUntil.remove(u.getId());
                ProfileView pv = ProfileRepo.getProfile(u.getId());
                client.sendMessage(new Message(MessageType.PROFILE_UPDATE_RESP, JsonUtil.valueToTree(pv)));
                ServerEventBus.publish(EventKind.SERVER_START, u.getUsername(), "Email linked: " + pv.getEmail());
            }
            case BLOCKED_ATTEMPTS -> client.sendMessage(new Message(MessageType.ERROR,
                    JsonUtil.valueToTree("Too many failed attempts. Code has been blocked.")));
            case EXPIRED -> client.sendMessage(new Message(MessageType.ERROR,
                    JsonUtil.valueToTree("Verification code has expired.")));
            case INVALID_CODE -> client.sendMessage(new Message(MessageType.ERROR,
                    JsonUtil.valueToTree("Invalid verification code.")));
        }
    }

    public static void handlePasswordChangeReq(ClientHandler client, JsonNode payload) throws Exception {
        User u = client.getUser();
        String currentPassword = payload.hasNonNull("currentPassword") ? payload.get("currentPassword").asText() : "";
        User dbUser = UserRepo.findByUsername(u.getUsername());
        String storedHash = dbUser != null ? dbUser.getPasswordHash() : u.getPasswordHash();
        if (storedHash == null || !BCrypt.checkpw(currentPassword, storedHash)) {
            client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Incorrect current password")));
            return;
        }

        ProfileView pv = ProfileRepo.getProfile(u.getId());
        if (pv == null || pv.getEmail() == null || pv.getEmail().isBlank() || !pv.isEmailVerified()) {
            client.sendMessage(new Message(MessageType.ERROR,
                    JsonUtil.valueToTree("Please link and verify an email address first to receive security codes")));
            return;
        }
        if (isOnOtpCooldown("PW_CHG:" + u.getId())) {
            client.sendMessage(new Message(MessageType.ERROR,
                    JsonUtil.valueToTree("Please wait a moment before requesting another code")));
            return;
        }

        String code = VerificationRepo.generateAndSaveCode(u.getId(), "PASSWORD_CHANGE", pv.getEmail());
        MailService.sendOtpAsync(pv.getEmail(), code, "Password Change", null);

        ObjectNode resp = JsonUtil.createObjectNode();
        resp.put("maskedEmail", maskEmail(pv.getEmail()));
        resp.put("expiresInSec", 600);
        client.sendMessage(new Message(MessageType.EMAIL_BIND_SENT, resp));
    }

    public static void handlePasswordChangeVerify(ClientHandler client, JsonNode payload) throws Exception {
        User u = client.getUser();
        String currentPassword = payload.hasNonNull("currentPassword") ? payload.get("currentPassword").asText() : "";
        String code = payload.hasNonNull("code") ? payload.get("code").asText().trim() : "";
        String newPassword = payload.hasNonNull("newPassword") ? payload.get("newPassword").asText() : "";

        if (!isValidPassword(newPassword)) {
            client.sendMessage(new Message(MessageType.ERROR,
                    JsonUtil.valueToTree("Password must be 6-72 non-blank characters")));
            return;
        }

        // Đổi mật khẩu trực tiếp từ Settings (không cần Email OTP)
        if (!currentPassword.isEmpty() && code.isEmpty()) {
            User dbUser = UserRepo.findByUsername(u.getUsername());
            String storedHash = dbUser != null ? dbUser.getPasswordHash() : u.getPasswordHash();
            if (storedHash == null || !BCrypt.checkpw(currentPassword, storedHash)) {
                client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Incorrect current password")));
                return;
            }
            String hash = BCrypt.hashpw(newPassword, BCrypt.gensalt());
            ProfileRepo.updatePassword(u.getId(), hash);
            u.setPasswordHash(hash);
            ProfileView pv = ProfileRepo.getProfile(u.getId());
            client.sendMessage(new Message(MessageType.PROFILE_UPDATE_RESP, JsonUtil.valueToTree(pv)));
            ServerEventBus.publish(EventKind.SERVER_START, u.getUsername(), "Password changed successfully");
            return;
        }

        VerificationRepo.VerifyResult res = VerificationRepo.verifyCode(u.getId(), "PASSWORD_CHANGE", code);
        switch (res) {
            case SUCCESS -> {
                String hash = BCrypt.hashpw(newPassword, BCrypt.gensalt());
                ProfileRepo.updatePassword(u.getId(), hash);
                u.setPasswordHash(hash);
                ProfileView pv = ProfileRepo.getProfile(u.getId());
                client.sendMessage(new Message(MessageType.PROFILE_UPDATE_RESP, JsonUtil.valueToTree(pv)));
                ServerEventBus.publish(EventKind.SERVER_START, u.getUsername(), "Password changed successfully");
            }
            case BLOCKED_ATTEMPTS -> client.sendMessage(new Message(MessageType.ERROR,
                    JsonUtil.valueToTree("Too many failed attempts. Code has been blocked.")));
            case EXPIRED -> client.sendMessage(new Message(MessageType.ERROR,
                    JsonUtil.valueToTree("Verification code has expired.")));
            case INVALID_CODE -> client.sendMessage(new Message(MessageType.ERROR,
                    JsonUtil.valueToTree("Invalid verification code.")));
        }
    }

    public static void handleForgotPasswordReq(ClientHandler client, JsonNode payload) throws Exception {
        String username = payload.hasNonNull("username") ? payload.get("username").asText().trim() : "";
        if (AuthRateLimiter.checkAndRecordForgotPassword(client.getRemoteAddress()) > 0) {
            client.sendMessage(new Message(MessageType.ERROR,
                    JsonUtil.valueToTree("Too many password reset requests. Please try again later")));
            return;
        }
        if (username.isEmpty() || isOnOtpCooldown("FP_IP:" + client.getRemoteAddress())
                || isOnOtpCooldown("FP_USER:" + username.toLowerCase())) {
            client.sendMessage(new Message(MessageType.ERROR,
                    JsonUtil.valueToTree("Please wait before requesting another password reset code")));
            return;
        }
        ProfileView pv = ProfileRepo.getProfileByUsername(username);
        if (pv == null || pv.getEmail() == null || pv.getEmail().isBlank() || !pv.isEmailVerified()) {
            client.sendMessage(new Message(MessageType.ERROR,
                    JsonUtil.valueToTree("Username not found or no verified email linked to this account")));
            return;
        }

        String code = VerificationRepo.generateAndSaveCode(pv.getId(), "PASSWORD_RESET", pv.getEmail());
        MailService.sendOtpAsync(pv.getEmail(), code, "Password Reset", null);

        ObjectNode resp = JsonUtil.createObjectNode();
        resp.put("maskedEmail", maskEmail(pv.getEmail()));
        resp.put("expiresInSec", 600);
        client.sendMessage(new Message(MessageType.EMAIL_BIND_SENT, resp));
    }

    public static void handleForgotPasswordVerify(ClientHandler client, JsonNode payload) throws Exception {
        String username = payload.hasNonNull("username") ? payload.get("username").asText().trim() : "";
        String code = payload.hasNonNull("code") ? payload.get("code").asText().trim() : "";
        String newPassword = payload.hasNonNull("newPassword") ? payload.get("newPassword").asText() : "";
        boolean verifyOnly = payload.path("verifyOnly").asBoolean(false);

        ProfileView pv = ProfileRepo.getProfileByUsername(username);
        if (pv == null) {
            client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Invalid verification code or user")));
            return;
        }

        if (!verifyOnly && !isValidPassword(newPassword)) {
            client.sendMessage(new Message(MessageType.ERROR,
                    JsonUtil.valueToTree("Password must be 6-72 non-blank characters")));
            return;
        }

        VerificationRepo.VerifyResult res = VerificationRepo
                .verifyCodeWithTarget(pv.getId(), "PASSWORD_RESET", code, !verifyOnly).result;
        switch (res) {
            case SUCCESS -> {
                if (!verifyOnly) {
                    String hash = BCrypt.hashpw(newPassword, BCrypt.gensalt());
                    ProfileRepo.updatePassword(pv.getId(), hash);
                    ClientHandler active = ServerManager.getHandler(pv.getId());
                    if (active != null && active.getUser() != null) {
                        active.getUser().setPasswordHash(hash);
                    }
                    ServerEventBus.publish(EventKind.SERVER_START, pv.getUsername(), "Password reset successfully via email");
                    client.sendMessage(new Message(MessageType.PROFILE_UPDATE_RESP, JsonUtil.valueToTree(pv)));
                } else {
                    ObjectNode ok = JsonUtil.createObjectNode();
                    ok.put("verified", true);
                    client.sendMessage(new Message(MessageType.PROFILE_UPDATE_RESP, ok));
                }
            }
            case BLOCKED_ATTEMPTS -> client.sendMessage(new Message(MessageType.ERROR,
                    JsonUtil.valueToTree("Too many failed attempts. Code has been blocked.")));
            case EXPIRED -> client.sendMessage(new Message(MessageType.ERROR,
                    JsonUtil.valueToTree("Verification code has expired.")));
            case INVALID_CODE -> client.sendMessage(new Message(MessageType.ERROR,
                    JsonUtil.valueToTree("Invalid verification code.")));
        }
    }

    public static void handleAvatarSet(ClientHandler client, JsonNode payload) throws Exception {
        User u = client.getUser();
        if (payload.hasNonNull("avatarPath")) {
            String path = payload.get("avatarPath").asText("").trim();
            if (!isValidAvatarPath(path)) {
                client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Invalid avatar path")));
                return;
            }
            ProfileRepo.updateAvatar(u.getId(), path);
            u.setAvatarPath(path);
        } else if (payload.hasNonNull("fileId")) {
            int fileId = payload.get("fileId").asInt();
            FileMetadata meta = FileRepo.getFileMetadata(fileId);
            if (!canUseFileAsAvatar(u.getId(), meta)) {
                client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Permission denied for avatar file")));
                return;
            }
            String path = "avatar-file:" + fileId;
            ProfileRepo.updateAvatar(u.getId(), path);
            u.setAvatarPath(path);
        }
        ProfileView pv = ProfileRepo.getProfile(u.getId());
        client.sendMessage(new Message(MessageType.PROFILE_UPDATE_RESP, JsonUtil.valueToTree(pv)));
        ServerManager.broadcastOnlineUsers();
    }

    private static boolean isValidEmail(String email) {
        return email != null && email.length() <= 185
                && !email.contains("\r") && !email.contains("\n")
                && EMAIL_PATTERN.matcher(email).matches();
    }

    private static boolean isValidPassword(String password) {
        return password != null && !password.trim().isEmpty()
                && password.length() >= 6
                && password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

    private static boolean isValidAvatarPath(String path) {
        return path != null && !path.isEmpty() && path.length() <= 255 && !path.contains("..");
    }

    private static boolean canUseFileAsAvatar(int userId, FileMetadata meta) {
        if (meta == null || userId <= 0) {
            return false;
        }
        if (meta.getUploaderId() == userId) {
            return true;
        }
        return "DM".equalsIgnoreCase(meta.getContextType()) && meta.getContextId() == userId;
    }

    private static boolean isOnOtpCooldown(String key) {
        long now = System.currentTimeMillis();
        Long prev = otpCooldowns.get(key);
        if (prev != null && now - prev < OTP_COOLDOWN_MS) {
            return true;
        }
        otpCooldowns.put(key, now);
        return false;
    }

    public static String maskEmail(String email) {
        if (email == null || !email.contains("@")) {
            return email != null ? email : "";
        }
        int at = email.indexOf('@');
        String local = email.substring(0, at);
        String domain = email.substring(at);
        if (local.length() <= 2) {
            return local.charAt(0) + "***" + domain;
        }
        return local.substring(0, 2) + "***" + domain;
    }
}
