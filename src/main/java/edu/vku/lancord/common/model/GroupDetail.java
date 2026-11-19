package edu.vku.lancord.common.model;

import java.util.ArrayList;
import java.util.List;

public class GroupDetail extends GroupSummary {
    private int ownerId;
    private String ownerName;
    private List<ChannelItem> channels = new ArrayList<>();

    public GroupDetail() {}

    public GroupDetail(int id, String name, String description, String avatarPath,
                       String joinPolicy, boolean isPublic, int memberCount, int roomCount,
                       String membership, int ownerId, String ownerName, List<ChannelItem> channels) {
        super(id, name, description, avatarPath, joinPolicy, isPublic, memberCount, roomCount, membership);
        this.ownerId = ownerId;
        this.ownerName = ownerName;
        if (channels != null) {
            this.channels = channels;
        }
    }

    public int getOwnerId() { return ownerId; }
    public void setOwnerId(int ownerId) { this.ownerId = ownerId; }
    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String ownerName) { this.ownerName = ownerName; }
    public List<ChannelItem> getChannels() { return channels; }
    public void setChannels(List<ChannelItem> channels) { this.channels = channels; }
}
