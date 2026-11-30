package edu.vku.lancord.common.model;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class ChatMessage {
    private int id;
    private int senderId;
    private String type; // "DM" or "GROUP"
    private int receiverId; // user_id or channel_id
    private String content;
    private Timestamp createdAt;
    
    // For UI display convenience
    private String senderName;
    private String senderDisplayName;
    private String senderAvatarPath;
    private String kind = "TEXT";
    private List<MessageReaction> reactions = new ArrayList<>();

    public ChatMessage() {}

    public ChatMessage(int id, int senderId, String type, int receiverId, String content) {
        this.id = id;
        this.senderId = senderId;
        this.type = type;
        this.receiverId = receiverId;
        this.content = content;
        this.kind = "TEXT";
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getSenderId() { return senderId; }
    public void setSenderId(int senderId) { this.senderId = senderId; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public int getReceiverId() { return receiverId; }
    public void setReceiverId(int receiverId) { this.receiverId = receiverId; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
    public String getSenderName() { return senderName; }
    public void setSenderName(String senderName) { this.senderName = senderName; }
    public String getSenderDisplayName() { return senderDisplayName != null ? senderDisplayName : senderName; }
    public void setSenderDisplayName(String senderDisplayName) { this.senderDisplayName = senderDisplayName; }
    public String getSenderAvatarPath() { return senderAvatarPath; }
    public void setSenderAvatarPath(String senderAvatarPath) { this.senderAvatarPath = senderAvatarPath; }
    public String getKind() { return kind; }
    public void setKind(String kind) { this.kind = kind; }
    public List<MessageReaction> getReactions() { return reactions; }
    public void setReactions(List<MessageReaction> reactions) {
        this.reactions = reactions != null ? reactions : new ArrayList<>();
    }
}
