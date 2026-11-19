package edu.vku.lancord.client.ui.v2.components;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Window;

import java.util.Optional;

public class ConfirmDialog extends Dialog<Boolean> {
    public ConfirmDialog(Window owner, String title, String message, String confirmText, boolean danger) {
        initOwner(owner);
        initModality(Modality.APPLICATION_MODAL);
        setTitle(title);

        VBox content = new VBox(16);
        content.setPadding(new Insets(24));
        content.setPrefWidth(400);
        content.setStyle("-fx-background-color: -zc-canvas; -fx-background-radius: 12px;");

        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("t-title");

        Label msgLabel = new Label(message);
        msgLabel.getStyleClass().add("t-body");
        msgLabel.setWrapText(true);

        HBox actions = new HBox(12);
        actions.setAlignment(Pos.CENTER_RIGHT);

        Button cancelBtn = new Button("Cancel");
        cancelBtn.getStyleClass().add("btn-outline");
        cancelBtn.setOnAction(e -> setResult(false));

        Button confirmBtn = new Button(confirmText != null ? confirmText : "Confirm");
        confirmBtn.getStyleClass().add(danger ? "btn-danger" : "btn-primary");
        confirmBtn.setOnAction(e -> setResult(true));

        actions.getChildren().addAll(cancelBtn, confirmBtn);
        content.getChildren().addAll(titleLabel, msgLabel, actions);

        getDialogPane().setContent(content);
        getDialogPane().setStyle("-fx-background-color: transparent;");
    }

    public static Optional<Boolean> show(Window owner, String title, String message, String confirmText, boolean danger) {
        ConfirmDialog dialog = new ConfirmDialog(owner, title, message, confirmText, danger);
        return dialog.showAndWait();
    }
}
