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
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.paint.Color;
import javafx.util.Duration;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class ChatAudioCard extends HBox implements Disposable {
    private static Runnable activeStopper;

    static void claimPlayback(Runnable stopper) {
        if (activeStopper != null && activeStopper != stopper) {
            try {
                activeStopper.run();
            } catch (Exception ignored) {
            }
        }
        activeStopper = stopper;
    }

    static void releasePlayback(Runnable stopper) {
        if (activeStopper == stopper) {
            activeStopper = null;
        }
    }

    @FXML private Button playBtn;
    @FXML private Slider seekSlider;
    @FXML private Label durationLabel;
    @FXML private Label statusLabel;
    @FXML private Button saveBtn;

    private FileMetadata metadata;
    private File resolvedFile;
    private MediaPlayer mediaPlayer;
    private boolean isPlaying = false;
    private boolean fetching = false;
    private final Runnable pauseCallback = this::pause;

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
        saveBtn.setGraphic(Icon.of("download", 14.0, Color.web("#6B7280")));
        Tooltip.install(saveBtn, new Tooltip("Download / Open audio"));

        playBtn.setOnAction(e -> onPlayToggle());
        saveBtn.setOnAction(e -> onDownloadOrOpen());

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

    public void setAudioInfo(String durationStr, double progress) {
        if (durationStr != null) {
            durationLabel.setText(durationStr);
        }
        seekSlider.setMax(100);
        seekSlider.setValue(Math.max(0, Math.min(100, progress * 100)));
    }

    public void setAudio(FileMetadata meta, File localFile) {
        this.metadata = meta;
        String name = meta != null && meta.getOriginalName() != null ? meta.getOriginalName() : "audio";
        statusLabel.setText(name);
        durationLabel.setText("00:00");

        if (localFile != null && localFile.exists()) {
            this.resolvedFile = localFile;
            initMediaPlayer(localFile, false);
            return;
        }
        if (meta != null && meta.getId() > 0) {
            Path cached = FileStore.mediaCachePath(meta.getId(), meta.getOriginalName());
            if (Files.exists(cached)) {
                this.resolvedFile = cached.toFile();
                initMediaPlayer(this.resolvedFile, false);
            }
        }
    }

    private void onPlayToggle() {
        if (fetching) {
            return;
        }
        if (resolvedFile == null || !resolvedFile.exists()) {
            if (metadata == null || !BackendProvider.isReady()) {
                ToastLayer.show(Toast.Kind.ERROR, "Audio", "Audio file unavailable");
                return;
            }
            fetching = true;
            statusLabel.setText("Loading…");
            BackendProvider.file().fetch(metadata,
                    path -> {
                        fetching = false;
                        resolvedFile = path.toFile();
                        statusLabel.setText(metadata.getOriginalName());
                        initMediaPlayer(resolvedFile, true);
                    },
                    err -> {
                        fetching = false;
                        statusLabel.setText("Failed");
                        ToastLayer.show(Toast.Kind.ERROR, "Audio", err);
                    });
            return;
        }

        if (mediaPlayer == null) {
            initMediaPlayer(resolvedFile, true);
            return;
        }

        if (isPlaying) {
            pause();
        } else {
            play();
        }
    }

    private void onDownloadOrOpen() {
        if (resolvedFile != null && resolvedFile.exists()) {
            MediaViewerV2.openInSystem(resolvedFile);
            return;
        }
        if (metadata != null && BackendProvider.isReady()) {
            BackendProvider.file().download(metadata,
                    path -> {
                        if (path != null) {
                            resolvedFile = path.toFile();
                            ToastLayer.show(Toast.Kind.SUCCESS, "Saved", path.getFileName().toString());
                        }
                    },
                    err -> ToastLayer.show(Toast.Kind.ERROR, "Download", err));
        }
    }

    private void initMediaPlayer(File file, boolean autoPlay) {
        disposePlayer();
        try {
            Media media = new Media(file.toURI().toString());
            mediaPlayer = new MediaPlayer(media);

            mediaPlayer.setOnReady(() -> {
                Duration total = media.getDuration();
                double maxSec = total != null && total.toSeconds() > 0 ? total.toSeconds() : 1;
                seekSlider.setMax(maxSec);
                durationLabel.setText("00:00 / " + MediaViewerV2.formatTime(total));
                if (autoPlay) {
                    play();
                }
            });

            mediaPlayer.currentTimeProperty().addListener((obs, oldTime, newTime) -> {
                if (!seekSlider.isValueChanging()) {
                    seekSlider.setValue(newTime.toSeconds());
                }
                durationLabel.setText(MediaViewerV2.formatTime(newTime) + " / " + MediaViewerV2.formatTime(media.getDuration()));
            });

            mediaPlayer.setOnEndOfMedia(() -> {
                mediaPlayer.stop();
                isPlaying = false;
                updatePlayIcon();
                seekSlider.setValue(0);
                releasePlayback(pauseCallback);
            });

            mediaPlayer.setOnError(() -> {
                statusLabel.setText("Format unsupported");
                isPlaying = false;
                updatePlayIcon();
                releasePlayback(pauseCallback);
            });
        } catch (Exception e) {
            statusLabel.setText("Open externally");
        }
    }

    private void play() {
        if (mediaPlayer == null) {
            return;
        }
        claimPlayback(pauseCallback);
        mediaPlayer.play();
        isPlaying = true;
        updatePlayIcon();
    }

    private void pause() {
        if (mediaPlayer != null && mediaPlayer.getStatus() == MediaPlayer.Status.PLAYING) {
            mediaPlayer.pause();
        }
        isPlaying = false;
        updatePlayIcon();
        releasePlayback(pauseCallback);
    }

    private void updatePlayIcon() {
        String iconName = isPlaying ? "pause" : "play";
        playBtn.setGraphic(Icon.of(iconName, 16.0, Color.web("#0068FF")));
    }

    private void disposePlayer() {
        releasePlayback(pauseCallback);
        if (mediaPlayer != null) {
            try {
                mediaPlayer.stop();
                mediaPlayer.dispose();
            } catch (Exception ignored) {
            }
            mediaPlayer = null;
        }
        isPlaying = false;
        updatePlayIcon();
    }

    @Override
    public void onDispose() {
        disposePlayer();
    }
}
