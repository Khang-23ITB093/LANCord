package edu.vku.lancord.client.ui.v2.components;

import edu.vku.lancord.client.ui.v2.app.BackendProvider;
import edu.vku.lancord.client.ui.v2.app.FileStore;
import edu.vku.lancord.client.ui.v2.router.Disposable;
import edu.vku.lancord.common.model.FileMetadata;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class ChatVideoCard extends StackPane implements Disposable {
    @FXML private MediaView mediaView;
    @FXML private VBox placeholderBox;
    @FXML private Button centerPlayBtn;
    @FXML private Label titleLabel;
    @FXML private Label statusLabel;
    @FXML private HBox controlsBar;
    @FXML private Button barPlayBtn;
    @FXML private Slider seekSlider;
    @FXML private Label timeLabel;
    @FXML private Button popoutBtn;

    private FileMetadata metadata;
    private File resolvedFile;
    private MediaPlayer mediaPlayer;
    private boolean isPlaying;
    private boolean fetching;
    private boolean codecUnsupported;
    private final Runnable pauseCallback = this::pause;

    public ChatVideoCard() {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/edu/vku/lancord/client/ui/v2/components/chat-video-card.fxml"));
        loader.setRoot(this);
        loader.setController(this);
        try {
            loader.load();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load chat-video-card.fxml", e);
        }

        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(widthProperty());
        clip.heightProperty().bind(heightProperty());
        clip.setArcWidth(24);
        clip.setArcHeight(24);
        setClip(clip);

        centerPlayBtn.setGraphic(Icon.of("play", 20.0, Color.WHITE));
        barPlayBtn.setGraphic(Icon.of("play", 14.0, Color.WHITE));
        popoutBtn.setGraphic(Icon.of("maximize", 14.0, Color.WHITE));
        Tooltip.install(popoutBtn, new Tooltip("Open in video window"));

        centerPlayBtn.setOnAction(e -> onPlayRequested());
        barPlayBtn.setOnAction(e -> onPlayRequested());
        popoutBtn.setOnAction(e -> {
            pause();
            if (resolvedFile != null && resolvedFile.exists()) {
                MediaViewerV2.openVideoPlayer(metadata != null ? metadata.getOriginalName() : resolvedFile.getName(), resolvedFile);
            }
        });

        seekSlider.valueChangingProperty().addListener((obs, wasChanging, isChanging) -> {
            if (!isChanging && mediaPlayer != null) {
                mediaPlayer.seek(Duration.seconds(seekSlider.getValue()));
            }
        });
        seekSlider.setOnMouseClicked(e -> {
            if (mediaPlayer != null) {
                mediaPlayer.seek(Duration.seconds(seekSlider.getValue()));
            }
        });
    }

    public void setVideo(FileMetadata meta, File localFile, String sizeLabel) {
        this.metadata = meta;
        String name = meta != null && meta.getOriginalName() != null ? meta.getOriginalName() : "Video";
        titleLabel.setText(name);
        statusLabel.setText((sizeLabel != null ? sizeLabel + " · " : "") + "Click to play");

        if (localFile != null && localFile.exists()) {
            this.resolvedFile = localFile;
        } else if (meta != null && meta.getId() > 0) {
            Path cached = FileStore.mediaCachePath(meta.getId(), meta.getOriginalName());
            if (Files.exists(cached)) {
                this.resolvedFile = cached.toFile();
            }
        }
    }

    private void onPlayRequested() {
        if (fetching) {
            return;
        }
        if (codecUnsupported && resolvedFile != null && resolvedFile.exists()) {
            MediaViewerV2.openInSystem(resolvedFile);
            return;
        }
        if (resolvedFile == null || !resolvedFile.exists()) {
            if (metadata == null || !BackendProvider.isReady()) {
                ToastLayer.show(Toast.Kind.ERROR, "Video", "Video unavailable");
                return;
            }
            fetching = true;
            statusLabel.setText("Downloading video…");
            BackendProvider.file().fetch(metadata,
                    path -> {
                        fetching = false;
                        resolvedFile = path.toFile();
                        startInlinePlayer(resolvedFile);
                    },
                    err -> {
                        fetching = false;
                        statusLabel.setText("Download failed · Click to retry");
                        ToastLayer.show(Toast.Kind.ERROR, "Video", err);
                    });
            return;
        }

        if (mediaPlayer == null) {
            startInlinePlayer(resolvedFile);
            return;
        }

        if (isPlaying) {
            pause();
        } else {
            play();
        }
    }

    private void startInlinePlayer(File file) {
        disposePlayer();
        try {
            Media media = new Media(file.toURI().toString());
            mediaPlayer = new MediaPlayer(media);
            mediaView.setMediaPlayer(mediaPlayer);

            mediaPlayer.setOnReady(() -> {
                Duration total = media.getDuration();
                double maxSec = total != null && total.toSeconds() > 0 ? total.toSeconds() : 1;
                seekSlider.setMax(maxSec);
                timeLabel.setText("00:00 / " + MediaViewerV2.formatTime(total));

                mediaView.setVisible(true);
                mediaView.setManaged(true);
                placeholderBox.setVisible(false);
                placeholderBox.setManaged(false);
                controlsBar.setVisible(true);
                controlsBar.setManaged(true);
                play();
            });

            mediaPlayer.currentTimeProperty().addListener((obs, oldTime, newTime) -> {
                if (!seekSlider.isValueChanging()) {
                    seekSlider.setValue(newTime.toSeconds());
                }
                timeLabel.setText(MediaViewerV2.formatTime(newTime) + " / " + MediaViewerV2.formatTime(media.getDuration()));
            });

            mediaPlayer.setOnEndOfMedia(() -> {
                mediaPlayer.stop();
                isPlaying = false;
                updatePlayIcons();
                seekSlider.setValue(0);
                ChatAudioCard.releasePlayback(pauseCallback);
            });

            mediaPlayer.setOnError(() -> switchToExternalFallback());
        } catch (Exception e) {
            switchToExternalFallback();
        }
    }

    private void switchToExternalFallback() {
        disposePlayer();
        codecUnsupported = true;
        mediaView.setVisible(false);
        mediaView.setManaged(false);
        controlsBar.setVisible(false);
        controlsBar.setManaged(false);
        placeholderBox.setVisible(true);
        placeholderBox.setManaged(true);
        statusLabel.setText("Open in System Player");
        if (resolvedFile != null && resolvedFile.exists()) {
            MediaViewerV2.openInSystem(resolvedFile);
        }
    }

    private void play() {
        if (mediaPlayer == null) {
            return;
        }
        ChatAudioCard.claimPlayback(pauseCallback);
        mediaPlayer.play();
        isPlaying = true;
        updatePlayIcons();
    }

    private void pause() {
        if (mediaPlayer != null && mediaPlayer.getStatus() == MediaPlayer.Status.PLAYING) {
            mediaPlayer.pause();
        }
        isPlaying = false;
        updatePlayIcons();
        ChatAudioCard.releasePlayback(pauseCallback);
    }

    private void updatePlayIcons() {
        String icon = isPlaying ? "pause" : "play";
        barPlayBtn.setGraphic(Icon.of(icon, 14.0, Color.WHITE));
    }

    private void disposePlayer() {
        ChatAudioCard.releasePlayback(pauseCallback);
        if (mediaPlayer != null) {
            try {
                mediaPlayer.stop();
                mediaPlayer.dispose();
            } catch (Exception ignored) {
            }
            mediaPlayer = null;
        }
        mediaView.setMediaPlayer(null);
        isPlaying = false;
        updatePlayIcons();
    }

    @Override
    public void onDispose() {
        disposePlayer();
    }
}
