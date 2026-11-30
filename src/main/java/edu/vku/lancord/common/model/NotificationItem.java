package edu.vku.lancord.common.model;

import java.sql.Timestamp;

public class NotificationItem {
    private int id;
    private String kind; // MESSAGE, JOIN_REQUEST, JOIN_DECISION, FRIEND_REQUEST
    private String title;
    private String body;
    private Timestamp createdAt;
    private boolean read;
    private String contextType;
    private int contextId;
    private int actorId;

    public NotificationItem() {}

    public NotificationItem(int id, String kind, String title, String body,
                            Timestamp createdAt, boolean read, String contextType, int contextId) {
        this.id = id;
        this.kind = kind;
        this.title = title;
        this.body = body;
        this.createdAt = createdAt;
        this.read = read;
        this.contextType = contextType;
        this.contextId = contextId;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getKind() { return kind; }
    public void setKind(String kind) { this.kind = kind; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }
    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
    public boolean isRead() { return read; }
    public void setRead(boolean read) { this.read = read; }
    public String getContextType() { return contextType; }
    public void setContextType(String contextType) { this.contextType = contextType; }
    public int getContextId() { return contextId; }
    public void setContextId(int contextId) { this.contextId = contextId; }
    public int getActorId() { return actorId; }
    public void setActorId(int actorId) { this.actorId = actorId; }
}
