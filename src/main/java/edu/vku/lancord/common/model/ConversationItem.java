package edu.vku.lancord.common.model;

import java.sql.Timestamp;

public class ConversationItem {
    private String contextType; // "DM" or "GROUP"
    private int contextId;      // userId for DM, channelId for GROUP
    private int groupId;        // groupId for GROUP (for navigation), 0 for DM
    private String title;
    private String avatarPath;
    private String preview;
    private Timestamp lastMessageAt;
    private int lastMessageId;
    private int unreadCount;
    private boolean online;

    public ConversationItem() {}

    public ConversationItem(String contextType, int contextId, int groupId, String title,
                            String avatarPath, String preview, Timestamp lastMessageAt,
                            int lastMessageId, int unreadCount, boolean online) {
        this.contextType = contextType;
        this.contextId = contextId;
        this.groupId = groupId;
        this.title = title;
        this.avatarPath = avatarPath;
        this.preview = preview;
        this.lastMessageAt = lastMessageAt;
        this.lastMessageId = lastMessageId;
        this.unreadCount = unreadCount;
        this.online = online;
    }

    public String getContextType() { return contextType; }
    public void setContextType(String contextType) { this.contextType = contextType; }
    public int getContextId() { return contextId; }
    public void setContextId(int contextId) { this.contextId = contextId; }
    public int getGroupId() { return groupId; }
    public void setGroupId(int groupId) { this.groupId = groupId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getAvatarPath() { return avatarPath; }
    public void setAvatarPath(String avatarPath) { this.avatarPath = avatarPath; }
    public String getPreview() { return preview; }
    public void setPreview(String preview) { this.preview = preview; }
    public Timestamp getLastMessageAt() { return lastMessageAt; }
    public void setLastMessageAt(Timestamp lastMessageAt) { this.lastMessageAt = lastMessageAt; }
    public int getLastMessageId() { return lastMessageId; }
    public void setLastMessageId(int lastMessageId) { this.lastMessageId = lastMessageId; }
    public int getUnreadCount() { return unreadCount; }
    public void setUnreadCount(int unreadCount) { this.unreadCount = unreadCount; }
    public boolean isOnline() { return online; }
    public void setOnline(boolean online) { this.online = online; }
}
