package edu.vku.lancord.client.ui.v2.components;

import javafx.animation.PauseTransition;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.util.Duration;

import java.io.IOException;

public class Toast extends HBox {
    public enum Kind {
        INFO("bell", "#0068FF", 3),
        SUCCESS("check", "#18A957", 3),
        ERROR("alert", "#F5325B", 6),
        MESSAGE("chat", "#0068FF", 4);

        public final String iconName;
        public final String iconColor;
        public final int durationSec;

        Kind(String iconName, String iconColor, int durationSec) {
            this.iconName = iconName;
            this.iconColor = iconColor;
            this.durationSec = durationSec;
        }
    }

    @FXML private StackPane iconContainer;
    @FXML private Label titleLabel;
    @FXML private Label detailLabel;

    private PauseTransition autoHideTimer;
    private Runnable onDismiss;

    public Toast(Kind kind, String title, String detail, Runnable onClick, Runnable onDismiss) {
        this.onDismiss = onDismiss;

        FXMLLoader loader = new FXMLLoader(getClass().getResource("/edu/vku/lancord/client/ui/v2/components/toast.fxml"));
        loader.setRoot(this);
        loader.setController(this);
        try {
            loader.load();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load toast.fxml", e);
        }

        SVGPath svg = Icon.of(kind.iconName, 20.0, Color.web(kind.iconColor));
        iconContainer.getChildren().setAll(svg);
        titleLabel.setText(title != null ? title : "");
        detailLabel.setText(detail != null ? detail : "");

        if (onClick != null) {
            setCursor(javafx.scene.Cursor.HAND);
            setOnMouseClicked(e -> {
                onClick.run();
                dismiss();
            });
        }

        autoHideTimer = new PauseTransition(Duration.seconds(kind.durationSec));
        autoHideTimer.setOnFinished(e -> dismiss());

        setOnMouseEntered(e -> autoHideTimer.pause());
        setOnMouseExited(e -> autoHideTimer.play());

        autoHideTimer.play();
    }

    public void dismiss() {
        if (autoHideTimer != null) {
            autoHideTimer.stop();
        }
        if (onDismiss != null) {
            onDismiss.run();
        }
    }
}
