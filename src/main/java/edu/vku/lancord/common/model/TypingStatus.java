package edu.vku.lancord.common.model;

/**
 * Trạng thái đang soạn tin nhắn (tín hiệu tạm thời trên RAM, không lưu DB).
 */
public class TypingStatus {
    private String contextType; // "DM" hoặc "GROUP"
    private int contextId;      // DM: peer/sender userId; GROUP: channelId
    private int userId;
    private String displayName;
    private boolean typing;

    public TypingStatus() {}

    public TypingStatus(String contextType, int contextId, int userId, String displayName, boolean typing) {
        this.contextType = contextType;
        this.contextId = contextId;
        this.userId = userId;
        this.displayName = displayName;
        this.typing = typing;
    }

    public String getContextType() { return contextType; }
    public void setContextType(String contextType) { this.contextType = contextType; }
    public int getContextId() { return contextId; }
    public void setContextId(int contextId) { this.contextId = contextId; }
    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public boolean isTyping() { return typing; }
    public void setTyping(boolean typing) { this.typing = typing; }
}
