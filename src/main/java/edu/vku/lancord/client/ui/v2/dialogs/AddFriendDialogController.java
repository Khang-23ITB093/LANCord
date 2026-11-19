package edu.vku.lancord.client.ui.v2.dialogs;

import edu.vku.lancord.client.ui.v2.app.BackendProvider;
import edu.vku.lancord.client.ui.v2.components.AvatarView;
import edu.vku.lancord.client.ui.v2.components.EmptyState;
import edu.vku.lancord.client.ui.v2.components.IconButton;
import edu.vku.lancord.client.ui.v2.components.SearchField;
import edu.vku.lancord.client.ui.v2.components.Toast;
import edu.vku.lancord.client.ui.v2.components.ToastLayer;
import edu.vku.lancord.client.ui.v2.router.Disposable;
import edu.vku.lancord.client.ui.v2.router.ViewRouter;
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
 * Tìm người trên server rồi gửi lời mời kết bạn.
 */
public class AddFriendDialogController implements Initializable, Disposable {

    @FXML private IconButton backBtn;
    @FXML private SearchField searchField;
    @FXML private Button searchBtn;
    @FXML private VBox resultList;
    @FXML private EmptyState emptyState;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        backBtn.setIcon("chevron-left", 18.0);
        backBtn.setOnAction(e -> popBack());

        searchBtn.setOnAction(e -> search());
        searchField.onSubmit(query -> search());

        emptyState.setDetails("users", "Find teammates", "Type a username to send a friend request.");
        search();
    }

    private void search() {
        String query = searchField.getText() == null ? "" : searchField.getText().trim();
        resultList.getChildren().clear();
        if (query.isEmpty()) {
            emptyState.setVisible(true);
            emptyState.setManaged(true);
            return;
        }

        BackendProvider.directory().searchUsers(query, users -> {
            resultList.getChildren().clear();
            boolean empty = users.isEmpty();
            emptyState.setVisible(empty);
            emptyState.setManaged(empty);
            if (empty) {
                emptyState.setDetails("search", "No user found", "No account matches \"" + query + "\"");
                return;
            }
            for (User user : users) {
                resultList.getChildren().add(createRow(user));
            }
        });
    }

    private HBox createRow(User user) {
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

        Button add = new Button("Add friend");
        add.getStyleClass().add("btn-primary");
        add.setStyle("-fx-font-size: 12px; -fx-font-weight: 600; -fx-min-width: 96px;");
        add.setOnAction(e -> {
            add.setDisable(true);
            BackendProvider.directory().sendFriendRequest(user.getId(), ok -> {
                add.setText("Requested");
                add.getStyleClass().setAll("btn-secondary");
                ToastLayer.show(Toast.Kind.SUCCESS, "Friend request", "Sent to @" + user.getUsername());
            }, err -> {
                add.setDisable(false);
                ToastLayer.show(Toast.Kind.ERROR, "Friend request", err);
            });
        });

        row.getChildren().addAll(avatar, text, add);
        return row;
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
