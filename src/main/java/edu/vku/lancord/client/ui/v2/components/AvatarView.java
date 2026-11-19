package edu.vku.lancord.client.ui.v2.components;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Circle;

import java.io.File;
import java.io.IOException;

public class AvatarView extends StackPane {
    public enum Size {
        SM(28), MD(38), ROW(44), LG(72), XL(96);
        public final double diameter;
        Size(double diameter) { this.diameter = diameter; }
    }

    private static final String[][] GRADIENTS = {
        {"#4D9FFF", "#0047B3"},
        {"#18A957", "#0B7A3D"},
        {"#FF9500", "#C46A00"},
        {"#F5325B", "#B01439"},
        {"#7B5CFF", "#4A2EBB"},
        {"#00B8D4", "#00707F"}
    };

    @FXML private Circle bgCircle;
    @FXML private Label initialsLabel;
    @FXML private ImageView avatarImage;
    @FXML private StatusDot statusDot;

    private Size currentSize = Size.MD;
    private String name = "";

    public AvatarView() {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/edu/vku/lancord/client/ui/v2/components/avatar-view.fxml"));
        loader.setRoot(this);
        loader.setController(this);
        try {
            loader.load();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load avatar-view.fxml", e);
        }
        setSize(Size.MD);
    }

    public void setUser(String displayName, String avatarPath) {
        this.name = displayName != null ? displayName.trim() : "";
        updateInitials();
        updateGradient();

        if (avatarPath != null && !avatarPath.isBlank()) {
            loadImage(avatarPath);
        } else {
            avatarImage.setVisible(false);
            initialsLabel.setVisible(true);
            bgCircle.setVisible(true);
        }
    }

    public void setImage(Image image) {
        if (image != null) {
            avatarImage.setImage(image);
            avatarImage.setVisible(true);
            initialsLabel.setVisible(false);
            bgCircle.setVisible(false);
        } else {
            avatarImage.setVisible(false);
            initialsLabel.setVisible(true);
            bgCircle.setVisible(true);
        }
    }

    public void setSize(Size size) {
        this.currentSize = size;
        double d = size.diameter;
        double r = d / 2.0;
        setMinSize(d, d);
        setPrefSize(d, d);
        setMaxSize(d, d);

        bgCircle.setRadius(r);
        initialsLabel.setStyle("-fx-font-size: " + Math.max(10, (int)(d * 0.40)) + "px;");

        avatarImage.setFitWidth(d);
        avatarImage.setFitHeight(d);
        Circle clip = new Circle(r, r, r);
        avatarImage.setClip(clip);

        statusDot.setRadius(Math.max(4.0, d * 0.12));
    }

    public void setShowStatus(boolean show) {
        statusDot.setVisible(show);
    }

    /** Chỉ hiện chấm khi online; offline thì ẩn hẳn (yêu cầu UI). */
    public void setOnline(boolean online) {
        statusDot.setOnline(online);
        statusDot.setVisible(online);
    }

    public void setClickable(Runnable action) {
        if (action != null) {
            setCursor(javafx.scene.Cursor.HAND);
            setOnMouseClicked(e -> action.run());
        } else {
            setCursor(javafx.scene.Cursor.DEFAULT);
            setOnMouseClicked(null);
        }
    }

    private void updateInitials() {
        if (name.isEmpty()) {
            initialsLabel.setText("?");
            return;
        }
        String[] parts = name.split("\\s+");
        if (parts.length >= 2) {
            String first = parts[0].substring(0, 1).toUpperCase();
            String last = parts[parts.length - 1].substring(0, 1).toUpperCase();
            initialsLabel.setText(first + last);
        } else {
            initialsLabel.setText(name.substring(0, Math.min(2, name.length())).toUpperCase());
        }
    }

    private void updateGradient() {
        int hash = Math.abs(name.hashCode());
        String[] pair = GRADIENTS[hash % GRADIENTS.length];
        LinearGradient lg = new LinearGradient(
            0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
            new Stop(0, Color.web(pair[0])),
            new Stop(1, Color.web(pair[1]))
        );
        bgCircle.setFill(lg);
    }

    private void loadImage(String path) {
        try {
            double d = currentSize.diameter;
            Image img = null;
            if (path.startsWith("/") || path.startsWith("http") || path.startsWith("file:")) {
                img = new Image(path, d, d, true, true, true);
            } else {
                File f = new File(path);
                if (f.exists()) {
                    img = new Image(f.toURI().toString(), d, d, true, true, true);
                }
            }
            if (img != null && !img.isError()) {
                avatarImage.setImage(img);
                avatarImage.setVisible(true);
                initialsLabel.setVisible(false);
                bgCircle.setVisible(false);
                return;
            }
        } catch (Exception ignored) {
        }

        // Server trả path nằm trong server_storage (máy khác không đọc được) — dùng cache cục bộ.
        java.nio.file.Path cached = edu.vku.lancord.client.ui.v2.app.AvatarCache.get(name);
        if (cached != null) {
            try {
                Image img = new Image(cached.toUri().toString(), currentSize.diameter, currentSize.diameter, true, true, true);
                if (!img.isError()) {
                    avatarImage.setImage(img);
                    avatarImage.setVisible(true);
                    initialsLabel.setVisible(false);
                    bgCircle.setVisible(false);
                    return;
                }
            } catch (Exception ignored) {
            }
        }

        avatarImage.setVisible(false);
        initialsLabel.setVisible(true);
        bgCircle.setVisible(true);
    }
}
