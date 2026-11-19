package edu.vku.lancord.common.model;

import java.util.ArrayList;
import java.util.List;

public class RoomState {
    private int channelId;
    private int groupId;
    private List<RoomParticipant> participants = new ArrayList<>();
    private int sharingUserId;

    public RoomState() {}

    public RoomState(int channelId, int groupId, List<RoomParticipant> participants, int sharingUserId) {
        this.channelId = channelId;
        this.groupId = groupId;
        if (participants != null) {
            this.participants = participants;
        }
        this.sharingUserId = sharingUserId;
    }

    public int getChannelId() { return channelId; }
    public void setChannelId(int channelId) { this.channelId = channelId; }
    public int getGroupId() { return groupId; }
    public void setGroupId(int groupId) { this.groupId = groupId; }
    public List<RoomParticipant> getParticipants() { return participants; }
    public void setParticipants(List<RoomParticipant> participants) { this.participants = participants; }
    public int getSharingUserId() { return sharingUserId; }
    public void setSharingUserId(int sharingUserId) { this.sharingUserId = sharingUserId; }
}
