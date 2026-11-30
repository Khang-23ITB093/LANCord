package edu.vku.lancord.client.ui.v2.pages.friends;

import edu.vku.lancord.client.ui.v2.api.EventSubscription;
import edu.vku.lancord.client.ui.v2.app.BackendProvider;
import edu.vku.lancord.client.ui.v2.components.AvatarView;
import edu.vku.lancord.client.ui.v2.components.DelayedActionButton;
import edu.vku.lancord.client.ui.v2.components.EmptyState;
import edu.vku.lancord.client.ui.v2.components.IconButton;
import edu.vku.lancord.client.ui.v2.components.SearchField;
import edu.vku.lancord.client.ui.v2.components.Toast;
import edu.vku.lancord.client.ui.v2.components.ToastLayer;
import edu.vku.lancord.client.ui.v2.router.Disposable;
import edu.vku.lancord.client.ui.v2.router.Resumable;
import edu.vku.lancord.client.ui.v2.router.Route;
import edu.vku.lancord.client.ui.v2.router.ViewRouter;
import edu.vku.lancord.client.ui.v2.state.AppState;
import edu.vku.lancord.common.model.ConversationItem;
import edu.vku.lancord.common.model.GroupSummary;
import edu.vku.lancord.common.model.User;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.util.ResourceBundle;

/**
 * Tìm người + group qua server: {@code searchUsers} và {@code searchGroups}.
 */
public class SearchResultsController implements Initializable, Disposable, Resumable {

    @FXML private IconButton backBtn;
    @FXML private SearchField globalSearchField;
    @FXML private VBox peopleSection;
    @FXML private VBox peopleList;
    @FXML private VBox groupsSection;
    @FXML private VBox groupsList;
    @FXML private EmptyState emptyState;

    private String lastQuery = "";
    private EventSubscription groupMembershipSub;
    private EventSubscription friendListSub;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        backBtn.setIcon("chevron-left", 18.0);
        backBtn.setOnAction(e -> {
            if (ViewRouter.getMainRouter() != null) {
                ViewRouter.getMainRouter().pop();
            }
        });

        globalSearchField.onSubmit(this::search);
        globalSearchField.textProperty().addListener((obs, oldVal, newVal) -> search(newVal));
        subscribeUpdates();
        search("");
    }

    private void subscribeUpdates() {
        if (groupMembershipSub == null) {
            groupMembershipSub = BackendProvider.backend().onGroupMembershipChanged(() -> {
                if (!lastQuery.isEmpty()) search(lastQuery);
            });
        }
        if (friendListSub == null) {
            friendListSub = BackendProvider.backend().onFriendListUpdated((f, r) -> {
                if (!lastQuery.isEmpty()) search(lastQuery);
            });
        }
    }

    @Override
    public void onResume() {
        subscribeUpdates();
        if (!lastQuery.isEmpty()) {
            search(lastQuery);
        }
    }

    private void search(String query) {
        lastQuery = query == null ? "" : query.trim();
        if (lastQuery.isEmpty()) {
            clear(true);
            return;
        }

        BackendProvider.directory().searchUsers(lastQuery, users -> {
            stopTimers(peopleList);
            peopleList.getChildren().clear();
            for (User user : users) {
                peopleList.getChildren().add(personRow(user));
            }
            updateSections();
        });

        BackendProvider.directory().searchGroups(lastQuery, true, groups -> {
            stopTimers(groupsList);
            groupsList.getChildren().clear();
            for (GroupSummary group : groups) {
                groupsList.getChildren().add(groupRow(group));
            }
            updateSections();
        });
    }

    private void clear(boolean showEmpty) {
        stopTimers(peopleList);
        stopTimers(groupsList);
        peopleList.getChildren().clear();
        groupsList.getChildren().clear();
        peopleSection.setVisible(false);
        peopleSection.setManaged(false);
        groupsSection.setVisible(false);
        groupsSection.setManaged(false);
        emptyState.setVisible(showEmpty);
        emptyState.setManaged(showEmpty);
        if (showEmpty) {
            emptyState.setDetails("search", "Search LANCord", "Type a name or group to find people and groups.");
        }
    }

    private void updateSections() {
        boolean hasPeople = !peopleList.getChildren().isEmpty();
        boolean hasGroups = !groupsList.getChildren().isEmpty();
        peopleSection.setVisible(hasPeople);
        peopleSection.setManaged(hasPeople);
        groupsSection.setVisible(hasGroups);
        groupsSection.setManaged(hasGroups);
        boolean empty = !hasPeople && !hasGroups;
        emptyState.setVisible(empty);
        emptyState.setManaged(empty);
        if (empty) {
            emptyState.setDetails("search", "No results found", "No people or groups matched \"" + lastQuery + "\"");
        }
    }

    private HBox personRow(User user) {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-padding: 12px 16px; -fx-border-color: transparent transparent -zc-divider transparent; -fx-border-width: 0 0 1px 0;");

        AvatarView avatar = new AvatarView();
        avatar.setSize(AvatarView.Size.MD);
        avatar.setUser(user.getDisplayName() != null ? user.getDisplayName() : user.getUsername(), user.getAvatarPath());

        VBox text = new VBox(2);
        Label name = new Label(user.getDisplayName() != null ? user.getDisplayName() : user.getUsername());
        name.setStyle("-fx-font-weight: 600; -fx-font-size: 14px; -fx-text-fill: -zc-ink;");
        Label handle = new Label("@" + user.getUsername());
        handle.setStyle("-fx-font-size: 12px; -fx-text-fill: -zc-ink-2;");
        text.getChildren().addAll(name, handle);
        HBox.setHgrow(text, Priority.ALWAYS);

        Button message = new Button("Message");
        message.getStyleClass().add("btn-secondary");
        message.setStyle("-fx-font-size: 12px; -fx-font-weight: 600; -fx-text-fill: -zc-blue;");
        message.setOnAction(e -> openDirectMessage(user));

        Button addFriend = new Button();
        addFriend.setStyle("-fx-font-size: 12px; -fx-font-weight: 600; -fx-min-width: 112px;");
        bindFriendButtonState(addFriend, user);

        row.getChildren().addAll(avatar, text, message, addFriend);
        return row;
    }

    private void bindFriendButtonState(Button btn, User user) {
        AppState state = AppState.getInstance();
        DelayedActionButton.stopIfRunning(btn);
        btn.getStyleClass().removeAll("btn-primary", "btn-secondary", "btn-outline");

        if (state.getFriendUserIds().contains(user.getId())) {
            btn.setText("Friends");
            btn.getStyleClass().add("btn-secondary");
            btn.setDisable(true);
            return;
        }
        if (state.getIncomingFriendRequestIds().contains(user.getId())) {
            btn.setText("Incoming");
            btn.getStyleClass().add("btn-secondary");
            btn.setDisable(true);
            return;
        }
        if (state.getOutgoingFriendRequestIds().contains(user.getId())) {
            btn.setText("Cancel request");
            btn.getStyleClass().add("btn-outline");
            btn.setDisable(false);
            btn.setOnAction(e -> {
                btn.setDisable(true);
                BackendProvider.directory().cancelFriendRequest(user.getId(), ok -> {
                    ToastLayer.show(Toast.Kind.INFO, "Friend request", "Cancelled request to @" + user.getUsername());
                    bindFriendButtonState(btn, user);
                });
            });
            return;
        }

        btn.setText("Add friend");
        btn.getStyleClass().add("btn-primary");
        btn.setDisable(false);
        btn.setOnAction(e -> DelayedActionButton.trigger(btn, 3, () -> {
            btn.setDisable(true);
            BackendProvider.directory().sendFriendRequest(user.getId(), ok -> {
                ToastLayer.show(Toast.Kind.SUCCESS, "Friend request", "Sent to @" + user.getUsername());
                bindFriendButtonState(btn, user);
            }, err -> {
                ToastLayer.show(Toast.Kind.ERROR, "Friend request", err);
                bindFriendButtonState(btn, user);
            });
        }));
    }

    private HBox groupRow(GroupSummary group) {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-padding: 12px 16px; -fx-border-color: transparent transparent -zc-divider transparent; -fx-border-width: 0 0 1px 0;");

        AvatarView avatar = new AvatarView();
        avatar.setSize(AvatarView.Size.MD);
        avatar.setUser(group.getName(), group.getAvatarPath());

        VBox text = new VBox(2);
        Label name = new Label(group.getName());
        name.setStyle("-fx-font-weight: 600; -fx-font-size: 14px; -fx-text-fill: -zc-ink;");
        Label meta = new Label((group.getJoinPolicy() == null ? "OPEN" : group.getJoinPolicy())
                + " · " + group.getMemberCount() + " members");
        meta.setStyle("-fx-font-size: 12px; -fx-text-fill: -zc-ink-2;");
        text.getChildren().addAll(name, meta);
        HBox.setHgrow(text, Priority.ALWAYS);

        Button action = new Button();
        action.setStyle("-fx-font-size: 12px; -fx-font-weight: 600; -fx-min-width: 112px;");
        bindGroupActionState(action, group);

        row.getChildren().addAll(avatar, text, action);
        return row;
    }

    private void bindGroupActionState(Button action, GroupSummary group) {
        DelayedActionButton.stopIfRunning(action);
        action.getStyleClass().removeAll("btn-primary", "btn-secondary", "btn-outline");
        String membership = group.getMembership() == null ? "NONE" : group.getMembership().toUpperCase();

        if ("MEMBER".equals(membership) || "OWNER".equals(membership) || "ADMIN".equals(membership)) {
            action.setText("Member");
            action.getStyleClass().add("btn-secondary");
            action.setDisable(true);
            return;
        }
        if ("BANNED".equals(membership)) {
            action.setText("Banned");
            action.getStyleClass().add("btn-secondary");
            action.setDisable(true);
            return;
        }
        if ("PENDING".equals(membership)) {
            action.setText("Cancel request");
            action.getStyleClass().add("btn-outline");
            action.setDisable(false);
            action.setOnAction(e -> {
                action.setDisable(true);
                BackendProvider.directory().cancelGroupJoinStatus(group.getId(), status -> {
                    if ("JOINED".equalsIgnoreCase(status)) {
                        group.setMembership("MEMBER");
                        ToastLayer.show(Toast.Kind.INFO, "Group", "You are already a member of " + group.getName());
                    } else if (status != null && status.startsWith("ERROR")) {
                        ToastLayer.show(Toast.Kind.ERROR, "Group", status.replaceFirst("^ERROR:", ""));
                    } else {
                        group.setMembership("NONE");
                        ToastLayer.show(Toast.Kind.INFO, "Group", "Cancelled join request");
                    }
                    bindGroupActionState(action, group);
                });
            });
            return;
        }

        String label = "APPROVAL".equalsIgnoreCase(group.getJoinPolicy()) ? "Request" : "Join";
        action.setText(label);
        action.getStyleClass().add("btn-primary");
        action.setDisable(false);
        action.setOnAction(e -> DelayedActionButton.trigger(action, 3, () -> {
            action.setDisable(true);
            BackendProvider.directory().joinGroup(group.getId(), newMembership -> {
                if ("JOINED".equalsIgnoreCase(newMembership)) {
                    group.setMembership("MEMBER");
                    ToastLayer.show(Toast.Kind.SUCCESS, "Group", "Joined " + group.getName());
                } else if ("PENDING".equalsIgnoreCase(newMembership)) {
                    group.setMembership("PENDING");
                    ToastLayer.show(Toast.Kind.SUCCESS, "Group", "Join request sent");
                } else {
                    ToastLayer.show(Toast.Kind.ERROR, "Group",
                            newMembership != null ? newMembership.replaceFirst("^ERROR:", "") : "Cannot join group");
                }
                bindGroupActionState(action, group);
            });
        }));
    }

    private void stopTimers(VBox container) {
        if (container == null) {
            return;
        }
        for (Node row : container.getChildren()) {
            if (row instanceof HBox hbox) {
                for (Node child : hbox.getChildren()) {
                    if (child instanceof Button b) {
                        DelayedActionButton.stopIfRunning(b);
                    }
                }
            }
        }
    }

    private void openDirectMessage(User user) {
        ConversationItem conversation = new ConversationItem();
        conversation.setContextType("DM");
        conversation.setContextId(user.getId());
        conversation.setTitle(user.getDisplayName() != null ? user.getDisplayName() : user.getUsername());
        conversation.setAvatarPath(user.getAvatarPath());
        AppState.getInstance().setSelectedConversation(conversation);
        if (ViewRouter.getMainRouter() != null) {
            ViewRouter.getMainRouter().navigate(Route.CHAT_DM, null);
        }
    }

    @Override
    public void onDispose() {
        stopTimers(peopleList);
        stopTimers(groupsList);
        if (groupMembershipSub != null) {
            groupMembershipSub.close();
            groupMembershipSub = null;
        }
        if (friendListSub != null) {
            friendListSub.close();
            friendListSub = null;
        }
    }
}
