package edu.vku.lancord.client.ui.v2.pages.friends;

import edu.vku.lancord.client.ui.v2.api.EventSubscription;
import edu.vku.lancord.client.ui.v2.app.BackendProvider;
import edu.vku.lancord.client.ui.v2.components.Badge;
import edu.vku.lancord.client.ui.v2.components.EmptyState;
import edu.vku.lancord.client.ui.v2.components.FriendRow;
import edu.vku.lancord.client.ui.v2.components.Toast;
import edu.vku.lancord.client.ui.v2.components.ToastLayer;
import edu.vku.lancord.client.ui.v2.router.Disposable;
import edu.vku.lancord.client.ui.v2.router.Resumable;
import edu.vku.lancord.client.ui.v2.router.Route;
import edu.vku.lancord.client.ui.v2.router.ViewRouter;
import edu.vku.lancord.client.ui.v2.state.AppState;
import edu.vku.lancord.common.model.ConversationItem;
import edu.vku.lancord.common.model.FriendItem;
import edu.vku.lancord.common.model.FriendRequestItem;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;

/**
 * Danh sách bạn bè thật: tải từ server, nhận request đẩy, accept/decline gọi API.
 */
public class FriendsController implements Initializable, Disposable, Resumable {

    @FXML private Button addFriendBtn;
    @FXML private ToggleGroup tabsGroup;
    @FXML private ToggleButton tabAll;
    @FXML private ToggleButton tabOnline;
    @FXML private ToggleButton tabPending;
    @FXML private Badge pendingBadge;
    @FXML private VBox friendsList;
    @FXML private EmptyState emptyState;

    private final List<FriendItem> friends = new ArrayList<>();
    private final List<FriendRequestItem> requests = new ArrayList<>();
    private EventSubscription friendRequestSubscription;
    private EventSubscription friendListSubscription;
    private EventSubscription onlineUsersSubscription;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        addFriendBtn.setOnAction(e -> {
            if (ViewRouter.getMainRouter() != null) {
                ViewRouter.getMainRouter().push(Route.ADD_FRIEND, null);
            }
        });
        tabsGroup.selectedToggleProperty().addListener((obs, oldVal, newVal) -> refreshList());

        subscribeUpdates();
        loadFriends();
    }

    private void subscribeUpdates() {
        if (friendRequestSubscription == null) {
            friendRequestSubscription = BackendProvider.directory().onFriendRequest(request -> {
                boolean exists = requests.stream().anyMatch(r -> r.getFromUserId() == request.getFromUserId());
                if (!exists) {
                    requests.add(request);
                }
                refreshList();
            });
        }
        if (friendListSubscription == null) {
            friendListSubscription = BackendProvider.backend().onFriendListUpdated((newFriends, newRequests) -> {
                if (newFriends != null) {
                    friends.clear();
                    friends.addAll(newFriends);
                }
                if (newRequests != null) {
                    requests.clear();
                    requests.addAll(newRequests);
                }
                refreshList();
            });
        }
        if (onlineUsersSubscription == null) {
            onlineUsersSubscription = BackendProvider.directory().onOnlineUsersUpdate(online -> {
                for (FriendItem friend : friends) {
                    friend.setOnline(online.contains(friend.getUserId()));
                    friend.setAvatarPath(edu.vku.lancord.client.ui.v2.app.AvatarRegistry.resolveAvatarPath(
                            friend.getUserId(), friend.getAvatarPath()));
                }
                refreshList();
            });
        }
    }

    @Override
    public void onResume() {
        subscribeUpdates();
        loadFriends();
    }

    public void selectPendingTab() {
        tabPending.setSelected(true);
        refreshList();
    }

    private void loadFriends() {
        BackendProvider.directory().listFriends(items -> {
            friends.clear();
            friends.addAll(items);
            refreshList();
        });
        BackendProvider.directory().listFriendRequests(items -> {
            requests.clear();
            requests.addAll(items);
            refreshList();
        });
    }

    private void refreshList() {
        friendsList.getChildren().clear();
        pendingBadge.setCount(requests.size());
        if (tabPending.isSelected()) {
            renderPendingList();
        } else {
            renderFriendsList(tabOnline.isSelected());
        }
    }

    private void renderFriendsList(boolean onlyOnline) {
        boolean empty = true;
        for (FriendItem friend : friends) {
            if (onlyOnline && !friend.isOnline()) {
                continue;
            }
            empty = false;
            FriendRow row = new FriendRow();
            row.setFriend(friend, () -> openDirectMessage(friend));
            friendsList.getChildren().add(row);
        }
        emptyState.setVisible(empty);
        emptyState.setManaged(empty);
        if (empty) {
            emptyState.setDetails("users", "No friends found", "Try adding teammates to chat and collaborate.");
        }
    }

    private void renderPendingList() {
        boolean empty = requests.isEmpty();
        emptyState.setVisible(empty);
        emptyState.setManaged(empty);
        if (empty) {
            emptyState.setDetails("check", "No pending requests", "You have responded to all requests.");
            return;
        }

        for (FriendRequestItem request : requests) {
            FriendRow row = new FriendRow();
            row.setPendingRequest(request,
                    () -> respond(request, true),
                    () -> respond(request, false));
            friendsList.getChildren().add(row);
        }
    }

    private void respond(FriendRequestItem request, boolean accept) {
        BackendProvider.directory().respondFriendRequest(request.getRequestId(), accept, ok -> {
            if (!Boolean.TRUE.equals(ok)) {
                return;
            }
            requests.remove(request);
            AppState.getInstance().getIncomingFriendRequestIds().remove(request.getFromUserId());
            AppState.getInstance().setPendingFriendRequestCount(requests.size());
            if (accept) {
                AppState.getInstance().getFriendUserIds().add(request.getFromUserId());
                ToastLayer.show(Toast.Kind.SUCCESS, "Friend request",
                        "Accepted " + request.getDisplayName());
                BackendProvider.directory().listFriends(items -> {
                    friends.clear();
                    friends.addAll(items);
                    refreshList();
                });
            } else {
                ToastLayer.show(Toast.Kind.INFO, "Friend request", "Declined request");
                refreshList();
            }
        });
    }

    private void openDirectMessage(FriendItem friend) {
        ConversationItem conversation = new ConversationItem();
        conversation.setContextType("DM");
        conversation.setContextId(friend.getUserId());
        conversation.setTitle(friend.getDisplayName());
        conversation.setAvatarPath(friend.getAvatarPath());
        conversation.setOnline(friend.isOnline());
        AppState.getInstance().setSelectedConversation(conversation);
        if (ViewRouter.getMainRouter() != null) {
            ViewRouter.getMainRouter().navigate(Route.CHAT_DM, null);
        }
    }

    @Override
    public void onDispose() {
        if (friendRequestSubscription != null) {
            friendRequestSubscription.close();
            friendRequestSubscription = null;
        }
        if (friendListSubscription != null) {
            friendListSubscription.close();
            friendListSubscription = null;
        }
        if (onlineUsersSubscription != null) {
            onlineUsersSubscription.close();
            onlineUsersSubscription = null;
        }
    }
}
