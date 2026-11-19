package edu.vku.lancord.client.ui.v2.pages.groups;

import edu.vku.lancord.client.ui.v2.app.BackendProvider;
import edu.vku.lancord.client.ui.v2.components.AvatarView;
import edu.vku.lancord.client.ui.v2.components.Badge;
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
import edu.vku.lancord.client.ui.v2.router.Route;
import edu.vku.lancord.client.ui.v2.router.ViewRouter;
import edu.vku.lancord.client.ui.v2.state.AppState;
import edu.vku.lancord.common.model.ChannelItem;
import edu.vku.lancord.common.model.GroupDetail;
import edu.vku.lancord.common.model.JoinRequestItem;
import edu.vku.lancord.common.model.MemberItem;
import edu.vku.lancord.common.model.User;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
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
import java.util.List;
import java.util.ResourceBundle;

/**
 * Quản trị group: overview, thành viên (kick), yêu cầu vào group (duyệt/từ chối),
 * room (tạo), cài đặt (lưu thật lên server).
 */
public class GroupManageController implements Initializable, Disposable {

    @FXML private IconButton backBtn;
    @FXML private Label headerTitle;
    @FXML private Label headerSubtitle;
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
    @FXML private Button saveSettingsBtn;
    @FXML private Button deleteGroupBtn;

    private final List<MemberItem> members = new ArrayList<>();
    private final List<JoinRequestItem> requests = new ArrayList<>();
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
        tabsGroup.selectedToggleProperty().addListener((obs, oldVal, newVal) -> switchTab(newVal));
        memberSearch.textProperty().addListener((obs, oldVal, newVal) -> renderMembers());

        createRoomBtn.setOnAction(e -> {
            if (ViewRouter.getMainRouter() != null) {
                ViewRouter.getMainRouter().push(Route.CREATE_ROOM, null);
            }
        });

        saveSettingsBtn.setOnAction(e -> saveSettings());

        // Server chưa hỗ trợ xoá group — ẩn nút thay vì để bấm không có tác dụng.
        deleteGroupBtn.setVisible(false);
        deleteGroupBtn.setManaged(false);

        GroupDetail group = AppState.getInstance().getSelectedGroup();
        if (group == null) {
            headerTitle.setText("Group");
            return;
        }
        loadGroupData(group);
    }

    public void loadGroupData(GroupDetail group) {
        this.activeGroup = group;
        overviewName.setText(group.getName());
        headerTitle.setText(group.getName());
        headerSubtitle.setText(group.getDescription() == null ? "" : group.getDescription());
        overviewAvatar.setUser(group.getName(), group.getAvatarPath());
        overviewDesc.setText(group.getDescription() == null ? "No description yet." : group.getDescription());
        ownerName.setText(group.getOwnerName() == null ? "-" : group.getOwnerName());
        ownerAvatar.setUser(group.getOwnerName(), null);
        settingsNameField.setText(group.getName());
        settingsDescField.setText(group.getDescription());
        updatePolicyChip(group.getJoinPolicy());

        loadMembers();
        loadRequests();
        renderRooms();
    }

    private void updatePolicyChip(String policy) {
        overviewPolicyChip.setText(policy == null ? "OPEN" : policy);
    }

    private void loadMembers() {
        BackendProvider.directory().loadGroupMembers(activeGroup.getId(), list -> {
            members.clear();
            members.addAll(list);
            myRole = "MEMBER";
            User me = AppState.getInstance().getCurrentUser();
            int myId = me == null ? -1 : me.getId();
            for (MemberItem member : members) {
                if (member.getUserId() == myId && member.getRole() != null) {
                    myRole = member.getRole();
                }
            }
            updateCounts();
            renderMembers();
        });
    }

    private void loadRequests() {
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
            renderRooms();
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
            row.setMember(member, isSelf, canManage() && !isSelf,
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
            ToastLayer.show(Toast.Kind.SUCCESS, "Group", "Kicked " + member.getDisplayName());
            loadMembers();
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
            approve.setOnAction(e -> decide(request, true));

            Button decline = new Button("Decline");
            decline.getStyleClass().addAll("btn-outline", "btn-sm");
            decline.setOnAction(e -> decide(request, false));

            row.getChildren().addAll(avatar, info, spacer, approve, decline);
            requestsList.getChildren().add(row);
        }
    }

    private void decide(JoinRequestItem request, boolean approve) {
        BackendProvider.groupAdmin().decideJoinRequest(activeGroup.getId(), request.getUserId(), approve, ok -> {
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
            if (!"ROOM".equalsIgnoreCase(channel.getKind())) {
                continue;
            }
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

    private void saveSettings() {
        String name = settingsNameField.getText() == null ? "" : settingsNameField.getText().trim();
        String description = settingsDescField.getText() == null ? "" : settingsDescField.getText().trim();
        if (name.isEmpty()) {
            ToastLayer.show(Toast.Kind.ERROR, "Group", "Group name is required");
            return;
        }
        BackendProvider.groupAdmin().updateGroupSettings(activeGroup.getId(), name, description,
                activeGroup.getJoinPolicy(), true, detail -> {
                    if (detail != null) {
                        AppState.getInstance().setSelectedGroup(detail);
                        loadGroupData(detail);
                    }
                    ToastLayer.show(Toast.Kind.SUCCESS, "Settings saved", "Group details updated");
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
        // Không giữ subscription.
    }
}
