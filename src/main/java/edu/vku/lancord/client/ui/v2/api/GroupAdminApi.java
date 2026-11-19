package edu.vku.lancord.client.ui.v2.api;

import edu.vku.lancord.common.model.ChannelItem;
import edu.vku.lancord.common.model.GroupDetail;
import edu.vku.lancord.common.model.JoinRequestItem;

import java.util.List;
import java.util.function.Consumer;

/**
 * Thao tác quản trị group (chủ/admin): duyệt yêu cầu, kick, sửa setting, tạo kênh/room.
 * Callback chạy trên JavaFX Application Thread.
 */
public interface GroupAdminApi {

    void listJoinRequests(int groupId, Consumer<List<JoinRequestItem>> done);

    void decideJoinRequest(int groupId, int userId, boolean approve, Consumer<Boolean> done);

    void kickMember(int groupId, int userId, Consumer<Boolean> done);

    void updateGroupSettings(int groupId, String name, String description,
                            String joinPolicy, boolean isPublic,
                            Consumer<GroupDetail> done);

    void createChannel(int groupId, String name, String kind, boolean isPrivate, String topic,
                       Consumer<ChannelItem> done);

    void createGroup(String name, String description, String joinPolicy, boolean isPublic,
                     Consumer<GroupDetail> done);

    void inviteToGroup(int groupId, int userId, Consumer<Boolean> done);
}
