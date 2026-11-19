package edu.vku.lancord.common.model;

import java.sql.Timestamp;

public class FriendItem {
    private int userId;
    private String username;
    private String displayName;
    private String avatarPath;
    private boolean online;
    private Timestamp since;

    public FriendItem() {}

    public FriendItem(int userId, String username, String displayName, String avatarPath,
                      boolean online, Timestamp since) {
        this.userId = userId;
        this.username = username;
        this.displayName = displayName;
        this.avatarPath = avatarPath;
        this.online = online;
        this.since = since;
    }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getDisplayName() { return displayName != null ? displayName : username; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public String getAvatarPath() { return avatarPath; }
    public void setAvatarPath(String avatarPath) { this.avatarPath = avatarPath; }
    public boolean isOnline() { return online; }
    public void setOnline(boolean online) { this.online = online; }
    public Timestamp getSince() { return since; }
    public void setSince(Timestamp since) { this.since = since; }
}
