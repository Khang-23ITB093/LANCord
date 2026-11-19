package edu.vku.lancord.common.model;

import java.sql.Timestamp;

public class JoinRequestItem {
    private int groupId;
    private int userId;
    private String username;
    private String displayName;
    private String avatarPath;
    private Timestamp requestedAt;

    public JoinRequestItem() {}

    public JoinRequestItem(int groupId, int userId, String username, String displayName,
                           String avatarPath, Timestamp requestedAt) {
        this.groupId = groupId;
        this.userId = userId;
        this.username = username;
        this.displayName = displayName;
        this.avatarPath = avatarPath;
        this.requestedAt = requestedAt;
    }

    public int getGroupId() { return groupId; }
    public void setGroupId(int groupId) { this.groupId = groupId; }
    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getDisplayName() { return displayName != null ? displayName : username; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public String getAvatarPath() { return avatarPath; }
    public void setAvatarPath(String avatarPath) { this.avatarPath = avatarPath; }
    public Timestamp getRequestedAt() { return requestedAt; }
    public void setRequestedAt(Timestamp requestedAt) { this.requestedAt = requestedAt; }
}
