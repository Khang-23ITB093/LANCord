package edu.vku.lancord.client.ui.v2.pages.friends;

import edu.vku.lancord.client.ui.v2.app.BackendProvider;
import edu.vku.lancord.client.ui.v2.components.AvatarView;
import edu.vku.lancord.client.ui.v2.components.EmptyState;
import edu.vku.lancord.client.ui.v2.components.IconButton;
import edu.vku.lancord.client.ui.v2.components.SearchField;
import edu.vku.lancord.client.ui.v2.components.Toast;
import edu.vku.lancord.client.ui.v2.components.ToastLayer;
import edu.vku.lancord.client.ui.v2.router.Disposable;
import edu.vku.lancord.client.ui.v2.router.Route;
import edu.vku.lancord.client.ui.v2.router.ViewRouter;
import edu.vku.lancord.client.ui.v2.state.AppState;
import edu.vku.lancord.common.model.ConversationItem;
import edu.vku.lancord.common.model.GroupSummary;
import edu.vku.lancord.common.model.User;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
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
public class SearchResultsController implements Initializable, Disposable {

    @FXML private IconButton backBtn;
    @FXML private SearchField globalSearchField;
    @FXML private VBox peopleSection;
    @FXML private VBox peopleList;
    @FXML private VBox groupsSection;
    @FXML private VBox groupsList;
    @FXML private EmptyState emptyState;

    private String lastQuery = "";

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
        search("");
    }

    private void search(String query) {
        lastQuery = query == null ? "" : query.trim();
        if (lastQuery.isEmpty()) {
            clear(true);
            return;
        }

        BackendProvider.directory().searchUsers(lastQuery, users -> {
            peopleList.getChildren().clear();
            for (User user : users) {
                peopleList.getChildren().add(personRow(user));
            }
            updateSections();
        });

        BackendProvider.directory().searchGroups(lastQuery, true, groups -> {
            groupsList.getChildren().clear();
            for (GroupSummary group : groups) {
                groupsList.getChildren().add(groupRow(group));
            }
            updateSections();
        });
    }

    private void clear(boolean showEmpty) {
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

        Button addFriend = new Button("Add friend");
        addFriend.getStyleClass().add("btn-secondary");
        addFriend.setStyle("-fx-font-size: 12px; -fx-font-weight: 600;");
        addFriend.setOnAction(e -> {
            BackendProvider.directory().sendFriendRequest(user.getId(), ok -> {
                addFriend.setText("Requested");
                addFriend.setDisable(true);
                ToastLayer.show(Toast.Kind.SUCCESS, "Friend request", "Sent to @" + user.getUsername());
            }, err -> ToastLayer.show(Toast.Kind.ERROR, "Friend request", err));
        });

        row.getChildren().addAll(avatar, text, message, addFriend);
        return row;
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

        Button action = new Button(actionLabel(group));
        action.getStyleClass().add("btn-secondary");
        action.setStyle("-fx-font-size: 12px; -fx-font-weight: 600;");
        if (!"Join".equals(actionLabel(group)) && !"Request".equals(actionLabel(group))) {
            action.setDisable(true);
        }
        action.setOnAction(e -> {
            BackendProvider.directory().joinGroup(group.getId(), membership -> {
                action.setText("PENDING".equalsIgnoreCase(membership) ? "Requested" : "Member");
                action.setDisable(true);
                ToastLayer.show(Toast.Kind.SUCCESS, "Group",
                        "PENDING".equalsIgnoreCase(membership) ? "Join request sent" : "Joined " + group.getName());
            });
        });

        row.getChildren().addAll(avatar, text, action);
        return row;
    }

    private String actionLabel(GroupSummary group) {
        String membership = group.getMembership() == null ? "NONE" : group.getMembership().toUpperCase();
        if ("MEMBER".equals(membership) || "OWNER".equals(membership) || "ADMIN".equals(membership)) {
            return "Member";
        }
        if ("PENDING".equals(membership)) {
            return "Requested";
        }
        return "APPROVAL".equalsIgnoreCase(group.getJoinPolicy()) ? "Request" : "Join";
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
        // Không giữ subscription.
    }
}
