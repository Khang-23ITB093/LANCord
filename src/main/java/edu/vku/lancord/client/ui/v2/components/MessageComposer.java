package edu.vku.lancord.client.ui.v2.components;

import edu.vku.lancord.client.media.VoiceRecorder;
import edu.vku.lancord.client.ui.v2.app.FileStore;
import javafx.animation.PauseTransition;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.FileChooser;
import javafx.util.Duration;

import java.io.File;
import java.io.IOException;
import java.util.function.Consumer;

public class MessageComposer extends VBox {
    @FXML private StackPane drawerHost;
    @FXML private HBox emojiPreviewBar;
    @FXML private HBox inputBar;
    @FXML private IconButton emojiBtn;
    @FXML private IconButton stickerBtn;
    @FXML private IconButton attachBtn;
    @FXML private TextField textField;
    @FXML private StackPane actionBtnHost;
    @FXML private IconButton micBtn;
    @FXML private Button sendBtn;

    private Consumer<String> onSendCallback;
    private Consumer<String> onSendStickerCallback;
    private Consumer<File> onAttachCallback;
    private Consumer<File> onVoiceCallback;
    private Consumer<Boolean> onTypingChangedCallback;

    private boolean typingActive = false;
    private long lastTypingSentMs = 0L;
    private final PauseTransition typingIdleTimer = new PauseTransition(Duration.millis(2500));

    private EmojiPicker emojiPicker;
    private StickerPicker stickerPicker;
    private AttachmentTray attachmentTray;
    private VoiceRecorderBar voiceRecorderBar;
    private final VoiceRecorder voiceRecorder = new VoiceRecorder();
    private File pendingVoiceFile;

    public MessageComposer() {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/edu/vku/lancord/client/ui/v2/components/message-composer.fxml"));
        loader.setRoot(this);
        loader.setController(this);
        try {
            loader.load();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load message-composer.fxml", e);
        }

        emojiBtn.setIcon("smile", 20.0);
        stickerBtn.setIcon("crown", 18.0);
        attachBtn.setIcon("paperclip", 20.0);
        micBtn.setIcon("mic", 20.0);
        sendBtn.setGraphic(Icon.of("send", 16.0, Color.WHITE));

        setupInteractions();
    }

    public void setPlaceholder(String text) {
        textField.setPromptText(text);
    }

    public void setOnSend(Consumer<String> callback) {
        this.onSendCallback = callback;
    }

    public void setOnSendSticker(Consumer<String> callback) {
        this.onSendStickerCallback = callback;
    }

    /** Gọi khi người dùng chọn file/ảnh để gửi. */
    public void setOnAttach(Consumer<File> callback) {
        this.onAttachCallback = callback;
    }

    /** Gọi khi ghi âm xong và bấm gửi. */
    public void setOnVoiceRecorded(Consumer<File> callback) {
        this.onVoiceCallback = callback;
    }

    /** Callback throttle & edge-triggered cho TYPING_START / TYPING_STOP. */
    public void setOnTypingChanged(Consumer<Boolean> callback) {
        this.onTypingChangedCallback = callback;
    }

    public void stopTypingNow() {
        typingIdleTimer.stop();
        if (typingActive) {
            typingActive = false;
            lastTypingSentMs = 0L;
            if (onTypingChangedCallback != null) {
                onTypingChangedCallback.accept(false);
            }
        }
    }

    public void insertEmoji(String emoji) {
        textField.appendText(emoji);
        textField.requestFocus();
    }

    private void updateEmojiPreview(String text) {
        if (emojiPreviewBar == null) {
            return;
        }
        if (text != null && !text.isEmpty() && EmojiRenderer.containsSupportedEmoji(text)) {
            javafx.scene.text.TextFlow flow = EmojiRenderer.buildRichTextFlow(text, null, 18.0);
            for (Node child : flow.getChildren()) {
                if (child instanceof javafx.scene.text.Text t) {
                    t.setStyle("-fx-fill: -zc-text-primary; -fx-font-size: 13.5px;");
                }
            }
            emojiPreviewBar.getChildren().setAll(flow);
            emojiPreviewBar.setVisible(true);
            emojiPreviewBar.setManaged(true);
        } else {
            emojiPreviewBar.getChildren().clear();
            emojiPreviewBar.setVisible(false);
            emojiPreviewBar.setManaged(false);
        }
    }

    private void setupInteractions() {
        typingIdleTimer.setOnFinished(e -> stopTypingNow());

        textField.textProperty().addListener((obs, oldVal, newVal) -> {
            boolean hasText = (newVal != null && !newVal.trim().isEmpty());
            micBtn.setVisible(!hasText);
            micBtn.setManaged(!hasText);
            sendBtn.setVisible(hasText);
            sendBtn.setManaged(hasText);
            updateEmojiPreview(newVal);

            if (hasText) {
                typingIdleTimer.playFromStart();
                long now = System.currentTimeMillis();
                if (!typingActive || (now - lastTypingSentMs) >= 3000L) {
                    typingActive = true;
                    lastTypingSentMs = now;
                    if (onTypingChangedCallback != null) {
                        onTypingChangedCallback.accept(true);
                    }
                }
            } else {
                stopTypingNow();
            }
        });

        textField.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER && !e.isShiftDown()) {
                e.consume();
                submitText();
            }
        });

        sendBtn.setOnAction(e -> submitText());

        emojiBtn.setOnAction(e -> toggleDrawer(getEmojiPicker()));
        stickerBtn.setOnAction(e -> toggleDrawer(getStickerPicker()));
        attachBtn.setOnAction(e -> toggleDrawer(getAttachmentTray()));
        micBtn.setOnAction(e -> toggleDrawer(getVoiceRecorderBar()));
    }

    private void submitText() {
        String text = textField.getText();
        if (text != null && !text.trim().isEmpty()) {
            String msg = text.trim();
            // Reset ngầm trước khi clear để không gửi TYPING_STOP thừa trước gói SEND_DM/SEND_GROUP_MSG.
            typingIdleTimer.stop();
            typingActive = false;
            lastTypingSentMs = 0L;
            textField.clear();
            closeDrawer();
            if (onSendCallback != null) {
                onSendCallback.accept(msg);
            }
        }
    }

    public void toggleDrawer(Node drawer) {
        if (drawerHost.isVisible() && drawerHost.getChildren().contains(drawer)) {
            closeDrawer();
        } else {
            drawerHost.getChildren().setAll(drawer);
            drawerHost.setVisible(true);
            drawerHost.setManaged(true);
        }
    }

    public void closeDrawer() {
        drawerHost.getChildren().clear();
        drawerHost.setVisible(false);
        drawerHost.setManaged(false);
        if (voiceRecorderBar != null) {
            voiceRecorderBar.stop();
            if (pendingVoiceFile != null) {
                cancelVoiceRecording();
            }
        }
    }

    private EmojiPicker getEmojiPicker() {
        if (emojiPicker == null) {
            emojiPicker = new EmojiPicker();
            emojiPicker.setOnPick(this::insertEmoji);
        }
        return emojiPicker;
    }

    private StickerPicker getStickerPicker() {
        if (stickerPicker == null) {
            stickerPicker = new StickerPicker();
            stickerPicker.setOnPick(sticker -> {
                closeDrawer();
                if (onSendStickerCallback != null) {
                    onSendStickerCallback.accept(sticker);
                }
            });
        }
        return stickerPicker;
    }

    private AttachmentTray getAttachmentTray() {
        if (attachmentTray == null) {
            attachmentTray = new AttachmentTray();
            attachmentTray.setOnAction(action -> {
                closeDrawer();
                chooseAttachment(action);
            });
        }
        return attachmentTray;
    }

    private void chooseAttachment(String action) {
        if ("camera".equalsIgnoreCase(action)) {
            ToastLayer.show(Toast.Kind.INFO, "Camera", "Camera capture will be added with the media engine");
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("image".equalsIgnoreCase(action) ? "Choose image" : "Choose file");
        if ("image".equalsIgnoreCase(action)) {
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg", "*.gif", "*.webp"));
        } else {
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("All files", "*.*"));
        }
        File file = chooser.showOpenDialog(getScene() == null ? null : getScene().getWindow());
        if (file != null && onAttachCallback != null) {
            onAttachCallback.accept(file);
        }
    }

    private VoiceRecorderBar getVoiceRecorderBar() {
        if (voiceRecorderBar == null) {
            voiceRecorderBar = new VoiceRecorderBar();
            voiceRecorderBar.setOnCancel(() -> {
                cancelVoiceRecording();
                closeDrawer();
            });
            voiceRecorderBar.setOnComplete(() -> {
                finishVoiceRecording();
                closeDrawer();
            });
        }
        startVoiceRecording();
        voiceRecorderBar.start();
        return voiceRecorderBar;
    }

    private void startVoiceRecording() {
        pendingVoiceFile = FileStore.voiceDir()
                .resolve("voice-" + System.currentTimeMillis() + ".wav").toFile();
        voiceRecorder.start(pendingVoiceFile, level -> { }, file -> { },
                error -> ToastLayer.show(Toast.Kind.ERROR, "Microphone", error));
    }

    private void finishVoiceRecording() {
        voiceRecorder.stop();
        File file = pendingVoiceFile;
        pendingVoiceFile = null;
        if (file != null && file.exists() && file.length() > 44) {
            if (onVoiceCallback != null) {
                onVoiceCallback.accept(file);
            }
        } else {
            ToastLayer.show(Toast.Kind.ERROR, "Voice", "Recording is empty — check your microphone");
        }
    }

    private void cancelVoiceRecording() {
        voiceRecorder.cancel();
        if (pendingVoiceFile != null) {
            pendingVoiceFile.delete();
            pendingVoiceFile = null;
        }
    }
}
