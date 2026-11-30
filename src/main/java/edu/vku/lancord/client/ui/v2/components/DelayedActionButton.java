package edu.vku.lancord.client.ui.v2.components;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.scene.control.Button;
import javafx.util.Duration;

/**
 * Bộ đếm ngược 3 giây phía client cho nút gửi kết bạn / xin vào nhóm:
 * bấm lần 1 sẽ đếm ngược {@code Cancel (3s)} → hết giờ mới gửi request thật;
 * bấm lần 2 trong lúc đang đếm sẽ hủy tại chỗ mà không gửi gì lên server.
 */
public final class DelayedActionButton {

    private static final String PROP_TIMER = "lancord.delayTimer";
    private static final String PROP_RESTORE_TEXT = "lancord.delayRestoreText";
    private static final String PROP_RESTORE_STYLE = "lancord.delayRestoreStyle";
    private static final String PROP_SCENE_WATCHER = "lancord.delaySceneWatcher";

    private DelayedActionButton() {
    }

    public static void trigger(Button button, int seconds, Runnable onCommit) {
        if (button == null || onCommit == null) {
            return;
        }
        ensureSceneWatcher(button);
        Object existing = button.getProperties().get(PROP_TIMER);
        if (existing instanceof Timeline t) {
            t.stop();
            button.getProperties().remove(PROP_TIMER);
            restoreButtonAppearance(button);
            return;
        }

        String originalText = button.getText();
        String originalStyle = button.getStyleClass().contains("btn-secondary")
                ? "btn-secondary"
                : (button.getStyleClass().contains("btn-outline") ? "btn-outline" : "btn-primary");

        button.getProperties().put(PROP_RESTORE_TEXT, originalText);
        button.getProperties().put(PROP_RESTORE_STYLE, originalStyle);

        int[] remaining = {Math.max(1, seconds)};
        button.setText("Cancel (" + remaining[0] + "s)");
        button.getStyleClass().removeAll("btn-primary", "btn-secondary", "btn-outline");
        button.getStyleClass().add("btn-outline");

        Timeline timeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            remaining[0]--;
            if (remaining[0] > 0) {
                button.setText("Cancel (" + remaining[0] + "s)");
            } else {
                Object active = button.getProperties().remove(PROP_TIMER);
                if (active instanceof Timeline self) {
                    self.stop();
                }
                restoreButtonAppearance(button);
                if (button.getScene() != null) {
                    onCommit.run();
                }
            }
        }));
        timeline.setCycleCount(Math.max(1, seconds));
        button.getProperties().put(PROP_TIMER, timeline);
        timeline.play();
    }

    private static void ensureSceneWatcher(Button button) {
        if (Boolean.TRUE.equals(button.getProperties().get(PROP_SCENE_WATCHER))) {
            return;
        }
        button.getProperties().put(PROP_SCENE_WATCHER, Boolean.TRUE);
        button.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene == null) {
                stopIfRunning(button);
            }
        });
    }

    private static void restoreButtonAppearance(Button button) {
        String restoreText = (String) button.getProperties().remove(PROP_RESTORE_TEXT);
        String restoreStyle = (String) button.getProperties().remove(PROP_RESTORE_STYLE);
        if (restoreText != null) {
            button.setText(restoreText);
        }
        button.getStyleClass().removeAll("btn-primary", "btn-secondary", "btn-outline");
        button.getStyleClass().add(restoreStyle != null ? restoreStyle : "btn-primary");
    }

    public static void stopIfRunning(Button button) {
        if (button == null) {
            return;
        }
        Object existing = button.getProperties().remove(PROP_TIMER);
        if (existing instanceof Timeline t) {
            t.stop();
        }
        button.getProperties().remove(PROP_RESTORE_TEXT);
        button.getProperties().remove(PROP_RESTORE_STYLE);
    }
}
