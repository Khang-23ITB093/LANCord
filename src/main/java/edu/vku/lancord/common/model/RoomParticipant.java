package edu.vku.lancord.common.model;

public class RoomParticipant {
    private int userId;
    private String username;
    private String displayName;
    private int senderId;
    private boolean camOn;
    private boolean micOn;
    private boolean sharing;

    public RoomParticipant() {}

    public RoomParticipant(int userId, String username, String displayName, int senderId,
                           boolean camOn, boolean micOn, boolean sharing) {
        this.userId = userId;
        this.username = username;
        this.displayName = displayName;
        this.senderId = senderId;
        this.camOn = camOn;
        this.micOn = micOn;
        this.sharing = sharing;
    }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getDisplayName() { return displayName != null ? displayName : username; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public int getSenderId() { return senderId; }
    public void setSenderId(int senderId) { this.senderId = senderId; }
    public boolean isCamOn() { return camOn; }
    public void setCamOn(boolean camOn) { this.camOn = camOn; }
    public boolean isMicOn() { return micOn; }
    public void setMicOn(boolean micOn) { this.micOn = micOn; }
    public boolean isSharing() { return sharing; }
    public void setSharing(boolean sharing) { this.sharing = sharing; }
}
