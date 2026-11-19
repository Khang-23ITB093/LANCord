package edu.vku.lancord.client.ui.v2.components;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.HBox;
import javafx.scene.paint.Color;

import java.io.IOException;

public class ChatAudioCard extends HBox {
    @FXML private Button playBtn;
    @FXML private ProgressBar progressBar;
    @FXML private Label durationLabel;

    private boolean isPlaying = false;

    public ChatAudioCard() {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/edu/vku/lancord/client/ui/v2/components/chat-audio-card.fxml"));
        loader.setRoot(this);
        loader.setController(this);
        try {
            loader.load();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load chat-audio-card.fxml", e);
        }
        updatePlayIcon();
        playBtn.setOnAction(e -> {
            isPlaying = !isPlaying;
            updatePlayIcon();
        });
    }

    public void setAudioInfo(String durationStr, double progress) {
        if (durationStr != null) durationLabel.setText(durationStr);
        progressBar.setProgress(progress);
    }

    private void updatePlayIcon() {
        String iconName = isPlaying ? "pause" : "play";
        playBtn.setGraphic(Icon.of(iconName, 16.0, Color.web("#0068FF")));
    }
}
