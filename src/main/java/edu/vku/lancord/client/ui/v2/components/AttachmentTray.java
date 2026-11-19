package edu.vku.lancord.client.ui.v2.components;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import java.io.IOException;
import java.util.function.Consumer;

public class AttachmentTray extends HBox {
    @FXML private VBox fileTile;
    @FXML private StackPane fileIconHost;
    @FXML private VBox imageTile;
    @FXML private StackPane imageIconHost;
    @FXML private VBox cameraTile;
    @FXML private StackPane cameraIconHost;

    private Consumer<String> onActionCallback;

    public AttachmentTray() {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/edu/vku/lancord/client/ui/v2/components/attachment-tray.fxml"));
        loader.setRoot(this);
        loader.setController(this);
        try {
            loader.load();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load attachment-tray.fxml", e);
        }

        fileIconHost.getChildren().setAll(Icon.of("file", 22.0, Color.web("#0068FF")));
        imageIconHost.getChildren().setAll(Icon.of("image", 22.0, Color.web("#18A957")));
        cameraIconHost.getChildren().setAll(Icon.of("camera", 22.0, Color.web("#F5325B")));

        fileTile.setOnMouseClicked(e -> trigger("file"));
        imageTile.setOnMouseClicked(e -> trigger("image"));
        cameraTile.setOnMouseClicked(e -> trigger("camera"));
    }

    public void setOnAction(Consumer<String> callback) {
        this.onActionCallback = callback;
    }

    private void trigger(String action) {
        if (onActionCallback != null) {
            onActionCallback.accept(action);
        } else {
            ToastLayer.show(Toast.Kind.INFO, "Attach", "Attachment option: " + action);
        }
    }
}
