package edu.vku.lancord.common.model;

public class GroupSummary {
    private int id;
    private String name;
    private String description;
    private String avatarPath;
    private String joinPolicy; // OPEN, APPROVAL, INVITE_ONLY
    private boolean isPublic;
    private int memberCount;
    private int roomCount;
    private String membership; // NONE, PENDING, MEMBER, OWNER, ADMIN

    public GroupSummary() {}

    public GroupSummary(int id, String name, String description, String avatarPath,
                        String joinPolicy, boolean isPublic, int memberCount, int roomCount, String membership) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.avatarPath = avatarPath;
        this.joinPolicy = joinPolicy;
        this.isPublic = isPublic;
        this.memberCount = memberCount;
        this.roomCount = roomCount;
        this.membership = membership;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getAvatarPath() { return avatarPath; }
    public void setAvatarPath(String avatarPath) { this.avatarPath = avatarPath; }
    public String getJoinPolicy() { return joinPolicy; }
    public void setJoinPolicy(String joinPolicy) { this.joinPolicy = joinPolicy; }
    public boolean isPublic() { return isPublic; }
    public void setPublic(boolean isPublic) { this.isPublic = isPublic; }
    public int getMemberCount() { return memberCount; }
    public void setMemberCount(int memberCount) { this.memberCount = memberCount; }
    public int getRoomCount() { return roomCount; }
    public void setRoomCount(int roomCount) { this.roomCount = roomCount; }
    public String getMembership() { return membership; }
    public void setMembership(String membership) { this.membership = membership; }
}
