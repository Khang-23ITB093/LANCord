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
import edu.vku.lancord.server.db.VerificationRepo;
import edu.vku.lancord.server.mail.MailService;
import edu.vku.lancord.server.observe.EventKind;
import edu.vku.lancord.server.observe.ServerEventBus;
import org.mindrot.jbcrypt.BCrypt;

/**
 * Dedicated handler for Account & Profile management messages (UI v2).
 * Keeps ClientHandler from growing beyond the 500-line architecture limit.
 */
public class AccountHandler {

    public static void handleProfileUpdate(ClientHandler client, JsonNode payload) throws Exception {
        User u = client.getUser();
        if (payload.hasNonNull("displayName")) {
            String dn = payload.get("displayName").asText().trim();
            ProfileRepo.updateDisplayName(u.getId(), dn);
            u.setDisplayName(dn);
        }
        if (payload.hasNonNull("avatarPath")) {
            String path = payload.get("avatarPath").asText().trim();
            ProfileRepo.updateAvatar(u.getId(), path);
            u.setAvatarPath(path);
        } else if (payload.hasNonNull("avatarFileId")) {
            int fileId = payload.get("avatarFileId").asInt();
            FileMetadata meta = FileRepo.getFileMetadata(fileId);
            if (meta != null) {
                String path = "avatar-file:" + fileId;
                ProfileRepo.updateAvatar(u.getId(), path);
                u.setAvatarPath(path);
            }
        }
        ProfileView pv = ProfileRepo.getProfile(u.getId());
        client.sendMessage(new Message(MessageType.PROFILE_UPDATE_RESP, JsonUtil.valueToTree(pv)));
        ServerManager.broadcastOnlineUsers();
        ServerEventBus.publish(EventKind.SERVER_START, u.getUsername(), "Updated profile: " + u.getDisplayName());
    }

    public static void handleEmailBindReq(ClientHandler client, JsonNode payload) throws Exception {
        User u = client.getUser();
        if (!payload.hasNonNull("email")) {
            client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Missing email parameter")));
            return;
        }
        String email = payload.get("email").asText().trim();
        if (!email.contains("@") || !email.contains(".")) {
            client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Invalid email format")));
            return;
        }
        User existing = ProfileRepo.findByEmail(email);
        if (existing != null && existing.getId() != u.getId()) {
            client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Email is already linked to another account")));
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
        String email = payload.hasNonNull("email") ? payload.get("email").asText().trim() : null;

        VerificationRepo.VerifyOutcome outcome = VerificationRepo.verifyCodeWithTarget(u.getId(), "EMAIL", code);
        switch (outcome.result) {
            case SUCCESS -> {
                // Client thường chỉ gửi {code}, nên lấy lại target email đã lưu khi tạo OTP.
                String targetEmail = (email != null && !email.isBlank()) ? email : outcome.target;
                if (targetEmail != null && !targetEmail.isBlank()) {
                    User existing = ProfileRepo.findByEmail(targetEmail);
                    if (existing != null && existing.getId() != u.getId()) {
                        client.sendMessage(new Message(MessageType.ERROR,
                                JsonUtil.valueToTree("Email is already linked to another account")));
                        return;
                    }
                    ProfileRepo.bindEmail(u.getId(), targetEmail);
                }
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
        User dbUser = ProfileRepo.getProfile(u.getId());
        if (dbUser == null || !BCrypt.checkpw(currentPassword, u.getPasswordHash())) {
            client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Incorrect current password")));
            return;
        }

        ProfileView pv = ProfileRepo.getProfile(u.getId());
        if (pv == null || pv.getEmail() == null || pv.getEmail().isBlank()) {
            client.sendMessage(new Message(MessageType.ERROR,
                    JsonUtil.valueToTree("Please link an email address first to receive security codes")));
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
        String code = payload.hasNonNull("code") ? payload.get("code").asText().trim() : "";
        String newPassword = payload.hasNonNull("newPassword") ? payload.get("newPassword").asText() : "";

        if (newPassword.length() < 6) {
            client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Password must be at least 6 characters")));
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
            client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("User not found")));
            return;
        }

        if (!verifyOnly && newPassword.length() < 6) {
            client.sendMessage(new Message(MessageType.ERROR, JsonUtil.valueToTree("Password must be at least 6 characters")));
            return;
        }

        VerificationRepo.VerifyResult res = VerificationRepo
                .verifyCodeWithTarget(pv.getId(), "PASSWORD_RESET", code, !verifyOnly).result;
        switch (res) {
            case SUCCESS -> {
                if (!verifyOnly) {
                    String hash = BCrypt.hashpw(newPassword, BCrypt.gensalt());
                    ProfileRepo.updatePassword(pv.getId(), hash);
                    ServerEventBus.publish(EventKind.SERVER_START, pv.getUsername(), "Password reset successfully via email");
                }
                client.sendMessage(new Message(MessageType.PROFILE_UPDATE_RESP, JsonUtil.valueToTree(pv)));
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
            String path = payload.get("avatarPath").asText();
            ProfileRepo.updateAvatar(u.getId(), path);
            u.setAvatarPath(path);
        } else if (payload.hasNonNull("fileId")) {
            int fileId = payload.get("fileId").asInt();
            FileMetadata meta = FileRepo.getFileMetadata(fileId);
            if (meta != null) {
                String path = "avatar-file:" + fileId;
                ProfileRepo.updateAvatar(u.getId(), path);
                u.setAvatarPath(path);
            }
        }
        ProfileView pv = ProfileRepo.getProfile(u.getId());
        client.sendMessage(new Message(MessageType.PROFILE_UPDATE_RESP, JsonUtil.valueToTree(pv)));
        ServerManager.broadcastOnlineUsers();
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
