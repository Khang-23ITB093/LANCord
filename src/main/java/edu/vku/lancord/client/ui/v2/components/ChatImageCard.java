package edu.vku.lancord.client.ui.v2.components;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import java.io.IOException;

public class ChatImageCard extends StackPane {
    @FXML private ImageView imageView;
    @FXML private VBox placeholderBox;
    @FXML private StackPane imageIconHost;
    @FXML private Label imageNameLabel;

    public ChatImageCard() {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/edu/vku/lancord/client/ui/v2/components/chat-image-card.fxml"));
        loader.setRoot(this);
        loader.setController(this);
        try {
            loader.load();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load chat-image-card.fxml", e);
        }
        imageIconHost.getChildren().setAll(Icon.of("image", 28.0, Color.web("#9AA0AA")));
    }

    public void setImage(String path, String name) {
        if (name != null) imageNameLabel.setText(name);
        if (path != null) {
            try {
                Image img = new Image(path, 220, 160, true, true);
                if (!img.isError()) {
                    imageView.setImage(img);
                    placeholderBox.setVisible(false);
                    return;
                }
            } catch (Exception ignored) {}
        }
        placeholderBox.setVisible(true);
    }
}
