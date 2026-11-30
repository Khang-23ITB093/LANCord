package edu.vku.lancord.client.ui.v2.components;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Slider;
import javafx.scene.control.TextArea;
import javafx.scene.control.ToggleButton;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.awt.Desktop;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/**
 * Trình xem Ảnh và Video giao diện sáng chuẩn UI v2 (Zalo tokens),
 * tách biệt hoàn toàn với {@code MediaViewer} của v1.
 */
public final class MediaViewerV2 {

    private static final String LIGHT_BG = "-fx-background-color: #F7F8FA;";
    private static final String TOPBAR_STYLE = "-fx-background-color: #FFFFFF; -fx-border-color: #E5E7EB; -fx-border-width: 0 0 1 0;";
    private static final String PRIMARY_BTN = "-fx-background-color: #0068FF; -fx-text-fill: white; -fx-font-weight: 600; -fx-background-radius: 8px; -fx-cursor: hand; -fx-padding: 6 14;";
    private static final String SECONDARY_BTN = "-fx-background-color: #F1F3F5; -fx-text-fill: #1F2937; -fx-font-weight: 600; -fx-background-radius: 8px; -fx-cursor: hand; -fx-padding: 6 14;";

    private MediaViewerV2() {
    }

    public static void openImageViewer(String title, Image image, File localFile) {
        if (image == null) {
            return;
        }
        Stage stage = new Stage();
        stage.setTitle(title != null ? title : "Image Viewer");

        ImageView imageView = new ImageView(image);
        imageView.setPreserveRatio(true);
        imageView.setSmooth(true);

        double initW = Math.min(Math.max(image.getWidth(), 440), 960);
        double initH = Math.min(Math.max(image.getHeight(), 320), 680);
        imageView.setFitWidth(initW);
        imageView.setFitHeight(initH);

        StackPane imageContainer = new StackPane(imageView);
        imageContainer.setStyle("-fx-background-color: #F1F3F5; -fx-padding: 16;");

        ScrollPane scrollPane = new ScrollPane(imageContainer);
        scrollPane.setFitToWidth(true);
        scrollPane.setFitToHeight(true);
        scrollPane.setStyle("-fx-background: #F1F3F5; -fx-border-color: transparent;");

        HBox topBar = new HBox(12);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setPadding(new Insets(10, 16, 10, 16));
        topBar.setStyle(TOPBAR_STYLE);

        Label titleLabel = new Label(title != null ? title : "Image");
        titleLabel.setStyle("-fx-text-fill: #111827; -fx-font-weight: 700; -fx-font-size: 14px;");

        Label dimLabel = new Label(String.format("(%.0f × %.0f px)", image.getWidth(), image.getHeight()));
        dimLabel.setStyle("-fx-text-fill: #6B7280; -fx-font-size: 12px;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button saveAsBtn = new Button("Save As…");
        saveAsBtn.setStyle(PRIMARY_BTN);
        saveAsBtn.setDisable(localFile == null || !localFile.exists());
        saveAsBtn.setOnAction(e -> saveCopy(stage, title != null ? title : "image.png", localFile));

        Button openSystemBtn = new Button("Open in System App");
        openSystemBtn.setStyle(SECONDARY_BTN);
        openSystemBtn.setDisable(localFile == null || !localFile.exists());
        openSystemBtn.setOnAction(e -> openInSystem(localFile));

        topBar.getChildren().addAll(titleLabel, dimLabel, spacer, saveAsBtn, openSystemBtn);

        BorderPane root = new BorderPane();
        root.setStyle(LIGHT_BG);
        root.setTop(topBar);
        root.setCenter(scrollPane);

        stage.setScene(new Scene(root, initW + 48, initH + 92));
        stage.show();
    }

    public static void openVideoPlayer(String title, File videoFile) {
        if (videoFile == null || !videoFile.exists()) {
            return;
        }
        Stage stage = new Stage();
        stage.setTitle(title != null ? title : videoFile.getName());

        try {
            Media media = new Media(videoFile.toURI().toString());
            MediaPlayer player = new MediaPlayer(media);
            MediaView mediaView = new MediaView(player);
            mediaView.setPreserveRatio(true);
            mediaView.setFitWidth(840);
            mediaView.setFitHeight(480);

            StackPane videoPane = new StackPane(mediaView);
            videoPane.setStyle("-fx-background-color: #0B1220;");
            videoPane.setMinHeight(340);

            mediaView.fitWidthProperty().bind(videoPane.widthProperty());
            mediaView.fitHeightProperty().bind(videoPane.heightProperty());

            HBox controls = new HBox(12);
            controls.setAlignment(Pos.CENTER_LEFT);
            controls.setPadding(new Insets(10, 16, 10, 16));
            controls.setStyle("-fx-background-color: #FFFFFF; -fx-border-color: #E5E7EB; -fx-border-width: 1 0 0 0;");

            Button playPauseBtn = new Button("▶");
            playPauseBtn.setStyle(PRIMARY_BTN);

            Slider timeSlider = new Slider(0, 100, 0);
            HBox.setHgrow(timeSlider, Priority.ALWAYS);

            Label timeLabel = new Label("00:00 / 00:00");
            timeLabel.setStyle("-fx-text-fill: #374151; -fx-font-family: monospace; -fx-font-size: 12px;");

            Slider volumeSlider = new Slider(0, 1, 0.85);
            volumeSlider.setPrefWidth(80);
            player.volumeProperty().bind(volumeSlider.valueProperty());

            Button saveAsBtn = new Button("Save As…");
            saveAsBtn.setStyle(SECONDARY_BTN);
            saveAsBtn.setOnAction(e -> saveCopy(stage, title != null ? title : videoFile.getName(), videoFile));

            Button openSystemBtn = new Button("System Player");
            openSystemBtn.setStyle(SECONDARY_BTN);
            openSystemBtn.setOnAction(e -> {
                player.pause();
                playPauseBtn.setText("▶");
                openInSystem(videoFile);
            });

            player.setOnReady(() -> {
                Duration total = media.getDuration();
                if (total != null && total.toSeconds() > 0) {
                    timeSlider.setMax(total.toSeconds());
                }
                timeLabel.setText("00:00 / " + formatTime(total));
                player.play();
                playPauseBtn.setText("⏸");
            });

            player.setOnError(() -> {
                stage.close();
                openInSystem(videoFile);
            });

            player.currentTimeProperty().addListener((obs, oldTime, newTime) -> {
                if (!timeSlider.isValueChanging()) {
                    timeSlider.setValue(newTime.toSeconds());
                }
                timeLabel.setText(formatTime(newTime) + " / " + formatTime(media.getDuration()));
            });

            timeSlider.valueChangingProperty().addListener((obs, wasChanging, isChanging) -> {
                if (!isChanging) {
                    player.seek(Duration.seconds(timeSlider.getValue()));
                }
            });
            timeSlider.setOnMouseClicked(e -> player.seek(Duration.seconds(timeSlider.getValue())));

            playPauseBtn.setOnAction(e -> {
                if (player.getStatus() == MediaPlayer.Status.PLAYING) {
                    player.pause();
                    playPauseBtn.setText("▶");
                } else {
                    player.play();
                    playPauseBtn.setText("⏸");
                }
            });

            player.setOnEndOfMedia(() -> {
                player.stop();
                playPauseBtn.setText("▶");
                timeSlider.setValue(0);
            });

            controls.getChildren().addAll(playPauseBtn, timeSlider, timeLabel, volumeSlider, saveAsBtn, openSystemBtn);

            BorderPane root = new BorderPane();
            root.setStyle(LIGHT_BG);
            root.setCenter(videoPane);
            root.setBottom(controls);

            stage.setScene(new Scene(root, 880, 560));
            stage.setOnCloseRequest(e -> {
                player.stop();
                player.dispose();
            });
            stage.show();
        } catch (Exception e) {
            openInSystem(videoFile);
        }
    }

    public static boolean isTextPreviewable(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return false;
        }
        String lower = fileName.toLowerCase();
        return lower.matches(".*\\.(md|markdown|txt|log|json|xml|ya?ml|csv|ini|conf|properties|sql|java|py|js|ts|css|html)$");
    }

    public static void openTextViewer(String title, File textFile) {
        if (textFile == null || !textFile.exists()) {
            return;
        }
        Stage stage = new Stage();
        String fileName = title != null ? title : textFile.getName();
        stage.setTitle(fileName);

        HBox topBar = new HBox(10);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setPadding(new Insets(10, 16, 10, 16));
        topBar.setStyle(TOPBAR_STYLE);

        Label titleLabel = new Label(fileName);
        titleLabel.setStyle("-fx-text-fill: #111827; -fx-font-weight: 700; -fx-font-size: 14px;");

        Label metaLabel = new Label("Loading…");
        metaLabel.setStyle("-fx-text-fill: #6B7280; -fx-font-size: 12px;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        ToggleButton wrapToggle = new ToggleButton("Wrap");
        wrapToggle.setSelected(true);
        wrapToggle.setStyle(SECONDARY_BTN);

        Button copyBtn = new Button("Copy All");
        copyBtn.setStyle(SECONDARY_BTN);

        Button saveAsBtn = new Button("Save As…");
        saveAsBtn.setStyle(PRIMARY_BTN);
        saveAsBtn.setOnAction(e -> saveCopy(stage, fileName, textFile));

        Button openSystemBtn = new Button("System App");
        openSystemBtn.setStyle(SECONDARY_BTN);
        openSystemBtn.setOnAction(e -> openInSystem(textFile));

        topBar.getChildren().addAll(titleLabel, metaLabel, spacer, wrapToggle, copyBtn, saveAsBtn, openSystemBtn);

        TextArea textArea = new TextArea("Loading content…");
        textArea.setEditable(false);
        textArea.setWrapText(true);
        textArea.setStyle("-fx-font-family: 'Consolas', 'JetBrains Mono', 'Segoe UI', monospace; "
                + "-fx-font-size: 13px; -fx-text-fill: #1F2937; "
                + "-fx-control-inner-background: #FFFFFF; -fx-background-color: #FFFFFF;");

        wrapToggle.selectedProperty().addListener((obs, ov, nv) -> {
            textArea.setWrapText(nv);
            wrapToggle.setStyle(nv ? PRIMARY_BTN : SECONDARY_BTN);
        });
        wrapToggle.setStyle(PRIMARY_BTN);

        copyBtn.setOnAction(e -> {
            ClipboardContent content = new ClipboardContent();
            content.putString(textArea.getText() == null ? "" : textArea.getText());
            Clipboard.getSystemClipboard().setContent(content);
            ToastLayer.show(Toast.Kind.SUCCESS, "Copied", "Copied file content to clipboard");
        });

        BorderPane root = new BorderPane();
        root.setStyle(LIGHT_BG);
        root.setTop(topBar);
        root.setCenter(textArea);
        BorderPane.setMargin(textArea, new Insets(12));

        stage.setScene(new Scene(root, 860, 620));
        stage.show();

        Thread loader = new Thread(() -> {
            try {
                long bytes = Files.size(textFile.toPath());
                String content;
                boolean truncated = false;
                if (bytes > 2L * 1024 * 1024) {
                    byte[] all = Files.readAllBytes(textFile.toPath());
                    content = new String(all, 0, 2 * 1024 * 1024, StandardCharsets.UTF_8)
                            + "\n\n--- [Preview truncated at 2 MB; use Save As or System App for full file] ---";
                    truncated = true;
                } else {
                    content = Files.readString(textFile.toPath(), StandardCharsets.UTF_8);
                }
                int lines = content.isEmpty() ? 0 : content.split("\r\n|\r|\n", -1).length;
                String stats = String.format("%d lines · %.1f KB%s", lines, bytes / 1024.0, truncated ? " (truncated)" : "");
                Platform.runLater(() -> {
                    textArea.setText(content);
                    textArea.positionCaret(0);
                    metaLabel.setText(stats);
                });
            } catch (Exception ex) {
                Platform.runLater(() -> {
                    textArea.setText("Cannot read file as UTF-8 text: " + ex.getMessage());
                    metaLabel.setText("Error");
                });
            }
        }, "text-viewer-load");
        loader.setDaemon(true);
        loader.start();
    }

    public static void openInSystem(File file) {
        if (file == null || !file.exists()) {
            return;
        }
        Thread t = new Thread(() -> {
            try {
                if (Desktop.isDesktopSupported()) {
                    Desktop.getDesktop().open(file);
                }
            } catch (Exception ex) {
                System.err.println("[MediaViewerV2] Cannot open in system app: " + ex.getMessage());
            }
        }, "system-open-media");
        t.setDaemon(true);
        t.start();
    }

    private static void saveCopy(Stage owner, String defaultName, File source) {
        if (source == null || !source.exists()) {
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save File");
        chooser.setInitialFileName(defaultName);
        File dest = chooser.showSaveDialog(owner);
        if (dest != null) {
            try {
                Files.copy(source.toPath(), dest.toPath(), StandardCopyOption.REPLACE_EXISTING);
            } catch (Exception ex) {
                System.err.println("[MediaViewerV2] Save failed: " + ex.getMessage());
            }
        }
    }

    public static String formatTime(Duration duration) {
        if (duration == null || duration.isUnknown() || duration.isIndefinite()) {
            return "00:00";
        }
        int totalSeconds = (int) Math.floor(Math.max(0, duration.toSeconds()));
        return String.format("%02d:%02d", totalSeconds / 60, totalSeconds % 60);
    }
}
