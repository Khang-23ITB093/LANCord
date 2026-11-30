package edu.vku.lancord.client.ui.v2.pages.groups;

import edu.vku.lancord.client.ui.v2.api.EventSubscription;
import edu.vku.lancord.client.ui.v2.app.BackendProvider;
import edu.vku.lancord.client.ui.v2.components.AvatarView;
import edu.vku.lancord.client.ui.v2.components.Badge;
import edu.vku.lancord.client.ui.v2.components.ChannelRow;
import edu.vku.lancord.client.ui.v2.components.Chip;
import edu.vku.lancord.client.ui.v2.components.ConfirmDialog;
import edu.vku.lancord.client.ui.v2.components.EmptyState;
import edu.vku.lancord.client.ui.v2.components.IconButton;
import edu.vku.lancord.client.ui.v2.components.MemberRow;
import edu.vku.lancord.client.ui.v2.components.RoomRow;
import edu.vku.lancord.client.ui.v2.components.SearchField;
import edu.vku.lancord.client.ui.v2.components.Toast;
import edu.vku.lancord.client.ui.v2.components.ToastLayer;
import edu.vku.lancord.client.ui.v2.router.Disposable;
import edu.vku.lancord.client.ui.v2.router.Resumable;
import edu.vku.lancord.client.ui.v2.router.Route;
import edu.vku.lancord.client.ui.v2.router.ViewRouter;
import edu.vku.lancord.client.ui.v2.state.AppState;
import edu.vku.lancord.common.model.ChannelItem;
import edu.vku.lancord.common.model.FriendItem;
import edu.vku.lancord.common.model.GroupDetail;
import edu.vku.lancord.common.model.JoinRequestItem;
import edu.vku.lancord.common.model.MemberItem;
import edu.vku.lancord.common.model.User;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.Toggle;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.ResourceBundle;
import java.util.Set;

/**
 * Quản trị group: overview, thành viên (mời/kick/rời nhóm), yêu cầu vào group (duyệt/từ chối),
 * channels & rooms (tạo mới + tham gia), cài đặt (lưu tên/mô tả/policy/public lên server).
 */
public class GroupManageController implements Initializable, Disposable, Resumable {

    @FXML private IconButton backBtn;
    @FXML private Label headerTitle;
    @FXML private Label headerSubtitle;
    @FXML private Button inviteBtn;
    @FXML private Button leaveGroupBtn;
    @FXML private Button openChatBtn;

    @FXML private ToggleGroup tabsGroup;
    @FXML private ToggleButton tabOverview;
    @FXML private ToggleButton tabMembers;
    @FXML private ToggleButton tabRequests;
    @FXML private ToggleButton tabRooms;
    @FXML private ToggleButton tabSettings;
    @FXML private Badge requestsBadge;

    @FXML private VBox paneOverview;
    @FXML private VBox paneMembers;
    @FXML private VBox paneRequests;
    @FXML private VBox paneRooms;
    @FXML private VBox paneSettings;

    @FXML private AvatarView overviewAvatar;
    @FXML private AvatarView ownerAvatar;
    @FXML private Label overviewName;
    @FXML private Label overviewStats;
    @FXML private Label overviewDesc;
    @FXML private Label ownerName;
    @FXML private Chip overviewPolicyChip;

    @FXML private SearchField memberSearch;
    @FXML private Label memberCountHeader;
    @FXML private VBox membersList;

    @FXML private Label requestsHeader;
    @FXML private VBox requestsList;
    @FXML private EmptyState requestsEmptyState;

    @FXML private Button createRoomBtn;
    @FXML private VBox roomsList;

    @FXML private TextField settingsNameField;
    @FXML private TextArea settingsDescField;
    @FXML private ToggleGroup settingsPolicyGroup;
    @FXML private RadioButton settingsPolicyOpen;
    @FXML private RadioButton settingsPolicyApproval;
    @FXML private RadioButton settingsPolicyInvite;
    @FXML private CheckBox settingsDiscoverCheck;
    @FXML private Button saveSettingsBtn;
    @FXML private Button deleteGroupBtn;

    private final List<MemberItem> members = new ArrayList<>();
    private final List<JoinRequestItem> requests = new ArrayList<>();
    private EventSubscription channelListSub;
    private EventSubscription joinRequestsSub;
    private EventSubscription membershipSub;
    private GroupDetail activeGroup;
    private String myRole = "MEMBER";

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        backBtn.setIcon("chevron-left", 18.0);
        backBtn.setOnAction(e -> {
            if (ViewRouter.getMainRouter() != null) {
                ViewRouter.getMainRouter().pop();
            }
        });

        overviewAvatar.setSize(AvatarView.Size.XL);
        ownerAvatar.setSize(AvatarView.Size.SM);

        openChatBtn.setOnAction(e -> openFirstTextChannel());
        inviteBtn.setOnAction(e -> handleInviteFriend());
        leaveGroupBtn.setOnAction(e -> handleLeaveGroup());
        tabsGroup.selectedToggleProperty().addListener((obs, oldVal, newVal) -> switchTab(newVal));
        memberSearch.textProperty().addListener((obs, oldVal, newVal) -> renderMembers());

        createRoomBtn.setOnAction(e -> {
            if (ViewRouter.getMainRouter() != null) {
                ViewRouter.getMainRouter().push(Route.CREATE_ROOM, null);
            }
        });

        saveSettingsBtn.setOnAction(e -> saveSettings());

        deleteGroupBtn.setVisible(false);
        deleteGroupBtn.setManaged(false);

        subscribeGroupEvents();

        GroupDetail group = AppState.getInstance().getSelectedGroup();
        if (group == null) {
            headerTitle.setText("Group");
            return;
        }
        loadGroupData(group);
    }

    private void subscribeGroupEvents() {
        if (channelListSub == null) {
            channelListSub = BackendProvider.backend().onChannelListUpdated((groupId, channels) -> {
                if (activeGroup != null && activeGroup.getId() == groupId) {
                    activeGroup.setChannels(channels);
                    updateCounts();
                    renderRooms();
                }
            });
        }
        if (joinRequestsSub == null) {
            joinRequestsSub = BackendProvider.backend().onJoinRequestsUpdated((groupId, list) -> {
                if (activeGroup != null && activeGroup.getId() == groupId && canManage()) {
                    requests.clear();
                    if (list != null) {
                        requests.addAll(list);
                    }
                    updateCounts();
                    renderRequests();
                }
            });
        }
        if (membershipSub == null) {
            membershipSub = BackendProvider.backend().onGroupMembershipChanged(() -> {
                if (activeGroup == null) {
                    return;
                }
                int gid = activeGroup.getId();
                BackendProvider.directory().loadGroupDetail(gid, detail -> {
                    if (detail == null || !isActiveRole(detail.getMembership())) {
                        AppState.getInstance().setSelectedGroup(null);
                        AppState.getInstance().setSelectedChannel(null);
                        if (ViewRouter.getMainRouter() != null) {
                            ViewRouter.getMainRouter().navigate(Route.GROUPS_DISCOVER, null);
                        }
                        return;
                    }
                    loadGroupData(detail);
                });
            });
        }
    }

    @Override
    public void onResume() {
        subscribeGroupEvents();
        if (activeGroup != null) {
            loadGroupData(activeGroup);
        }
    }

    private static boolean isActiveRole(String role) {
        return "OWNER".equalsIgnoreCase(role)
                || "ADMIN".equalsIgnoreCase(role)
                || "MEMBER".equalsIgnoreCase(role);
    }

    public void loadGroupData(GroupDetail group) {
        this.activeGroup = group;
        overviewName.setText(group.getName());
        headerTitle.setText(group.getName());
        headerSubtitle.setText(group.getDescription() == null ? "" : group.getDescription());
        overviewAvatar.setUser(group.getName(), group.getAvatarPath());
        overviewDesc.setText(group.getDescription() == null || group.getDescription().isBlank()
                ? "No description yet." : group.getDescription());
        String ownerLabel = group.getOwnerName() == null ? "-" : group.getOwnerName();
        ownerName.setText(ownerLabel);
        edu.vku.lancord.client.ui.v2.app.AvatarRegistry.updateUser(
                group.getOwnerId(), ownerLabel, group.getOwnerAvatarPath());
        ownerAvatar.setUser(group.getOwnerId(), ownerLabel, group.getOwnerAvatarPath());
        settingsNameField.setText(group.getName());
        settingsDescField.setText(group.getDescription());

        String policy = group.getJoinPolicy() == null ? "OPEN" : group.getJoinPolicy().toUpperCase();
        if ("APPROVAL".equals(policy)) {
            settingsPolicyApproval.setSelected(true);
        } else if ("INVITE_ONLY".equals(policy)) {
            settingsPolicyInvite.setSelected(true);
        } else {
            settingsPolicyOpen.setSelected(true);
        }
        settingsDiscoverCheck.setSelected(group.isPublic());

        updatePolicyChip(policy);
        if (group.getMembership() != null && isActiveRole(group.getMembership())) {
            this.myRole = group.getMembership().toUpperCase();
        } else {
            this.myRole = "MEMBER";
        }
        applyPermissions();
        loadMembers();
        if (canManage()) {
            loadRequests();
        } else {
            requests.clear();
            updateCounts();
        }
        renderRooms();
    }

    private void updatePolicyChip(String policy) {
        overviewPolicyChip.setText(policy == null ? "OPEN" : policy);
    }

    private void loadMembers() {
        BackendProvider.directory().loadGroupMembers(activeGroup.getId(), list -> {
            members.clear();
            if (list != null) {
                members.addAll(list);
            }
            String detectedRole = null;
            User me = AppState.getInstance().getCurrentUser();
            int myId = me == null ? -1 : me.getId();
            for (MemberItem member : members) {
                if (member.getUserId() == myId && member.getRole() != null) {
                    detectedRole = member.getRole();
                    break;
                }
            }
            if (detectedRole == null && !members.isEmpty()) {
                AppState.getInstance().setSelectedGroup(null);
                AppState.getInstance().setSelectedChannel(null);
                if (ViewRouter.getMainRouter() != null) {
                    ViewRouter.getMainRouter().navigate(Route.GROUPS_DISCOVER, null);
                }
                return;
            }
            myRole = detectedRole != null ? detectedRole : myRole;
            applyPermissions();
            if (canManage() && requests.isEmpty()) {
                loadRequests();
            }
            updateCounts();
            renderMembers();
        });
    }

    private void applyPermissions() {
        boolean manager = canManage();
        boolean isOwner = "OWNER".equalsIgnoreCase(myRole);
        inviteBtn.setVisible(manager);
        inviteBtn.setManaged(manager);
        inviteBtn.setDisable(!manager);
        tabRequests.setVisible(manager);
        tabRequests.setManaged(manager);
        tabRequests.setDisable(!manager);
        if (!manager && tabRequests.isSelected()) {
            tabOverview.setSelected(true);
        }
        if (requestsBadge != null && requestsBadge.getParent() != null) {
            requestsBadge.setVisible(manager && requestsBadge.isVisible());
        }
        leaveGroupBtn.setVisible(!isOwner);
        leaveGroupBtn.setManaged(!isOwner);
        createRoomBtn.setVisible(isOwner);
        createRoomBtn.setManaged(isOwner);
        createRoomBtn.setDisable(!isOwner);
        saveSettingsBtn.setDisable(!manager);
        settingsNameField.setDisable(!manager);
        settingsDescField.setDisable(!manager);
        settingsPolicyOpen.setDisable(!manager);
        settingsPolicyApproval.setDisable(!manager);
        settingsPolicyInvite.setDisable(!manager);
        settingsDiscoverCheck.setDisable(!manager);
    }

    private void loadRequests() {
        if (!canManage() || activeGroup == null) {
            return;
        }
        BackendProvider.groupAdmin().listJoinRequests(activeGroup.getId(), list -> {
            requests.clear();
            if (list != null) {
                requests.addAll(list);
            }
            updateCounts();
            renderRequests();
        });
    }

    private boolean canManage() {
        return "OWNER".equalsIgnoreCase(myRole) || "ADMIN".equalsIgnoreCase(myRole);
    }

    private void switchTab(Toggle selected) {
        setPaneVisible(paneOverview, selected == tabOverview);
        setPaneVisible(paneMembers, selected == tabMembers);
        setPaneVisible(paneRequests, selected == tabRequests);
        setPaneVisible(paneRooms, selected == tabRooms);
        setPaneVisible(paneSettings, selected == tabSettings);
        if (selected == tabMembers) {
            loadMembers();
        } else if (selected == tabRequests) {
            loadRequests();
        } else if (selected == tabRooms) {
            BackendProvider.directory().loadGroupDetail(activeGroup.getId(), detail -> {
                if (detail != null) {
                    activeGroup = detail;
                    AppState.getInstance().setSelectedGroup(detail);
                    renderRooms();
                }
            });
        }
    }

    private void setPaneVisible(VBox pane, boolean visible) {
        pane.setVisible(visible);
        pane.setManaged(visible);
    }

    private void updateCounts() {
        overviewStats.setText(members.size() + " members · " + countRooms() + " rooms");
        memberCountHeader.setText(members.size() + " Members");
        requestsBadge.setCount(requests.size());
        requestsHeader.setText("Pending Join Requests (" + requests.size() + ")");
    }

    private int countRooms() {
        int rooms = 0;
        if (activeGroup.getChannels() != null) {
            for (ChannelItem channel : activeGroup.getChannels()) {
                if ("ROOM".equalsIgnoreCase(channel.getKind())) {
                    rooms++;
                }
            }
        }
        return rooms;
    }

    private void renderMembers() {
        membersList.getChildren().clear();
        String query = memberSearch.getText() == null ? "" : memberSearch.getText().trim().toLowerCase();
        User me = AppState.getInstance().getCurrentUser();
        int myId = me == null ? -1 : me.getId();

        for (MemberItem member : members) {
            boolean matches = query.isEmpty()
                    || contains(member.getDisplayName(), query)
                    || contains(member.getUsername(), query);
            if (!matches) {
                continue;
            }
            MemberRow row = new MemberRow();
            boolean isSelf = member.getUserId() == myId;
            boolean isOwner = "OWNER".equalsIgnoreCase(myRole);
            String mRole = member.getRole() == null ? "MEMBER" : member.getRole();
            boolean canKickThis = !isSelf && (isOwner
                    || (canManage() && !"OWNER".equalsIgnoreCase(mRole) && !"ADMIN".equalsIgnoreCase(mRole)));
            row.setMember(member, isSelf, canKickThis,
                    () -> kick(member),
                    this::renderMembers);
            membersList.getChildren().add(row);
        }
    }

    private void kick(MemberItem member) {
        boolean confirmed = ConfirmDialog.show(backBtn.getScene().getWindow(), "Kick member",
                "Remove " + member.getDisplayName() + " from this group?", "Kick", true).orElse(false);
        if (!confirmed) {
            return;
        }
        BackendProvider.groupAdmin().kickMember(activeGroup.getId(), member.getUserId(), ok -> {
            if (Boolean.TRUE.equals(ok)) {
                ToastLayer.show(Toast.Kind.SUCCESS, "Group", "Kicked " + member.getDisplayName());
                loadMembers();
            }
        });
    }

    private void handleInviteFriend() {
        if (activeGroup == null) {
            return;
        }
        BackendProvider.directory().listFriends(friends -> {
            Set<Integer> existingIds = new HashSet<>();
            for (MemberItem m : members) {
                existingIds.add(m.getUserId());
            }
            List<String> labels = new ArrayList<>();
            List<FriendItem> candidates = new ArrayList<>();
            for (FriendItem f : friends) {
                if (!existingIds.contains(f.getUserId())) {
                    String display = f.getDisplayName() != null ? f.getDisplayName() : f.getUsername();
                    labels.add(display + " (@" + f.getUsername() + ")");
                    candidates.add(f);
                }
            }
            if (candidates.isEmpty()) {
                ToastLayer.show(Toast.Kind.INFO, "Invite", "All your friends are already in this group");
                return;
            }
            ChoiceDialog<String> dialog = new ChoiceDialog<>(labels.get(0), labels);
            dialog.setTitle("Invite Friend");
            dialog.setHeaderText("Invite a friend to " + activeGroup.getName());
            dialog.setContentText("Friend:");
            if (backBtn.getScene() != null) {
                dialog.initOwner(backBtn.getScene().getWindow());
            }
            dialog.showAndWait().ifPresent(chosen -> {
                int idx = labels.indexOf(chosen);
                if (idx >= 0) {
                    FriendItem target = candidates.get(idx);
                    BackendProvider.groupAdmin().inviteToGroup(activeGroup.getId(), target.getUserId(), ok -> {
                        ToastLayer.show(Toast.Kind.SUCCESS, "Invited",
                                "Added " + target.getDisplayName() + " to " + activeGroup.getName());
                        loadMembers();
                    });
                }
            });
        });
    }

    private void handleLeaveGroup() {
        if (activeGroup == null) {
            return;
        }
        boolean confirmed = ConfirmDialog.show(backBtn.getScene().getWindow(), "Leave Group",
                "Leave " + activeGroup.getName() + "?", "Leave", true).orElse(false);
        if (!confirmed) {
            return;
        }
        BackendProvider.directory().leaveGroup(activeGroup.getId(), ok -> {
            int leftGroupId = activeGroup.getId();
            var selConv = AppState.getInstance().getSelectedConversation();
            if (selConv != null && "GROUP".equalsIgnoreCase(selConv.getContextType())
                    && selConv.getGroupId() == leftGroupId) {
                AppState.getInstance().setSelectedConversation(null);
            }
            AppState.getInstance().setSelectedGroup(null);
            AppState.getInstance().setSelectedChannel(null);
            ToastLayer.show(Toast.Kind.INFO, "Group", "You left " + activeGroup.getName());
            if (ViewRouter.getMainRouter() != null) {
                ViewRouter.getMainRouter().navigate(Route.GROUPS_DISCOVER, null);
            }
        });
    }

    private void renderRequests() {
        requestsList.getChildren().clear();
        boolean empty = requests.isEmpty();
        requestsEmptyState.setVisible(empty);
        requestsEmptyState.setManaged(empty);
        if (empty) {
            requestsEmptyState.setDetails("check", "No pending requests", "All join requests have been reviewed.");
            return;
        }

        for (JoinRequestItem request : requests) {
            HBox row = new HBox(12);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setStyle("-fx-padding: 12 16; -fx-background-color: -zc-canvas; -fx-border-color: -zc-divider; -fx-border-width: 0 0 1 0;");

            AvatarView avatar = new AvatarView();
            avatar.setSize(AvatarView.Size.MD);
            avatar.setUser(request.getDisplayName(), request.getAvatarPath());

            VBox info = new VBox(2);
            Label name = new Label(request.getDisplayName());
            name.setStyle("-fx-font-weight: 600; -fx-font-size: 14px;");
            Label handle = new Label("@" + request.getUsername() + " · wants to join");
            handle.setStyle("-fx-text-fill: -zc-ink-4; -fx-font-size: 12px;");
            info.getChildren().addAll(name, handle);

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);

            Button approve = new Button("Approve");
            approve.getStyleClass().addAll("btn-primary", "btn-sm");
            Button decline = new Button("Decline");
            decline.getStyleClass().addAll("btn-outline", "btn-sm");
            approve.setOnAction(e -> {
                approve.setDisable(true);
                decline.setDisable(true);
                decide(request, true, approve, decline);
            });
            decline.setOnAction(e -> {
                approve.setDisable(true);
                decline.setDisable(true);
                decide(request, false, approve, decline);
            });

            row.getChildren().addAll(avatar, info, spacer, approve, decline);
            requestsList.getChildren().add(row);
        }
    }

    private void decide(JoinRequestItem request, boolean approve, Button approveBtn, Button declineBtn) {
        BackendProvider.groupAdmin().decideJoinRequest(activeGroup.getId(), request.getUserId(), approve, ok -> {
            if (!Boolean.TRUE.equals(ok)) {
                approveBtn.setDisable(false);
                declineBtn.setDisable(false);
                return;
            }
            requests.remove(request);
            ToastLayer.show(approve ? Toast.Kind.SUCCESS : Toast.Kind.INFO,
                    "Join request", (approve ? "Approved " : "Declined ") + request.getDisplayName());
            updateCounts();
            renderRequests();
            if (approve) {
                loadMembers();
            }
        });
    }

    private void renderRooms() {
        roomsList.getChildren().clear();
        if (activeGroup.getChannels() == null) {
            return;
        }
        for (ChannelItem channel : activeGroup.getChannels()) {
            if ("ROOM".equalsIgnoreCase(channel.getKind())) {
                RoomRow row = new RoomRow();
                row.setRoom(channel, () -> {
                    AppState.getInstance().setSelectedChannel(channel);
                    if (ViewRouter.getMainRouter() != null) {
                        ViewRouter.getMainRouter().navigate(Route.CHAT_ROOM, null);
                    }
                });
                roomsList.getChildren().add(row);
            }
        }
        for (ChannelItem channel : activeGroup.getChannels()) {
            if ("TEXT".equalsIgnoreCase(channel.getKind())) {
                ChannelRow row = new ChannelRow();
                row.setChannel(channel, () -> {
                    AppState.getInstance().setSelectedChannel(channel);
                    if (ViewRouter.getMainRouter() != null) {
                        ViewRouter.getMainRouter().navigate(Route.CHAT_GROUP, null);
                    }
                });
                roomsList.getChildren().add(row);
            }
        }
    }

    private void saveSettings() {
        String name = settingsNameField.getText() == null ? "" : settingsNameField.getText().trim();
        String description = settingsDescField.getText() == null ? "" : settingsDescField.getText().trim();
        if (name.isEmpty()) {
            ToastLayer.show(Toast.Kind.ERROR, "Group", "Group name is required");
            return;
        }
        String policy = "OPEN";
        if (settingsPolicyApproval.isSelected()) {
            policy = "APPROVAL";
        } else if (settingsPolicyInvite.isSelected()) {
            policy = "INVITE_ONLY";
        }
        boolean isPublic = settingsDiscoverCheck.isSelected();

        saveSettingsBtn.setDisable(true);
        BackendProvider.groupAdmin().updateGroupSettings(activeGroup.getId(), name, description,
                policy, isPublic, detail -> {
                    saveSettingsBtn.setDisable(!canManage());
                    if (detail != null) {
                        AppState.getInstance().setSelectedGroup(detail);
                        loadGroupData(detail);
                        ToastLayer.show(Toast.Kind.SUCCESS, "Settings saved", "Group details updated");
                    }
                });
    }

    private void openFirstTextChannel() {
        if (activeGroup.getChannels() == null) {
            return;
        }
        for (ChannelItem channel : activeGroup.getChannels()) {
            if ("TEXT".equalsIgnoreCase(channel.getKind())) {
                AppState.getInstance().setSelectedChannel(channel);
                if (ViewRouter.getMainRouter() != null) {
                    ViewRouter.getMainRouter().navigate(Route.CHAT_GROUP, null);
                }
                return;
            }
        }
    }

    private boolean contains(String value, String query) {
        return value != null && value.toLowerCase().contains(query);
    }

    public void selectOverviewTab() { tabOverview.setSelected(true); }
    public void selectMembersTab() { tabMembers.setSelected(true); }
    public void selectRequestsTab() { tabRequests.setSelected(true); }
    public void selectRoomsTab() { tabRooms.setSelected(true); }
    public void selectSettingsTab() { tabSettings.setSelected(true); }

    @Override
    public void onDispose() {
        if (channelListSub != null) {
            channelListSub.close();
            channelListSub = null;
        }
        if (joinRequestsSub != null) {
            joinRequestsSub.close();
            joinRequestsSub = null;
        }
        if (membershipSub != null) {
            membershipSub.close();
            membershipSub = null;
        }
    }
}
