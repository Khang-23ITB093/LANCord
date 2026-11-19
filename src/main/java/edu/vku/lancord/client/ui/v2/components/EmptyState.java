package edu.vku.lancord.client.ui.v2.components;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;

import java.io.IOException;

public class EmptyState extends VBox {
    @FXML private StackPane iconContainer;
    @FXML private Label titleLabel;
    @FXML private Label descLabel;

    public EmptyState() {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/edu/vku/lancord/client/ui/v2/components/empty-state.fxml"));
        loader.setRoot(this);
        loader.setController(this);
        try {
            loader.load();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load empty-state.fxml", e);
        }
    }

    public void setDetails(String iconName, String title, String description) {
        if (iconName != null) {
            SVGPath svg = Icon.of(iconName, 48.0, Color.web("#9AA0AA"));
            iconContainer.getChildren().setAll(svg);
        } else {
            iconContainer.getChildren().clear();
        }
        titleLabel.setText(title != null ? title : "");
        descLabel.setText(description != null ? description : "");
    }
}
