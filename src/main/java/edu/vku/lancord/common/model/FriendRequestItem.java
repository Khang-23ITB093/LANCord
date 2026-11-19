package edu.vku.lancord.common.model;

import java.sql.Timestamp;

public class FriendRequestItem {
    private int requestId;
    private int fromUserId;
    private String username;
    private String displayName;
    private String avatarPath;
    private Timestamp createdAt;

    public FriendRequestItem() {}

    public FriendRequestItem(int requestId, int fromUserId, String username,
                             String displayName, String avatarPath, Timestamp createdAt) {
        this.requestId = requestId;
        this.fromUserId = fromUserId;
        this.username = username;
        this.displayName = displayName;
        this.avatarPath = avatarPath;
        this.createdAt = createdAt;
    }

    public int getRequestId() { return requestId; }
    public void setRequestId(int requestId) { this.requestId = requestId; }
    public int getFromUserId() { return fromUserId; }
    public void setFromUserId(int fromUserId) { this.fromUserId = fromUserId; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getDisplayName() { return displayName != null ? displayName : username; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public String getAvatarPath() { return avatarPath; }
    public void setAvatarPath(String avatarPath) { this.avatarPath = avatarPath; }
    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
}
