package edu.vku.lancord.common.model;

import java.sql.Timestamp;

public class ReadReceipt {
    private int contextId;
    private int userId;
    private int lastMessageId;
    private Timestamp readAt;

    public ReadReceipt() {}

    public ReadReceipt(int contextId, int userId, int lastMessageId, Timestamp readAt) {
        this.contextId = contextId;
        this.userId = userId;
        this.lastMessageId = lastMessageId;
        this.readAt = readAt;
    }

    public int getContextId() { return contextId; }
    public void setContextId(int contextId) { this.contextId = contextId; }
    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }
    public int getLastMessageId() { return lastMessageId; }
    public void setLastMessageId(int lastMessageId) { this.lastMessageId = lastMessageId; }
    public Timestamp getReadAt() { return readAt; }
    public void setReadAt(Timestamp readAt) { this.readAt = readAt; }
}
