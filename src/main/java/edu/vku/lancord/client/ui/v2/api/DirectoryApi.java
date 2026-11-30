package edu.vku.lancord.client.ui.v2.api;

import edu.vku.lancord.common.model.*;

import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Directory, search, friends, and group discovery service.
 * All callbacks run on the JavaFX Application Thread.
 */
public interface DirectoryApi {
    void searchUsers(String query, Consumer<List<User>> done);
    void listFriends(Consumer<List<FriendItem>> done);
    void listFriendRequests(Consumer<List<FriendRequestItem>> done);
    void sendFriendRequest(int userId, Consumer<Boolean> done, Consumer<String> onError);
    void cancelFriendRequest(int userId, Consumer<Boolean> done);
    void respondFriendRequest(int requestId, boolean accept, Consumer<Boolean> done);

    void searchGroups(String query, boolean onlyPublic, Consumer<List<GroupSummary>> done);
    void loadGroupDetail(int groupId, Consumer<GroupDetail> done);
    void loadGroupMembers(int groupId, Consumer<List<MemberItem>> done);
    void joinGroup(int groupId, Consumer<String> doneMembership);
    void cancelGroupJoin(int groupId, Consumer<Boolean> done);
    default void cancelGroupJoinStatus(int groupId, Consumer<String> doneMembership) {
        cancelGroupJoin(groupId, ok -> {
            if (doneMembership != null) {
                doneMembership.accept(Boolean.TRUE.equals(ok) ? "NONE" : "ERROR");
            }
        });
    }
    void leaveGroup(int groupId, Consumer<Boolean> done);

    EventSubscription onOnlineUsersUpdate(Consumer<Set<Integer>> listener);
    EventSubscription onFriendRequest(Consumer<FriendRequestItem> listener);
}
