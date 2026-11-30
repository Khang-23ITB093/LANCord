package edu.vku.lancord.client.ui.v2.components;

import javafx.animation.PauseTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Thanh báo trạng thái đang nhập tin nhắn phía trên {@link MessageComposer}.
 * Tự hết hạn sau 4.5s nếu không nhận thêm tín hiệu hoặc người gửi mất kết nối.
 */
public class TypingIndicator extends HBox {

    private final Label label = new Label();
    private final Map<Integer, String> typers = new LinkedHashMap<>();
    private final Map<Integer, PauseTransition> timers = new LinkedHashMap<>();

    public TypingIndicator() {
        setAlignment(Pos.CENTER_LEFT);
        setPadding(new Insets(3, 18, 3, 18));
        setStyle("-fx-background-color: -zc-backdrop;");
        label.setStyle("-fx-font-size: 12px; -fx-font-style: italic; -fx-text-fill: -zc-ink-2;");
        getChildren().add(label);
        setVisible(false);
        setManaged(false);
    }

    public void setUserTyping(int userId, String displayName, boolean typing) {
        if (userId <= 0) {
            return;
        }
        PauseTransition oldTimer = timers.remove(userId);
        if (oldTimer != null) {
            oldTimer.stop();
        }
        if (typing) {
            String name = (displayName != null && !displayName.isBlank()) ? displayName.trim() : ("User #" + userId);
            typers.put(userId, name);
            PauseTransition expiry = new PauseTransition(Duration.millis(4500));
            expiry.setOnFinished(e -> clearUser(userId));
            timers.put(userId, expiry);
            expiry.playFromStart();
        } else {
            typers.remove(userId);
        }
        render();
    }

    public void clearUser(int userId) {
        PauseTransition oldTimer = timers.remove(userId);
        if (oldTimer != null) {
            oldTimer.stop();
        }
        if (typers.remove(userId) != null) {
            render();
        }
    }

    public void clearAll() {
        for (PauseTransition t : timers.values()) {
            t.stop();
        }
        timers.clear();
        typers.clear();
        render();
    }

    private void render() {
        if (typers.isEmpty()) {
            setVisible(false);
            setManaged(false);
            return;
        }
        List<String> names = new ArrayList<>(typers.values());
        String text;
        if (names.size() == 1) {
            text = names.get(0) + " đang nhập...";
        } else if (names.size() == 2) {
            text = names.get(0) + ", " + names.get(1) + " đang nhập...";
        } else {
            text = names.get(0) + ", " + names.get(1) + " và " + (names.size() - 2) + " người khác đang nhập...";
        }
        label.setText(text);
        setVisible(true);
        setManaged(true);
    }
}
