package edu.vku.lancord.client.ui.v2.dialogs;

import edu.vku.lancord.client.ui.v2.app.BackendProvider;
import edu.vku.lancord.client.ui.v2.components.AvatarView;
import edu.vku.lancord.client.ui.v2.components.IconButton;
import edu.vku.lancord.client.ui.v2.components.Toast;
import edu.vku.lancord.client.ui.v2.components.ToastLayer;
import edu.vku.lancord.client.ui.v2.router.Disposable;
import edu.vku.lancord.client.ui.v2.router.Route;
import edu.vku.lancord.client.ui.v2.router.ViewRouter;
import edu.vku.lancord.client.ui.v2.state.AppState;
import edu.vku.lancord.common.model.FriendItem;
import edu.vku.lancord.common.model.GroupDetail;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;

/**
 * Tạo group thật trên server: gửi tên/mô tả/policy, sau đó mời bạn bè đã tick.
 */
public class CreateGroupDialogController implements Initializable, Disposable {

    @FXML private IconButton backBtn;
    @FXML private AvatarView avatarPreview;
    @FXML private Button uploadAvatarBtn;
    @FXML private TextField nameField;
    @FXML private Label nameError;
    @FXML private TextArea descField;
    @FXML private Label charCountLabel;
    @FXML private RadioButton policyOpen;
    @FXML private RadioButton policyApproval;
    @FXML private RadioButton policyInvite;
    @FXML private CheckBox listInDiscoverCheck;
    @FXML private VBox inviteBox;
    @FXML private Button cancelBtn;
    @FXML private Button createBtn;

    private final List<CheckBox> inviteChecks = new ArrayList<>();
    private final List<FriendItem> inviteFriends = new ArrayList<>();

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        backBtn.setIcon("chevron-left", 18.0);
        backBtn.setOnAction(e -> popBack());
        cancelBtn.setOnAction(e -> popBack());

        avatarPreview.setSize(AvatarView.Size.XL);
        avatarPreview.setUser("Group", null);

        nameField.textProperty().addListener((obs, oldVal, newVal) -> {
            String name = newVal != null ? newVal.trim() : "";
            avatarPreview.setUser(name.isEmpty() ? "Group" : name, null);
            if (!name.isEmpty()) {
                nameError.setVisible(false);
                nameError.setManaged(false);
            }
        });

        descField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null && newVal.length() > 200) {
                descField.setText(newVal.substring(0, 200));
            }
            int length = descField.getText() != null ? descField.getText().length() : 0;
            charCountLabel.setText(length + " / 200");
        });

        uploadAvatarBtn.setOnAction(e ->
                ToastLayer.show(Toast.Kind.INFO, "Group avatar", "Chọn ảnh cho group sẽ bật cùng file service."));

        loadFriends();
        createBtn.setOnAction(e -> handleCreate());
    }

    private void loadFriends() {
        inviteBox.getChildren().clear();
        inviteChecks.clear();
        inviteFriends.clear();

        BackendProvider.directory().listFriends(friends -> {
            inviteFriends.addAll(friends);
            for (FriendItem friend : friends) {
                CheckBox box = new CheckBox(friend.getDisplayName() + " (@" + friend.getUsername() + ")");
                box.setStyle("-fx-font-size: 13px;");
                box.setUserData(friend);
                inviteChecks.add(box);
                inviteBox.getChildren().add(box);
            }
            if (friends.isEmpty()) {
                Label hint = new Label("No friends yet — you can invite later.");
                hint.setStyle("-fx-font-size: 12px; -fx-text-fill: -zc-ink-2;");
                inviteBox.getChildren().add(hint);
            }
        });
    }

    private void handleCreate() {
        String name = nameField.getText() != null ? nameField.getText().trim() : "";
        if (name.isEmpty() || name.length() > 100) {
            nameError.setText("Group name must be 1–100 characters");
            nameError.setVisible(true);
            nameError.setManaged(true);
            nameField.requestFocus();
            return;
        }

        String policy = "OPEN";
        if (policyApproval.isSelected()) {
            policy = "APPROVAL";
        } else if (policyInvite.isSelected()) {
            policy = "INVITE_ONLY";
        }

        String description = descField.getText() != null ? descField.getText().trim() : "";
        boolean isPublic = listInDiscoverCheck.isSelected();

        createBtn.setDisable(true);
        BackendProvider.groupAdmin().createGroup(name, description, policy, isPublic, detail -> {
            createBtn.setDisable(false);
            if (detail == null) {
                ToastLayer.show(Toast.Kind.ERROR, "Create group", "Server did not return the new group");
                return;
            }
            inviteSelected(detail);
            AppState.getInstance().setCurrentSection(edu.vku.lancord.client.ui.v2.state.NavSection.GROUPS);
            AppState.getInstance().setSelectedGroup(detail);
            AppState.getInstance().setSelectedConversation(null);
            ToastLayer.show(Toast.Kind.SUCCESS, "Group created", name + " is ready");
            if (ViewRouter.getMainRouter() != null) {
                ViewRouter.getMainRouter().navigate(Route.GROUP_MANAGE, null);
            }
        });
    }

    private void inviteSelected(GroupDetail group) {
        for (CheckBox box : inviteChecks) {
            if (box.isSelected() && box.getUserData() instanceof FriendItem friend) {
                BackendProvider.groupAdmin().inviteToGroup(group.getId(), friend.getUserId(), ok -> { });
            }
        }
    }

    private void popBack() {
        if (ViewRouter.getMainRouter() != null) {
            ViewRouter.getMainRouter().pop();
        }
    }

    @Override
    public void onDispose() {
        // Không giữ subscription.
    }
}
