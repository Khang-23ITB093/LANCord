package edu.vku.lancord.client.ui.v2.components;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.util.function.Consumer;

public class StickerPicker extends VBox {
    @FXML private FlowPane stickerGrid;

    private Consumer<String> onPickCallback;

    private static final String[][] STICKERS = {
        {"lancord:wave", "👋", "Wave"},
        {"lancord:party", "🎉", "Party"},
        {"lancord:love", "❤️", "Love"},
        {"lancord:fire", "🔥", "Fire"},
        {"lancord:rocket", "🚀", "Rocket"},
        {"lancord:sparkles", "✨", "Sparkles"},
        {"lancord:lol", "😂", "LOL"},
        {"lancord:thumbsup", "👍", "Thumbs Up"},
        {"lancord:cool", "😎", "Cool"},
        {"lancord:hundred", "💯", "100"},
        {"lancord:idea", "💡", "Idea"},
        {"lancord:coffee", "☕", "Coffee"}
    };

    public StickerPicker() {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/edu/vku/lancord/client/ui/v2/components/sticker-picker.fxml"));
        loader.setRoot(this);
        loader.setController(this);
        try {
            loader.load();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load sticker-picker.fxml", e);
        }
        buildStickers();
    }

    public void setOnPick(Consumer<String> callback) {
        this.onPickCallback = callback;
    }

    private void buildStickers() {
        stickerGrid.getChildren().clear();
        for (String[] st : STICKERS) {
            VBox card = new VBox(4);
            card.setAlignment(Pos.CENTER);
            card.setPrefSize(96, 80);
            card.setStyle("-fx-background-color: -zc-surface-1; -fx-background-radius: 10px; -fx-cursor: hand; -fx-padding: 8px;");
            Label iconLbl = new Label(st[1]);
            iconLbl.setStyle("-fx-font-size: 32px;");
            Label nameLbl = new Label(st[2]);
            nameLbl.setStyle("-fx-font-size: 11px; -fx-text-fill: -zc-ink-2;");
            card.getChildren().addAll(iconLbl, nameLbl);

            card.setOnMouseEntered(e -> card.setStyle("-fx-background-color: -zc-surface-2; -fx-background-radius: 10px; -fx-cursor: hand; -fx-padding: 8px;"));
            card.setOnMouseExited(e -> card.setStyle("-fx-background-color: -zc-surface-1; -fx-background-radius: 10px; -fx-cursor: hand; -fx-padding: 8px;"));
            card.setOnMouseClicked(e -> {
                if (onPickCallback != null) onPickCallback.accept(st[1]);
            });
            stickerGrid.getChildren().add(card);
        }
    }
}
