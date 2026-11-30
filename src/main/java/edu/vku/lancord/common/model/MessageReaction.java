package edu.vku.lancord.common.model;

/**
 * Cảm xúc thả trên 1 tin nhắn (HEART, HAHA, ANGRY, SAD).
 */
public class MessageReaction {
    private int messageId;
    private int userId;
    private String username;
    private String displayName;
    private String reaction;

    public MessageReaction() {}

    public MessageReaction(int messageId, int userId, String username, String displayName, String reaction) {
        this.messageId = messageId;
        this.userId = userId;
        this.username = username;
        this.displayName = displayName;
        this.reaction = reaction;
    }

    public int getMessageId() { return messageId; }
    public void setMessageId(int messageId) { this.messageId = messageId; }
    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getDisplayName() { return displayName != null && !displayName.isBlank() ? displayName : username; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public String getReaction() { return reaction; }
    public void setReaction(String reaction) { this.reaction = reaction; }
}
