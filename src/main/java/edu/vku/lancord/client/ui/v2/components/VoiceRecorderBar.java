package edu.vku.lancord.client.ui.v2.components;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.util.Duration;

import java.io.IOException;

public class VoiceRecorderBar extends HBox {
    @FXML private Circle recordingDot;
    @FXML private Label timerLabel;
    @FXML private HBox waveformBox;
    @FXML private IconButton cancelBtn;
    @FXML private Button sendBtn;

    private Timeline timeline;
    private int seconds = 0;
    private Runnable onCompleteCallback;
    private Runnable onCancelCallback;

    public VoiceRecorderBar() {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/edu/vku/lancord/client/ui/v2/components/voice-recorder-bar.fxml"));
        loader.setRoot(this);
        loader.setController(this);
        try {
            loader.load();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load voice-recorder-bar.fxml", e);
        }
        cancelBtn.setIcon("trash", 18.0, Color.web("#F5325B"));
        sendBtn.setGraphic(Icon.of("send", 16.0, Color.WHITE));

        cancelBtn.setOnAction(e -> {
            stop();
            if (onCancelCallback != null) onCancelCallback.run();
        });

        sendBtn.setOnAction(e -> {
            stop();
            if (onCompleteCallback != null) onCompleteCallback.run();
        });

        buildWaveform();
    }

    public void setOnComplete(Runnable callback) {
        this.onCompleteCallback = callback;
    }

    public void setOnCancel(Runnable callback) {
        this.onCancelCallback = callback;
    }

    public void start() {
        seconds = 0;
        updateTimerText();
        timeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            seconds++;
            updateTimerText();
            recordingDot.setVisible(!recordingDot.isVisible());
            if (seconds >= 60) {
                stop();
                if (onCompleteCallback != null) onCompleteCallback.run();
            }
        }));
        timeline.setCycleCount(Timeline.INDEFINITE);
        timeline.play();
    }

    public void stop() {
        if (timeline != null) {
            timeline.stop();
            timeline = null;
        }
        recordingDot.setVisible(true);
    }

    private void updateTimerText() {
        int m = seconds / 60;
        int s = seconds % 60;
        timerLabel.setText(String.format("%02d:%02d", m, s));
    }

    private void buildWaveform() {
        waveformBox.getChildren().clear();
        int[] heights = {8, 14, 20, 12, 28, 34, 22, 16, 26, 32, 18, 10, 24, 30, 26, 14, 20, 28, 12, 8};
        for (int h : heights) {
            Region bar = new Region();
            bar.setPrefSize(4, h);
            bar.setStyle("-fx-background-color: -zc-blue; -fx-background-radius: 2px;");
            waveformBox.getChildren().add(bar);
        }
    }
}
