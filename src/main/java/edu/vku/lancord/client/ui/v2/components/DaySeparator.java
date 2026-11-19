package edu.vku.lancord.client.ui.v2.components;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;

import java.io.IOException;

public class DaySeparator extends StackPane {
    @FXML private Label dateLabel;

    public DaySeparator() {
        this("");
    }

    public DaySeparator(String text) {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/edu/vku/lancord/client/ui/v2/components/day-separator.fxml"));
        loader.setRoot(this);
        loader.setController(this);
        try {
            loader.load();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load day-separator.fxml", e);
        }
        setText(text);
    }

    public void setText(String text) {
        dateLabel.setText(text != null ? text : "");
    }

    public String getText() {
        return dateLabel.getText();
    }

    public javafx.beans.property.StringProperty textProperty() {
        return dateLabel.textProperty();
    }
}
