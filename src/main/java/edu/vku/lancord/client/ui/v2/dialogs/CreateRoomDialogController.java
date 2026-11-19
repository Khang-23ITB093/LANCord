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
import javafx.scene.control.TextField;

import java.net.URL;
import java.util.ResourceBundle;

/**
 * Tạo room (channel kind=ROOM) thật trên server, rồi tải lại group để sidebar thấy ngay.
 */
public class CreateRoomDialogController implements Initializable, Disposable {

    @FXML private IconButton backBtn;
    @FXML private TextField roomNameField;
    @FXML private Label nameError;
    @FXML private CheckBox privateCheck;
    @FXML private Button cancelBtn;
    @FXML private Button createBtn;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        backBtn.setIcon("chevron-left", 18.0);
        backBtn.setOnAction(e -> popBack());
        cancelBtn.setOnAction(e -> popBack());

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
            ToastLayer.show(Toast.Kind.ERROR, "Room", "Open a group first");
            return;
        }

        String name = roomNameField.getText() != null ? roomNameField.getText().trim() : "";
        if (name.isEmpty() || name.length() > 40) {
            nameError.setText("Room name must be 1–40 characters");
            nameError.setVisible(true);
            nameError.setManaged(true);
            roomNameField.requestFocus();
            return;
        }

        createBtn.setDisable(true);
        BackendProvider.groupAdmin().createChannel(group.getId(), name, "ROOM",
                privateCheck.isSelected(), "Voice and video", channel -> {
                    createBtn.setDisable(false);
                    if (channel == null) {
                        ToastLayer.show(Toast.Kind.ERROR, "Room", "Server did not return the new room");
                        return;
                    }
                    ToastLayer.show(Toast.Kind.SUCCESS, "Room created", name + " is ready");
                    reloadGroup(group.getId());
                    popBack();
                });
    }

    private void reloadGroup(int groupId) {
        BackendProvider.directory().loadGroupDetail(groupId, detail -> {
            if (detail != null) {
                AppState.getInstance().setSelectedGroup(detail);
                if (ViewRouter.getMainRouter() != null) {
                    // Đang ở dialog room → pop để về group manage; sidebar sẽ refresh khi mở lại.
                    ViewRouter.getMainRouter().pop();
                }
            }
        });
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
