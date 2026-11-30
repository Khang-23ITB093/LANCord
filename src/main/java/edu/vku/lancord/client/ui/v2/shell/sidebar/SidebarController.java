package edu.vku.lancord.client.ui.v2.shell.sidebar;

import edu.vku.lancord.client.ui.v2.api.EventSubscription;
import edu.vku.lancord.client.ui.v2.app.AppBootstrap;
import edu.vku.lancord.client.ui.v2.app.BackendProvider;
import edu.vku.lancord.client.ui.v2.components.AvatarView;
import edu.vku.lancord.client.ui.v2.components.ChannelRow;
import edu.vku.lancord.client.ui.v2.components.ConversationRow;
import edu.vku.lancord.client.ui.v2.components.Icon;
import edu.vku.lancord.client.ui.v2.components.IconButton;
import edu.vku.lancord.client.ui.v2.components.RoomRow;
import edu.vku.lancord.client.ui.v2.components.SearchField;
import edu.vku.lancord.client.ui.v2.router.Disposable;
import edu.vku.lancord.client.ui.v2.router.Route;
import edu.vku.lancord.client.ui.v2.router.ViewRouter;
import edu.vku.lancord.client.ui.v2.state.AppState;
import edu.vku.lancord.client.ui.v2.state.NavSection;
import edu.vku.lancord.common.model.ChannelItem;
import edu.vku.lancord.common.model.ConversationItem;
import edu.vku.lancord.common.model.FriendItem;
import edu.vku.lancord.common.model.FriendRequestItem;
import edu.vku.lancord.common.model.GroupDetail;
import edu.vku.lancord.common.model.GroupSummary;
import edu.vku.lancord.common.model.User;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;

/**
 * Sidebar 5 chế độ, dữ liệu lấy từ server qua {@code ChatApi}/{@code DirectoryApi}.
 * Mọi subscription được huỷ trong {@link #onDispose()}.
 */
public class SidebarController implements Initializable, Disposable {

    @FXML private Label sidebarTitle;
    @FXML private IconButton quickActionBtn;
    @FXML private SearchField sidebarSearch;
    @FXML private HBox filterChipsBox;
    @FXML private ToggleGroup filterGroup;
    @FXML private ToggleButton filterAll;
    @FXML private ToggleButton filterUnread;
    @FXML private ToggleButton filterGroups;
    @FXML private VBox conversationList;
    @FXML private HBox userFooter;
    @FXML private AvatarView footerAvatar;
    @FXML private Label footerUsername;
    @FXML private Label footerStatus;
    @FXML private IconButton logoutBtn;

    private final List<ConversationItem> conversations = new ArrayList<>();
    private final List<FriendItem> friends = new ArrayList<>();
    private final List<FriendRequestItem> friendRequests = new ArrayList<>();
    private final List<GroupSummary> myGroups = new ArrayList<>();
    private final List<EventSubscription> subscriptions = new ArrayList<>();

    private ConversationRow selectedRow;
    private GroupDetail activeGroup;
    private javafx.beans.value.ChangeListener<User> userListener;
    private javafx.beans.value.ChangeListener<NavSection> sectionListener;
    private javafx.beans.value.ChangeListener<GroupDetail> groupListener;
    private javafx.beans.value.ChangeListener<Boolean> disconnectListener;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        quickActionBtn.setIcon("plus", 16.0);
        quickActionBtn.setOnAction(e -> handleQuickAction());
        logoutBtn.setIcon("log-out", 18.0);
        logoutBtn.setOnAction(e -> AppBootstrap.signOut());

        footerAvatar.setSize(AvatarView.Size.MD);
        footerAvatar.setShowStatus(true);
        footerAvatar.setOnline(true);

        AppState state = AppState.getInstance();
        userListener = (o, ov, nv) -> renderFooter(nv);
        sectionListener = (o, ov, nv) -> {
            activeGroup = null;
            updateVariant(nv);
        };
        groupListener = (o, ov, nv) -> {
            if (nv != null && AppState.getInstance().getCurrentSection() == NavSection.GROUPS) {
                activeGroup = nv;
                updateVariant(NavSection.GROUPS);
            } else if (nv == null && activeGroup != null) {
                activeGroup = null;
                updateVariant(AppState.getInstance().getCurrentSection());
            }
        };
        disconnectListener = (o, ov, dc) -> renderFooter(state.getCurrentUser());
        state.currentUserProperty().addListener(userListener);
        state.currentSectionProperty().addListener(sectionListener);
        state.selectedGroupProperty().addListener(groupListener);
        state.disconnectedProperty().addListener(disconnectListener);

        filterGroup.selectedToggleProperty().addListener((o, ov, nv) -> refreshContent());
        sidebarSearch.textProperty().addListener((o, ov, nv) -> refreshContent());
        sidebarSearch.onSubmit(q -> {
            if (ViewRouter.getMainRouter() != null) {
                ViewRouter.getMainRouter().push(Route.SEARCH, null);
            }
        });

        renderFooter(state.getCurrentUser());
        subscribeEvents();
        loadConversations();
        updateVariant(state.getCurrentSection());
    }

    private void subscribeEvents() {
        subscriptions.add(BackendProvider.chat().onMessage(message -> loadConversations()));
        subscriptions.add(BackendProvider.chat().onUnreadUpdate(update -> {
            for (ConversationItem item : conversations) {
                if (item.getContextId() == update.getContextId()
                        && item.getContextType().equalsIgnoreCase(update.getContextType())) {
                    item.setUnreadCount(update.getUnreadCount());
                }
            }
            recomputeUnread();
            refreshContent();
        }));
        subscriptions.add(BackendProvider.directory().onOnlineUsersUpdate(online -> {
            for (ConversationItem item : conversations) {
                if ("DM".equalsIgnoreCase(item.getContextType())) {
                    item.setOnline(online.contains(item.getContextId()));
                    item.setAvatarPath(edu.vku.lancord.client.ui.v2.app.AvatarRegistry.resolveAvatarPath(
                            item.getContextId(), item.getAvatarPath()));
                }
            }
            for (FriendItem friend : friends) {
                friend.setOnline(online.contains(friend.getUserId()));
                friend.setAvatarPath(edu.vku.lancord.client.ui.v2.app.AvatarRegistry.resolveAvatarPath(
                        friend.getUserId(), friend.getAvatarPath()));
            }
            refreshContent();
        }));
        subscriptions.add(BackendProvider.directory().onFriendRequest(request -> {
            boolean exists = friendRequests.stream().anyMatch(r -> r.getFromUserId() == request.getFromUserId());
            if (!exists) {
                friendRequests.add(request);
            }
            if (AppState.getInstance().getCurrentSection() == NavSection.FRIENDS) {
                refreshContent();
            }
        }));
        subscriptions.add(BackendProvider.backend().onFriendListUpdated((newFriends, newRequests) -> {
            if (newFriends != null) {
                friends.clear();
                friends.addAll(newFriends);
            }
            if (newRequests != null) {
                friendRequests.clear();
                friendRequests.addAll(newRequests);
            }
            if (AppState.getInstance().getCurrentSection() == NavSection.FRIENDS) {
                refreshContent();
            }
        }));
        subscriptions.add(BackendProvider.backend().onChannelListUpdated((groupId, channels) -> {
            if (activeGroup != null && activeGroup.getId() == groupId) {
                activeGroup.setChannels(channels);
                renderGroupChannels(activeGroup);
            }
        }));
        subscriptions.add(BackendProvider.backend().onGroupMembershipChanged(() -> {
            loadMyGroups();
            loadConversations();
        }));
    }

    private void handleQuickAction() {
        ViewRouter router = ViewRouter.getMainRouter();
        if (router == null) {
            return;
        }
        NavSection section = AppState.getInstance().getCurrentSection();
        if (activeGroup != null) {
            if (isGroupOwner(activeGroup)) {
                router.push(Route.CREATE_ROOM, null);
            }
        } else if (section == NavSection.FRIENDS) {
            router.push(Route.ADD_FRIEND, null);
        } else if (section == NavSection.GROUPS) {
            router.push(Route.CREATE_GROUP, null);
        }
    }

    private boolean isGroupOwner(GroupDetail group) {
        if (group == null) {
            return false;
        }
        if ("OWNER".equalsIgnoreCase(group.getMembership())) {
            return true;
        }
        User me = AppState.getInstance().getCurrentUser();
        return me != null && group.getOwnerId() > 0 && group.getOwnerId() == me.getId();
    }

    private void renderFooter(User user) {
        boolean disconnected = AppState.getInstance().isDisconnected();
        footerStatus.setText(disconnected ? "● Disconnected" : "● Online");
        footerStatus.setStyle(disconnected ? "-fx-text-fill: -zc-danger;" : "-fx-text-fill: -zc-success;");
        if (user != null) {
            footerUsername.setText(user.getDisplayName() != null ? user.getDisplayName() : user.getUsername());
            footerAvatar.setUser(user.getId(), user.getDisplayName(), user.getAvatarPath());
        }
    }

    public void setGroupChannelsVariant(GroupDetail group) {
        this.activeGroup = group;
        updateVariant(NavSection.GROUPS);
    }

    private void updateVariant(NavSection section) {
        if (section == null) {
            return;
        }
        boolean groupChannels = activeGroup != null;
        boolean friendsSection = (section == NavSection.FRIENDS);
        boolean profile = (section == NavSection.SETTINGS);
        boolean chats = (section == NavSection.CHATS && !groupChannels);
        boolean groups = (section == NavSection.GROUPS && !groupChannels);

        sidebarTitle.setText(groupChannels ? activeGroup.getName() + " ▾" : section.label);
        boolean showQuickBtn = !profile && (!groupChannels || isGroupOwner(activeGroup));
        quickActionBtn.setVisible(showQuickBtn);
        quickActionBtn.setManaged(showQuickBtn);
        sidebarSearch.setVisible(!profile && !groupChannels);
        sidebarSearch.setManaged(!profile && !groupChannels);
        filterChipsBox.setVisible(chats || friendsSection);
        filterChipsBox.setManaged(chats || friendsSection);

        if (friendsSection) {
            filterAll.setText("All");
            filterUnread.setText("Online");
            filterGroups.setText("Pending");
            loadFriends();
        } else if (chats) {
            filterAll.setText("All");
            filterUnread.setText("Unread");
            filterGroups.setText("Groups");
        } else if (groups) {
            loadMyGroups();
        }
        refreshContent();
    }

    private void loadConversations() {
        BackendProvider.chat().loadConversations(items -> {
            conversations.clear();
            conversations.addAll(items);
            AppState.getInstance().getConversations().setAll(items);
            recomputeUnread();
            refreshContent();
        });
    }

    private void loadFriends() {
        BackendProvider.directory().listFriends(items -> {
            friends.clear();
            friends.addAll(items);
            refreshContent();
        });
        BackendProvider.directory().listFriendRequests(items -> {
            friendRequests.clear();
            friendRequests.addAll(items);
            refreshContent();
        });
    }

    private void loadMyGroups() {
        BackendProvider.directory().searchGroups("", false, groups -> {
            myGroups.clear();
            for (GroupSummary group : groups) {
                String m = group.getMembership();
                if ("OWNER".equalsIgnoreCase(m)
                        || "ADMIN".equalsIgnoreCase(m)
                        || "MEMBER".equalsIgnoreCase(m)) {
                    myGroups.add(group);
                }
            }
            refreshContent();
        });
    }

    private void recomputeUnread() {
        int total = 0;
        for (ConversationItem item : conversations) {
            total += item.getUnreadCount();
        }
        AppState.getInstance().setTotalUnread(total);
    }

    private void refreshContent() {
        NavSection section = AppState.getInstance().getCurrentSection();
        if (activeGroup != null) {
            renderGroupChannels(activeGroup);
        } else if (section == NavSection.FRIENDS) {
            renderFriends();
        } else if (section == NavSection.GROUPS) {
            renderGroups();
        } else if (section == NavSection.SETTINGS) {
            renderProfile();
        } else {
            renderChats();
        }
    }

    private void renderChats() {
        conversationList.getChildren().clear();
        String q = searchQuery();
        for (ConversationItem item : conversations) {
            if (filterUnread.isSelected() && item.getUnreadCount() <= 0) {
                continue;
            }
            if (filterGroups.isSelected() && !"GROUP".equalsIgnoreCase(item.getContextType())) {
                continue;
            }
            if (!q.isEmpty() && !contains(item.getTitle(), q)) {
                continue;
            }
            ConversationRow row = new ConversationRow();
            row.setConversation(item);
            row.setSelected(selectedRow != null && selectedRow.getConversation() == item);
            row.setOnClick(() -> openConversation(row, item));
            conversationList.getChildren().add(row);
        }
    }

    private void openConversation(ConversationRow row, ConversationItem item) {
        if (selectedRow != null) {
            selectedRow.setSelected(false);
        }
        selectedRow = row;
        row.setSelected(true);
        AppState.getInstance().setSelectedConversation(item);
        AppState.getInstance().setSelectedChannel(null);
        ViewRouter router = ViewRouter.getMainRouter();
        if ("DM".equalsIgnoreCase(item.getContextType())) {
            if (router != null) {
                router.navigate(Route.CHAT_DM, null);
            }
            return;
        }
        GroupDetail currentGroup = AppState.getInstance().getSelectedGroup();
        if (item.getGroupId() > 0 && (currentGroup == null || currentGroup.getId() != item.getGroupId())) {
            AppState.getInstance().setSelectedGroup(null);
            BackendProvider.directory().loadGroupDetail(item.getGroupId(), detail -> {
                if (detail != null) {
                    AppState.getInstance().setSelectedGroup(detail);
                }
                if (router != null) {
                    router.navigate(Route.CHAT_GROUP, null);
                }
            });
        } else if (router != null) {
            router.navigate(Route.CHAT_GROUP, null);
        }
    }

    private void renderFriends() {
        conversationList.getChildren().clear();
        String q = searchQuery();
        if (filterGroups.isSelected()) {
            for (FriendRequestItem request : friendRequests) {
                if (q.isEmpty() || contains(request.getDisplayName(), q)) {
                    conversationList.getChildren().add(createItemRow(request.getDisplayName(),
                            "Incoming request", false, null));
                }
            }
            return;
        }
        for (FriendItem friend : friends) {
            if (filterUnread.isSelected() && !friend.isOnline()) {
                continue;
            }
            if (!q.isEmpty() && !contains(friend.getDisplayName(), q)) {
                continue;
            }
            conversationList.getChildren().add(createItemRow(
                    friend.getDisplayName() != null ? friend.getDisplayName() : friend.getUsername(),
                    friend.isOnline() ? "Online" : "Offline",
                    friend.isOnline(),
                    () -> openDirectMessage(friend)));
        }
    }

    private void openDirectMessage(FriendItem friend) {
        ConversationItem item = new ConversationItem();
        item.setContextType("DM");
        item.setContextId(friend.getUserId());
        item.setTitle(friend.getDisplayName() != null ? friend.getDisplayName() : friend.getUsername());
        item.setAvatarPath(friend.getAvatarPath());
        item.setOnline(friend.isOnline());
        AppState.getInstance().setSelectedConversation(item);
        if (ViewRouter.getMainRouter() != null) {
            ViewRouter.getMainRouter().navigate(Route.CHAT_DM, null);
        }
    }

    private void renderGroups() {
        conversationList.getChildren().clear();
        addSectionHeader("MY GROUPS");
        String q = searchQuery();
        for (GroupSummary group : myGroups) {
            if (!q.isEmpty() && !contains(group.getName(), q)) {
                continue;
            }
            conversationList.getChildren().add(createItemRow(group.getName(),
                    group.getMemberCount() + " members", false, () -> openGroup(group.getId())));
        }
        addSectionHeader("EXPLORE");
        conversationList.getChildren().add(createMenuRow("search", "Discover Groups", () -> {
            if (ViewRouter.getMainRouter() != null) {
                ViewRouter.getMainRouter().navigate(Route.GROUPS_DISCOVER, null);
            }
        }));
    }

    private void openGroup(int groupId) {
        BackendProvider.directory().loadGroupDetail(groupId, detail -> {
            if (detail == null) {
                return;
            }
            AppState.getInstance().setSelectedGroup(detail);
            AppState.getInstance().setSelectedConversation(null);
            setGroupChannelsVariant(detail);
        });
    }

    private void renderGroupChannels(GroupDetail group) {
        conversationList.getChildren().clear();
        conversationList.getChildren().add(createMenuRow("arrow-left", "All Groups", () -> {
            activeGroup = null;
            AppState.getInstance().setSelectedGroup(null);
            updateVariant(NavSection.GROUPS);
        }));
        addSectionHeader("TEXT CHANNELS");
        for (ChannelItem channel : group.getChannels()) {
            if (!"TEXT".equalsIgnoreCase(channel.getKind())) {
                continue;
            }
            ChannelRow row = new ChannelRow();
            row.setChannel(channel, () -> openChannel(channel));
            conversationList.getChildren().add(row);
        }
        addSectionHeader("VOICE ROOMS");
        for (ChannelItem channel : group.getChannels()) {
            if (!"ROOM".equalsIgnoreCase(channel.getKind())) {
                continue;
            }
            RoomRow row = new RoomRow();
            row.setRoom(channel, () -> openRoom(channel));
            conversationList.getChildren().add(row);
        }
        addSectionHeader("COMMUNITY");
        if (isGroupOwner(group)) {
            conversationList.getChildren().add(createMenuRow("plus", "Create Channel / Room", () -> {
                if (ViewRouter.getMainRouter() != null) {
                    ViewRouter.getMainRouter().push(Route.CREATE_ROOM, null);
                }
            }));
        }
        conversationList.getChildren().add(createMenuRow("info", "Group Details", () -> {
            if (ViewRouter.getMainRouter() != null) {
                ViewRouter.getMainRouter().push(Route.GROUP_MANAGE, null);
            }
        }));
    }

    private void openChannel(ChannelItem channel) {
        AppState.getInstance().setSelectedChannel(channel);
        if (ViewRouter.getMainRouter() != null) {
            ViewRouter.getMainRouter().navigate(Route.CHAT_GROUP, null);
        }
    }

    private void openRoom(ChannelItem channel) {
        AppState.getInstance().setSelectedChannel(channel);
        if (ViewRouter.getMainRouter() != null) {
            ViewRouter.getMainRouter().navigate(Route.CHAT_ROOM, null);
        }
    }

    private void renderProfile() {
        conversationList.getChildren().clear();
        conversationList.getChildren().addAll(
                createMenuRow("user", "Profile", () -> openSettings("profile")),
                createMenuRow("shield", "Security", () -> openSettings("security")),
                createMenuRow("settings", "Preferences", () -> openSettings("preferences")),
                createMenuRow("log-out", "Sign out", AppBootstrap::signOut));
    }

    private void openSettings(String pane) {
        AppState.getInstance().setBannerMessage(null);
        if (ViewRouter.getMainRouter() != null) {
            ViewRouter.getMainRouter().navigate(Route.SETTINGS, null);
        }
        AppState.getInstance().setBannerMessage("settings:" + pane);
    }

    private void addSectionHeader(String title) {
        Label label = new Label(title);
        label.getStyleClass().add("t-label");
        label.setStyle("-fx-text-fill: -zc-ink-3; -fx-padding: 10px 16px 4px 16px;");
        conversationList.getChildren().add(label);
    }

    private Node createItemRow(String title, String subtitle, boolean online, Runnable onClick) {
        HBox box = new HBox(12);
        box.setAlignment(Pos.CENTER_LEFT);
        box.getStyleClass().add("conversation-row");
        box.setStyle("-fx-padding: 8px 16px;");

        AvatarView avatar = new AvatarView();
        avatar.setSize(AvatarView.Size.MD);
        avatar.setUser(title, null);
        avatar.setShowStatus(true);
        avatar.setOnline(online);

        Label titleLabel = new Label(title);
        titleLabel.setStyle("-fx-font-weight: 600; -fx-font-size: 14px; -fx-text-fill: -zc-ink;");
        Label subtitleLabel = new Label(subtitle);
        subtitleLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: -zc-ink-2;");

        box.getChildren().addAll(avatar, new VBox(2, titleLabel, subtitleLabel));
        if (onClick != null) {
            box.setOnMouseClicked(e -> onClick.run());
        }
        return box;
    }

    private Node createMenuRow(String iconName, String label, Runnable onClick) {
        HBox box = new HBox(12);
        box.setAlignment(Pos.CENTER_LEFT);
        box.getStyleClass().add("sidebar-menu-item");
        box.getChildren().addAll(Icon.of(iconName, 18.0, Color.web("#4B5563")), new Label(label));
        if (onClick != null) {
            box.setOnMouseClicked(e -> onClick.run());
        }
        return box;
    }

    private String searchQuery() {
        String text = sidebarSearch.getText();
        return text == null ? "" : text.trim().toLowerCase();
    }

    private boolean contains(String value, String query) {
        return value != null && value.toLowerCase().contains(query);
    }

    @Override
    public void onDispose() {
        AppState state = AppState.getInstance();
        if (userListener != null) {
            state.currentUserProperty().removeListener(userListener);
            userListener = null;
        }
        if (sectionListener != null) {
            state.currentSectionProperty().removeListener(sectionListener);
            sectionListener = null;
        }
        if (groupListener != null) {
            state.selectedGroupProperty().removeListener(groupListener);
            groupListener = null;
        }
        if (disconnectListener != null) {
            state.disconnectedProperty().removeListener(disconnectListener);
            disconnectListener = null;
        }
        for (EventSubscription subscription : subscriptions) {
            try {
                subscription.close();
            } catch (Exception e) {
                System.err.println("[Sidebar] Không huỷ được subscription: " + e.getMessage());
            }
        }
        subscriptions.clear();
    }
}
