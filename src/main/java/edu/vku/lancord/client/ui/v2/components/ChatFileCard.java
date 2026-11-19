package edu.vku.lancord.client.ui.v2.components;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;

import java.io.IOException;

public class ChatFileCard extends HBox {
    @FXML private StackPane fileIconHost;
    @FXML private Label fileNameLabel;
    @FXML private Label fileSizeLabel;
    @FXML private Button downloadBtn;

    public ChatFileCard() {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/edu/vku/lancord/client/ui/v2/components/chat-file-card.fxml"));
        loader.setRoot(this);
        loader.setController(this);
        try {
            loader.load();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load chat-file-card.fxml", e);
        }
        fileIconHost.getChildren().setAll(Icon.of("file", 20.0, Color.web("#0068FF")));
    }

    public void setFileInfo(String name, String sizeStr, Runnable onDownload) {
        fileNameLabel.setText(name != null ? name : "File");
        fileSizeLabel.setText(sizeStr != null ? sizeStr : "");
        if (onDownload != null) {
            downloadBtn.setOnAction(e -> onDownload.run());
        } else {
            downloadBtn.setOnAction(e -> ToastLayer.show(Toast.Kind.INFO, "Download", "Downloading " + name + "..."));
        }
    }
}
