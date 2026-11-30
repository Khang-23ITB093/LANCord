package edu.vku.lancord.client.ui.v2.pages.welcome;

import edu.vku.lancord.client.ui.v2.components.ConversationRow;
import edu.vku.lancord.client.ui.v2.components.EmptyState;
import edu.vku.lancord.client.ui.v2.components.Icon;
import edu.vku.lancord.client.ui.v2.components.Toast;
import edu.vku.lancord.client.ui.v2.components.ToastLayer;
import edu.vku.lancord.client.ui.v2.router.Disposable;
import edu.vku.lancord.client.ui.v2.state.AppState;
import edu.vku.lancord.client.ui.v2.state.NavSection;
import edu.vku.lancord.common.model.ConversationItem;
import edu.vku.lancord.common.model.User;
import javafx.beans.value.ChangeListener;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;

public class WelcomeController implements Initializable, Disposable {
    @FXML private Label greetingLabel;
    @FXML private Label subtitleLabel;
    @FXML private HBox newGroupCard;
    @FXML private StackPane newGroupIconHost;
    @FXML private HBox addFriendCard;
    @FXML private StackPane addFriendIconHost;
    @FXML private VBox recentListContainer;
    @FXML private VBox recentList;
    @FXML private EmptyState emptyState;

    private ChangeListener<User> userListener;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        newGroupIconHost.getChildren().setAll(Icon.of("groups", 24.0, Color.web("#0068FF")));
        addFriendIconHost.getChildren().setAll(Icon.of("users", 24.0, Color.web("#0068FF")));

        updateUserGreeting();
        userListener = (obs, oldVal, newVal) -> updateUserGreeting();
        AppState.getInstance().currentUserProperty().addListener(userListener);

        newGroupCard.setOnMouseClicked(e -> {
            if (edu.vku.lancord.client.ui.v2.router.ViewRouter.getMainRouter() != null) {
                edu.vku.lancord.client.ui.v2.router.ViewRouter.getMainRouter()
                        .push(edu.vku.lancord.client.ui.v2.router.Route.CREATE_GROUP, null);
            }
        });

        addFriendCard.setOnMouseClicked(e -> {
            AppState.getInstance().setCurrentSection(NavSection.FRIENDS);
        });

        loadRecentConversations();
    }

    private void updateUserGreeting() {
        User u = AppState.getInstance().getCurrentUser();
        String name = (u != null && u.getDisplayName() != null) ? u.getDisplayName() : "Khang";
        greetingLabel.setText("Welcome back, " + name);
    }

    private void loadRecentConversations() {
        recentList.getChildren().clear();
        List<ConversationItem> convs = AppState.getInstance().getConversations();
        if (convs.isEmpty()) {
            emptyState.setDetails("chat", "No conversations yet", "Start a chat with a teammate or create a group to begin collaborating.");
            emptyState.setVisible(true);
            emptyState.setManaged(true);
            recentList.setVisible(false);
            recentList.setManaged(false);
            return;
        }

        emptyState.setVisible(false);
        emptyState.setManaged(false);
        recentList.setVisible(true);
        recentList.setManaged(true);

        int count = Math.min(3, convs.size());
        for (int i = 0; i < count; i++) {
            ConversationItem item = convs.get(i);
            ConversationRow row = new ConversationRow();
            row.setConversation(item);
            row.setOnClick(() -> {
                AppState.getInstance().setSelectedConversation(item);
                AppState.getInstance().setSelectedChannel(null);
                var router = edu.vku.lancord.client.ui.v2.router.ViewRouter.getMainRouter();
                if ("DM".equalsIgnoreCase(item.getContextType())) {
                    if (router != null) {
                        router.navigate(edu.vku.lancord.client.ui.v2.router.Route.CHAT_DM, null);
                    }
                    return;
                }
                var currentGroup = AppState.getInstance().getSelectedGroup();
                if (item.getGroupId() > 0 && (currentGroup == null || currentGroup.getId() != item.getGroupId())) {
                    AppState.getInstance().setSelectedGroup(null);
                    edu.vku.lancord.client.ui.v2.app.BackendProvider.directory().loadGroupDetail(item.getGroupId(), detail -> {
                        if (detail != null) {
                            AppState.getInstance().setSelectedGroup(detail);
                        }
                        if (router != null) {
                            router.navigate(edu.vku.lancord.client.ui.v2.router.Route.CHAT_GROUP, null);
                        }
                    });
                } else if (router != null) {
                    router.navigate(edu.vku.lancord.client.ui.v2.router.Route.CHAT_GROUP, null);
                }
            });
            recentList.getChildren().add(row);
        }
    }

    @Override
    public void onDispose() {
        if (userListener != null) {
            AppState.getInstance().currentUserProperty().removeListener(userListener);
            userListener = null;
        }
    }
}
