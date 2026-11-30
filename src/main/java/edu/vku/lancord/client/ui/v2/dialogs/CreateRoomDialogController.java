package edu.vku.lancord.client.ui.v2.dialogs;

import edu.vku.lancord.client.ui.v2.app.BackendProvider;
import edu.vku.lancord.client.ui.v2.components.IconButton;
import edu.vku.lancord.client.ui.v2.components.Toast;
import edu.vku.lancord.client.ui.v2.components.ToastLayer;
import edu.vku.lancord.client.ui.v2.router.Disposable;
import edu.vku.lancord.client.ui.v2.router.ViewRouter;
import edu.vku.lancord.client.ui.v2.state.AppState;
import edu.vku.lancord.common.model.GroupDetail;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;

import java.net.URL;
import java.util.ResourceBundle;

/**
 * Tạo kênh chat (TEXT) hoặc phòng họp thoại/video (ROOM) thật trên server,
 * đồng bộ danh sách kênh ngay về Group và Sidebar.
 */
public class CreateRoomDialogController implements Initializable, Disposable {

    @FXML private IconButton backBtn;
    @FXML private ToggleGroup kindGroup;
    @FXML private RadioButton kindRoomRadio;
    @FXML private RadioButton kindTextRadio;
    @FXML private TextField roomNameField;
    @FXML private Label nameError;
    @FXML private CheckBox privateCheck;
    @FXML private Label hintLabel;
    @FXML private Button cancelBtn;
    @FXML private Button createBtn;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        backBtn.setIcon("chevron-left", 18.0);
        backBtn.setOnAction(e -> popBack());
        cancelBtn.setOnAction(e -> popBack());

        kindGroup.selectedToggleProperty().addListener((obs, ov, nv) -> {
            boolean isRoom = kindRoomRadio.isSelected();
            hintLabel.setText(isRoom
                    ? "ⓘ Each voice/video room has its own dynamic UDP multicast channel across the LAN."
                    : "ⓘ Text channels support realtime chat, files, images, audio, and video messages.");
            createBtn.setText(isRoom ? "Create room" : "Create channel");
        });

        roomNameField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null && !newVal.trim().isEmpty()) {
                nameError.setVisible(false);
                nameError.setManaged(false);
            }
        });
        createBtn.setOnAction(e -> handleCreate());
    }

    private void handleCreate() {
        GroupDetail group = AppState.getInstance().getSelectedGroup();
        if (group == null) {
            ToastLayer.show(Toast.Kind.ERROR, "Channel", "Open a group first");
            return;
        }
        if (!"OWNER".equalsIgnoreCase(group.getMembership())) {
            ToastLayer.show(Toast.Kind.ERROR, "Channel", "Only group owner can create channels or rooms");
            return;
        }

        String name = roomNameField.getText() != null ? roomNameField.getText().trim() : "";
        if (name.isEmpty() || name.length() > 40) {
            nameError.setText("Name must be 1–40 characters");
            nameError.setVisible(true);
            nameError.setManaged(true);
            roomNameField.requestFocus();
            return;
        }

        String kind = kindTextRadio.isSelected() ? "TEXT" : "ROOM";
        String topic = "ROOM".equals(kind) ? "Voice and video" : "Group discussion";

        createBtn.setDisable(true);
        BackendProvider.groupAdmin().createChannel(group.getId(), name, kind,
                privateCheck.isSelected(), topic, channel -> {
                    createBtn.setDisable(false);
                    if (channel == null) {
                        ToastLayer.show(Toast.Kind.ERROR, "Channel", "Server did not return the new channel");
                        return;
                    }
                    ToastLayer.show(Toast.Kind.SUCCESS, "ROOM".equals(kind) ? "Room created" : "Channel created",
                            name + " is ready");
                    reloadGroupAndPop(group.getId());
                });
    }

    private void reloadGroupAndPop(int groupId) {
        BackendProvider.directory().loadGroupDetail(groupId, detail -> {
            if (detail != null) {
                AppState.getInstance().setSelectedGroup(detail);
            }
            popBack();
        });
    }

    private void popBack() {
        if (ViewRouter.getMainRouter() != null) {
            ViewRouter.getMainRouter().pop();
        }
    }

    @Override
    public void onDispose() {
    }
}
