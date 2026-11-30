package edu.vku.lancord.client.ui.v2.shell.rail;

import edu.vku.lancord.client.ui.v2.components.AvatarView;
import edu.vku.lancord.client.ui.v2.components.Badge;
import edu.vku.lancord.client.ui.v2.components.Icon;
import edu.vku.lancord.client.ui.v2.router.Route;
import edu.vku.lancord.client.ui.v2.router.ViewRouter;
import edu.vku.lancord.client.ui.v2.state.AppState;
import edu.vku.lancord.client.ui.v2.state.NavSection;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;

import java.net.URL;
import java.util.ResourceBundle;

public class RailController implements Initializable {
    @FXML private StackPane railLogo;
    @FXML private ToggleGroup navGroup;
    @FXML private ToggleButton railChatsBtn;
    @FXML private ToggleButton railFriendsBtn;
    @FXML private ToggleButton railGroupsBtn;
    @FXML private ToggleButton railNotificationsBtn;
    @FXML private Button railCreateBtn;
    @FXML private AvatarView railProfileBtn;
    @FXML private ToggleButton railSettingsBtn;
    @FXML private Badge unreadBadgeRail;
    @FXML private Badge friendsBadgeRail;
    @FXML private Badge groupsBadgeRail;
    @FXML private Badge notificationsBadgeRail;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // Setup icons
        updateButtonIcon(railChatsBtn, "chat", true);
        updateButtonIcon(railFriendsBtn, "users", false);
        updateButtonIcon(railGroupsBtn, "groups", false);
        updateButtonIcon(railNotificationsBtn, "bell", false);
        railCreateBtn.setGraphic(Icon.of("plus", 20.0, Color.web("#0068FF")));
        updateButtonIcon(railSettingsBtn, "settings", false);

        railProfileBtn.setSize(AvatarView.Size.MD);
        railProfileBtn.setUser("Khang Vo", null);
        railProfileBtn.setShowStatus(true);
        railProfileBtn.setOnline(true);
        railProfileBtn.setClickable(() -> AppState.getInstance().setCurrentSection(NavSection.SETTINGS));

        // Badge bindings (Chats, Friends, Groups, Notifications)
        AppState state = AppState.getInstance();
        state.totalUnreadProperty().addListener((obs, oldVal, newVal) -> unreadBadgeRail.setCount(newVal.intValue()));
        unreadBadgeRail.setCount(state.getTotalUnread());

        if (friendsBadgeRail != null) {
            state.pendingFriendRequestCountProperty().addListener((obs, ov, nv) ->
                    friendsBadgeRail.setCount(nv.intValue()));
            friendsBadgeRail.setCount(state.getPendingFriendRequestCount());
        }
        if (groupsBadgeRail != null) {
            state.pendingGroupJoinRequestCountProperty().addListener((obs, ov, nv) ->
                    groupsBadgeRail.setCount(nv.intValue()));
            groupsBadgeRail.setCount(state.getPendingGroupJoinRequestCount());
        }
        if (notificationsBadgeRail != null) {
            state.unreadNotificationCountProperty().addListener((obs, ov, nv) ->
                    notificationsBadgeRail.setCount(nv.intValue()));
            notificationsBadgeRail.setCount(state.getUnreadNotificationCountProp());
        }

        // Nav click actions
        railChatsBtn.setOnAction(e -> {
            AppState.getInstance().setCurrentSection(NavSection.CHATS);
            updateIcons();
            if (ViewRouter.getMainRouter() != null) {
                ViewRouter.getMainRouter().navigate(Route.WELCOME, null);
            }
        });
        railFriendsBtn.setOnAction(e -> {
            AppState.getInstance().setCurrentSection(NavSection.FRIENDS);
            updateIcons();
            if (ViewRouter.getMainRouter() != null) {
                ViewRouter.getMainRouter().navigate(Route.FRIENDS, null);
            }
        });
        railGroupsBtn.setOnAction(e -> {
            AppState.getInstance().setCurrentSection(NavSection.GROUPS);
            updateIcons();
        });
        railNotificationsBtn.setOnAction(e -> {
            AppState.getInstance().setCurrentSection(NavSection.NOTIFICATIONS);
            updateIcons();
            if (ViewRouter.getMainRouter() != null) {
                ViewRouter.getMainRouter().navigate(Route.NOTIFICATIONS, null);
            }
        });
        railSettingsBtn.setOnAction(e -> {
            AppState.getInstance().setCurrentSection(NavSection.SETTINGS);
            updateIcons();
            if (ViewRouter.getMainRouter() != null) {
                ViewRouter.getMainRouter().navigate(Route.SETTINGS, null);
            }
        });

        // AppState listener
        AppState.getInstance().currentSectionProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal == NavSection.CHATS) railChatsBtn.setSelected(true);
            else if (newVal == NavSection.FRIENDS) railFriendsBtn.setSelected(true);
            else if (newVal == NavSection.GROUPS) railGroupsBtn.setSelected(true);
            else if (newVal == NavSection.NOTIFICATIONS) railNotificationsBtn.setSelected(true);
            else if (newVal == NavSection.SETTINGS) railSettingsBtn.setSelected(true);
            updateIcons();
        });

        state.currentUserProperty().addListener((obs, ov, user) -> updateProfileAvatar(user));
        updateProfileAvatar(state.getCurrentUser());
    }

    private void updateProfileAvatar(edu.vku.lancord.common.model.User user) {
        if (user != null) {
            String name = user.getDisplayName() != null ? user.getDisplayName() : user.getUsername();
            railProfileBtn.setUser(user.getId(), name, user.getAvatarPath());
        }
    }

    private void updateIcons() {
        updateButtonIcon(railChatsBtn, "chat", railChatsBtn.isSelected());
        updateButtonIcon(railFriendsBtn, "users", railFriendsBtn.isSelected());
        updateButtonIcon(railGroupsBtn, "groups", railGroupsBtn.isSelected());
        updateButtonIcon(railNotificationsBtn, "bell", railNotificationsBtn.isSelected());
        updateButtonIcon(railSettingsBtn, "settings", railSettingsBtn.isSelected());
    }

    private void updateButtonIcon(ToggleButton btn, String iconName, boolean active) {
        Color c = active ? Color.web("#0068FF") : Color.web("#6B7280");
        btn.setGraphic(Icon.of(iconName, 20.0, c));
    }
}
