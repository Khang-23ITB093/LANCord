package edu.vku.lancord.client.ui.v2.components;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.util.function.Consumer;

public class ChatFileCard extends HBox {
    @FXML private StackPane fileBadgeBox;
    @FXML private Label fileBadgeLabel;
    @FXML private VBox infoBox;
    @FXML private Label fileNameLabel;
    @FXML private Label fileSizeLabel;
    @FXML private HBox localStatusBox;
    @FXML private StackPane checkIconHost;
    @FXML private Button explorerBtn;
    @FXML private Button downloadBtn;

    private File localFile;

    public ChatFileCard() {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/edu/vku/lancord/client/ui/v2/components/chat-file-card.fxml"));
        loader.setRoot(this);
        loader.setController(this);
        try {
            loader.load();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load chat-file-card.fxml", e);
        }
        checkIconHost.getChildren().setAll(Icon.of("check", 12.0, Color.web("#16A34A")));
        explorerBtn.setGraphic(Icon.of("folder", 15.0, Color.web("#374151")));
        downloadBtn.setGraphic(Icon.of("download", 15.0, Color.web("#374151")));

        Tooltip.install(explorerBtn, new Tooltip("Show in File Explorer"));
        Tooltip.install(downloadBtn, new Tooltip("Tải file về máy"));

        explorerBtn.setOnAction(e -> openInExplorer());
        infoBox.setCursor(javafx.scene.Cursor.HAND);
        fileBadgeBox.setCursor(javafx.scene.Cursor.HAND);
    }

    public void setFileInfo(String name, String sizeStr, Runnable onDownload) {
        setFileInfo(name, sizeStr, null, onDownload == null ? null : cb -> onDownload.run());
    }

    public void setFileInfo(String name, String sizeStr, File existingLocalFile, Consumer<Consumer<File>> onDownloadWithResult) {
        String safeName = name != null ? name : "File";
        fileNameLabel.setText(safeName);
        fileSizeLabel.setText(sizeStr != null ? sizeStr : "");
        applyExtensionBadge(safeName);
        updateLocalFile(existingLocalFile);

        Runnable triggerDownloadAndThen = () -> {
            if (onDownloadWithResult != null) {
                downloadBtn.setDisable(true);
                onDownloadWithResult.accept(savedFile -> {
                    downloadBtn.setDisable(false);
                    if (savedFile != null && savedFile.exists()) {
                        updateLocalFile(savedFile);
                        if (MediaViewerV2.isTextPreviewable(safeName)) {
                            MediaViewerV2.openTextViewer(safeName, savedFile);
                        }
                    }
                });
            } else {
                ToastLayer.show(Toast.Kind.INFO, "Download", "Downloading " + safeName + "…");
            }
        };

        Runnable openAction = () -> {
            if (localFile != null && localFile.exists()) {
                if (MediaViewerV2.isTextPreviewable(safeName)) {
                    MediaViewerV2.openTextViewer(safeName, localFile);
                } else {
                    MediaViewerV2.openInSystem(localFile);
                }
            } else if (MediaViewerV2.isTextPreviewable(safeName)) {
                triggerDownloadAndThen.run();
            }
        };

        infoBox.setOnMouseClicked(e -> openAction.run());
        fileBadgeBox.setOnMouseClicked(e -> openAction.run());

        downloadBtn.setOnAction(e -> {
            if (onDownloadWithResult != null) {
                downloadBtn.setDisable(true);
                onDownloadWithResult.accept(savedFile -> {
                    downloadBtn.setDisable(false);
                    if (savedFile != null && savedFile.exists()) {
                        updateLocalFile(savedFile);
                    }
                });
            } else {
                ToastLayer.show(Toast.Kind.INFO, "Download", "Downloading " + safeName + "…");
            }
        });
    }

    public void updateLocalFile(File file) {
        boolean exists = file != null && file.exists();
        this.localFile = exists ? file : null;
        localStatusBox.setVisible(exists);
        localStatusBox.setManaged(exists);
        explorerBtn.setVisible(exists);
        explorerBtn.setManaged(exists);
    }

    private void applyExtensionBadge(String name) {
        int dot = name.lastIndexOf('.');
        String ext = dot >= 0 ? name.substring(dot + 1).toLowerCase() : "";

        String text;
        String color;
        switch (ext) {
            case "ppt", "pptx" -> {
                text = "P";
                color = "#EA580C";
            }
            case "doc", "docx" -> {
                text = "W";
                color = "#1D4ED8";
            }
            case "xls", "xlsx", "csv" -> {
                text = "X";
                color = "#15803D";
            }
            case "pdf" -> {
                text = "PDF";
                color = "#DC2626";
            }
            case "zip", "rar", "7z", "tar", "gz" -> {
                text = "ZIP";
                color = "#7C3AED";
            }
            case "md", "markdown" -> {
                text = "MD";
                color = "#0EA5E9";
            }
            case "txt", "log", "json", "xml", "yml", "yaml" -> {
                text = ext.toUpperCase();
                color = "#475569";
            }
            default -> {
                text = ext.isEmpty() ? "F" : ext.substring(0, Math.min(3, ext.length())).toUpperCase();
                color = "#0068FF";
            }
        }
        fileBadgeLabel.setText(text);
        fileBadgeLabel.setStyle("-fx-text-fill: white; -fx-font-weight: 800; -fx-font-size: "
                + (text.length() > 2 ? "11px;" : "15px;"));
        fileBadgeBox.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 8px;");
    }

    private void openInExplorer() {
        if (localFile == null || !localFile.exists()) {
            return;
        }
        Thread t = new Thread(() -> {
            try {
                File target = localFile.getCanonicalFile();
                String fullPath = target.getAbsolutePath();
                String os = System.getProperty("os.name", "").toLowerCase();
                if (os.contains("win")) {
                    // Truyền qua env var + Start-Process để giữ nguyên `/select,"<path>"` kể cả khi có dấu cách/tiếng Việt.
                    ProcessBuilder pb = new ProcessBuilder(
                            "powershell.exe",
                            "-NoProfile",
                            "-WindowStyle", "Hidden",
                            "-Command",
                            "Start-Process explorer.exe -ArgumentList ('/select,\"' + $env:LANCORD_SELECT_PATH + '\"')"
                    );
                    pb.environment().put("LANCORD_SELECT_PATH", fullPath);
                    pb.start();
                } else if (Desktop.isDesktopSupported()) {
                    Desktop.getDesktop().open(target.getParentFile());
                }
            } catch (Exception ex) {
                System.err.println("[ChatFileCard] Cannot open explorer: " + ex.getMessage());
            }
        }, "open-explorer");
        t.setDaemon(true);
        t.start();
    }
}
