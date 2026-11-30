package edu.vku.lancord.client.ui.v2.components;

import edu.vku.lancord.client.ui.v2.app.AvatarRegistry;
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
    private int boundUserId;
    private String boundAvatarPath;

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
        AvatarRegistry.register(this);
    }

    public int getBoundUserId() {
        return boundUserId;
    }

    public String getBoundAvatarPath() {
        return boundAvatarPath;
    }

    public void setUser(String displayName, String avatarPath) {
        setUser(0, displayName, avatarPath);
    }

    public void setUser(int userId, String displayName, String avatarPath) {
        this.boundUserId = userId;
        this.name = displayName != null ? displayName.trim() : "";
        String resolvedPath = AvatarRegistry.resolveAvatarPath(userId, avatarPath);
        this.boundAvatarPath = resolvedPath;
        updateInitials();
        updateGradient();

        if (resolvedPath != null && !resolvedPath.isBlank()) {
            loadImage(resolvedPath);
        } else {
            avatarImage.setVisible(false);
            initialsLabel.setVisible(true);
            bgCircle.setVisible(true);
        }
    }

    public void refreshFromRegistry(String displayName, String avatarPath) {
        if (displayName != null && !displayName.isBlank()) {
            this.name = displayName.trim();
            updateInitials();
            updateGradient();
        }
        String effective = avatarPath != null ? avatarPath
                : (boundUserId > 0 ? AvatarRegistry.resolveAvatarPath(boundUserId, boundAvatarPath) : boundAvatarPath);
        this.boundAvatarPath = effective;
        if (effective != null && !effective.isBlank()) {
            loadImage(effective);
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
        Image cached = AvatarRegistry.getCachedImage(path, currentSize.diameter, () -> refreshFromRegistry(null, path));
        if (cached != null && !cached.isError()) {
            avatarImage.setImage(cached);
            avatarImage.setVisible(true);
            initialsLabel.setVisible(false);
            bgCircle.setVisible(false);
            return;
        }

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

        // Chỉ fallback cache cục bộ theo tên nếu path không phải dạng avatar-file:<id> mới từ server.
        if (!path.startsWith(AvatarRegistry.FILE_PREFIX)) {
            java.nio.file.Path localCached = edu.vku.lancord.client.ui.v2.app.AvatarCache.get(name);
            if (localCached != null) {
                try {
                    Image img = new Image(localCached.toUri().toString(), currentSize.diameter, currentSize.diameter, true, true, true);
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
        }

        avatarImage.setVisible(false);
        initialsLabel.setVisible(true);
        bgCircle.setVisible(true);
    }
}
