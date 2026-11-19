package edu.vku.lancord.common.model;

import java.sql.Timestamp;

public class MemberItem {
    private int userId;
    private String username;
    private String displayName;
    private String avatarPath;
    private String role;   // OWNER, ADMIN, MEMBER
    private String status; // ACTIVE, PENDING, BANNED
    private Timestamp joinedAt;
    private boolean online;

    public MemberItem() {}

    public MemberItem(int userId, String username, String displayName, String avatarPath,
                      String role, String status, Timestamp joinedAt, boolean online) {
        this.userId = userId;
        this.username = username;
        this.displayName = displayName;
        this.avatarPath = avatarPath;
        this.role = role;
        this.status = status;
        this.joinedAt = joinedAt;
        this.online = online;
    }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getDisplayName() { return displayName != null ? displayName : username; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public String getAvatarPath() { return avatarPath; }
    public void setAvatarPath(String avatarPath) { this.avatarPath = avatarPath; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Timestamp getJoinedAt() { return joinedAt; }
    public void setJoinedAt(Timestamp joinedAt) { this.joinedAt = joinedAt; }
    public boolean isOnline() { return online; }
    public void setOnline(boolean online) { this.online = online; }
}
