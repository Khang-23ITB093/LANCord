package edu.vku.lancord.client.ui.v2.components;

import edu.vku.lancord.client.ui.v2.app.BackendProvider;
import edu.vku.lancord.common.model.FileMetadata;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;

public class ChatImageCard extends StackPane {
    @FXML private ImageView imageView;
    @FXML private VBox placeholderBox;
    @FXML private StackPane imageIconHost;
    @FXML private Label imageNameLabel;

    private FileMetadata metadata;
    private File resolvedFile;
    private Image loadedImage;
    private boolean failed;

    public ChatImageCard() {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/edu/vku/lancord/client/ui/v2/components/chat-image-card.fxml"));
        loader.setRoot(this);
        loader.setController(this);
        try {
            loader.load();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load chat-image-card.fxml", e);
        }
        imageIconHost.getChildren().setAll(Icon.of("image", 28.0, Color.web("#9AA0AA")));

        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(widthProperty());
        clip.heightProperty().bind(heightProperty());
        clip.setArcWidth(24);
        clip.setArcHeight(24);
        setClip(clip);

        setOnMouseClicked(e -> {
            if (loadedImage != null) {
                String title = metadata != null ? metadata.getOriginalName() : imageNameLabel.getText();
                MediaViewerV2.openImageViewer(title, loadedImage, resolvedFile);
            } else if (failed && metadata != null) {
                fetchFromServer(metadata);
            }
        });
    }

    public void setImage(String path, String name) {
        if (name != null) {
            imageNameLabel.setText(name);
        }
        if (path != null) {
            try {
                Image img = new Image(path, 640, 0, true, true);
                if (!img.isError()) {
                    applyImage(img, null, name);
                    return;
                }
            } catch (Exception ignored) {
            }
        }
        placeholderBox.setVisible(true);
        placeholderBox.setManaged(true);
    }

    public void setImage(FileMetadata meta, File localFile) {
        this.metadata = meta;
        String name = meta != null && meta.getOriginalName() != null ? meta.getOriginalName() : "Image";
        imageNameLabel.setText("Loading " + name + "…");

        if (localFile != null && localFile.exists()) {
            loadAsyncFromFile(localFile, name);
            return;
        }
        if (meta != null && meta.getId() > 0 && BackendProvider.isReady()) {
            fetchFromServer(meta);
        } else {
            showError("Image unavailable");
        }
    }

    private void fetchFromServer(FileMetadata meta) {
        failed = false;
        imageNameLabel.setText("Loading image…");
        placeholderBox.setVisible(true);
        placeholderBox.setManaged(true);

        BackendProvider.file().fetch(meta,
                path -> loadAsyncFromFile(path.toFile(), meta.getOriginalName()),
                err -> showError("Image unavailable · Click to retry"));
    }

    private void loadAsyncFromFile(File file, String title) {
        Thread loader = new Thread(() -> {
            try (InputStream is = Files.newInputStream(file.toPath())) {
                Image img = new Image(is, 640, 0, true, true);
                if (img.isError()) {
                    Platform.runLater(() -> showError("Cannot decode image"));
                    return;
                }
                Platform.runLater(() -> applyImage(img, file, title));
            } catch (Exception e) {
                Platform.runLater(() -> showError("Image unavailable"));
            }
        }, "img-decode-" + (metadata != null ? metadata.getId() : "local"));
        loader.setDaemon(true);
        loader.start();
    }

    private void applyImage(Image img, File file, String title) {
        this.loadedImage = img;
        this.resolvedFile = file;
        this.failed = false;

        imageView.setImage(img);
        placeholderBox.setVisible(false);
        placeholderBox.setManaged(false);
        Tooltip.install(this, new Tooltip((title != null ? title : "Image") + " — Click to view"));
    }

    private void showError(String message) {
        this.failed = true;
        imageNameLabel.setText(message);
        placeholderBox.setVisible(true);
        placeholderBox.setManaged(true);
    }
}
