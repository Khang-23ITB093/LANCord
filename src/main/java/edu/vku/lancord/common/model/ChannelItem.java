package edu.vku.lancord.common.model;

public class ChannelItem {
    private int id;
    private int groupId;
    private String name;
    private String kind; // TEXT, ROOM
    private String topic;
    private boolean isPrivate;
    private int position;
    private int memberCount;
    private int streamerCount;

    public ChannelItem() {}

    public ChannelItem(int id, int groupId, String name, String kind, String topic,
                       boolean isPrivate, int position, int memberCount, int streamerCount) {
        this.id = id;
        this.groupId = groupId;
        this.name = name;
        this.kind = kind;
        this.topic = topic;
        this.isPrivate = isPrivate;
        this.position = position;
        this.memberCount = memberCount;
        this.streamerCount = streamerCount;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getGroupId() { return groupId; }
    public void setGroupId(int groupId) { this.groupId = groupId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getKind() { return kind; }
    public void setKind(String kind) { this.kind = kind; }
    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }
    public boolean isPrivate() { return isPrivate; }
    public void setPrivate(boolean isPrivate) { this.isPrivate = isPrivate; }
    public int getPosition() { return position; }
    public void setPosition(int position) { this.position = position; }
    public int getMemberCount() { return memberCount; }
    public void setMemberCount(int memberCount) { this.memberCount = memberCount; }
    public int getStreamerCount() { return streamerCount; }
    public void setStreamerCount(int streamerCount) { this.streamerCount = streamerCount; }
}
