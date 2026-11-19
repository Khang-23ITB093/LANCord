package edu.vku.lancord.client.ui.v2.components;

import javafx.beans.property.StringProperty;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;

import java.io.IOException;
import java.util.function.Consumer;

public class SearchField extends HBox {
    @FXML private StackPane searchIconContainer;
    @FXML private TextField textField;
    @FXML private Button clearButton;

    private Consumer<String> submitConsumer;

    public SearchField() {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/edu/vku/lancord/client/ui/v2/components/search-field.fxml"));
        loader.setRoot(this);
        loader.setController(this);
        try {
            loader.load();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load search-field.fxml", e);
        }

        searchIconContainer.getChildren().setAll(Icon.of("search", 16.0, Color.web("#9AA0AA")));
        clearButton.setGraphic(Icon.of("close", 14.0, Color.web("#9AA0AA")));
        clearButton.setOnAction(e -> {
            textField.clear();
            textField.requestFocus();
        });

        textField.textProperty().addListener((obs, oldVal, newVal) -> {
            clearButton.setVisible(newVal != null && !newVal.isEmpty());
        });

        textField.setOnAction(e -> {
            if (submitConsumer != null) {
                submitConsumer.accept(textField.getText());
            }
        });
    }

    public StringProperty textProperty() {
        return textField.textProperty();
    }

    public String getText() {
        return textField.getText();
    }

    public void setText(String text) {
        textField.setText(text);
    }

    public void setPrompt(String prompt) {
        textField.setPromptText(prompt);
    }

    public String getPromptText() {
        return textField.getPromptText();
    }

    public void setPromptText(String prompt) {
        textField.setPromptText(prompt);
    }

    public StringProperty promptTextProperty() {
        return textField.promptTextProperty();
    }

    public void onSubmit(Consumer<String> consumer) {
        this.submitConsumer = consumer;
    }
}
