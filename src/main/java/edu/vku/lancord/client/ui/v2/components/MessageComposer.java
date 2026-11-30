package edu.vku.lancord.client.ui.v2.components;

import edu.vku.lancord.client.media.VoiceRecorder;
import edu.vku.lancord.client.ui.v2.app.FileStore;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.stage.FileChooser;
import javafx.util.Duration;

import java.io.File;
import java.io.IOException;
import java.util.function.Consumer;

public class MessageComposer extends VBox {
    private static final double BASE_EDITOR_HEIGHT = 38.0;
    private static final double LINE_HEIGHT = 21.0;
    private static final int MAX_VISIBLE_LINES = 6;
    private static final double MAX_EDITOR_HEIGHT = BASE_EDITOR_HEIGHT + (MAX_VISIBLE_LINES - 1) * LINE_HEIGHT;

    @FXML private StackPane drawerHost;
    @FXML private VBox inputBar;
    @FXML private HBox toolbarBox;
    @FXML private IconButton emojiBtn;
    @FXML private IconButton stickerBtn;
    @FXML private IconButton attachBtn;
    @FXML private IconButton micBtn;
    @FXML private StackPane editorHost;
    @FXML private TextArea textArea;
    @FXML private Label placeholderLabel;
    @FXML private Pane overlayClipPane;
    @FXML private TextFlow emojiOverlayFlow;
    @FXML private Label hintLabel;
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

        stickerBtn.setIcon("crown", 18.0);
        attachBtn.setIcon("paperclip", 19.0);
        micBtn.setIcon("mic", 19.0);
        emojiBtn.setIcon("smile", 20.0);
        sendBtn.setGraphic(Icon.of("send", 15.0, Color.WHITE));
        sendBtn.setDisable(true);
        sendBtn.setOpacity(0.5);

        Tooltip.install(stickerBtn, new Tooltip("Gửi sticker"));
        Tooltip.install(attachBtn, new Tooltip("Đính kèm tệp / ảnh"));
        Tooltip.install(micBtn, new Tooltip("Ghi âm tin nhắn thoại"));
        Tooltip.install(emojiBtn, new Tooltip("Chọn emoji"));
        Tooltip.install(sendBtn, new Tooltip("Gửi (Enter)"));

        setupOverlaySync();
        setupInteractions();
        setMinHeight(USE_PREF_SIZE);
    }

    public void setPlaceholder(String text) {
        if (placeholderLabel != null) {
            placeholderLabel.setText(text != null ? text : "");
        }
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
        if (emoji == null) {
            return;
        }
        int caret = textArea.getCaretPosition();
        textArea.insertText(caret, emoji);
        textArea.requestFocus();
    }

    private void setupOverlaySync() {
        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(overlayClipPane.widthProperty());
        clip.heightProperty().bind(overlayClipPane.heightProperty());
        overlayClipPane.setClip(clip);

        overlayClipPane.minWidthProperty().bind(textArea.widthProperty());
        overlayClipPane.prefWidthProperty().bind(textArea.widthProperty());
        overlayClipPane.maxWidthProperty().bind(textArea.widthProperty());
        overlayClipPane.minHeightProperty().bind(textArea.heightProperty());
        overlayClipPane.prefHeightProperty().bind(textArea.heightProperty());
        overlayClipPane.maxHeightProperty().bind(textArea.heightProperty());

        emojiOverlayFlow.prefWidthProperty().bind(overlayClipPane.widthProperty());
        emojiOverlayFlow.translateYProperty().bind(textArea.scrollTopProperty().negate());

        overlayClipPane.widthProperty().addListener((obs, ov, nv) -> Platform.runLater(this::updateEditorHeight));
        textArea.skinProperty().addListener((obs, ov, nv) -> Platform.runLater(this::syncTextAreaSkinHooks));
    }

    private void syncTextAreaSkinHooks() {
        Node spNode = textArea.lookup(".scroll-pane");
        if (spNode instanceof ScrollPane sp) {
            sp.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            boolean scrollable = countExplicitLines(textArea.getText()) > MAX_VISIBLE_LINES;
            sp.setVbarPolicy(scrollable
                    ? ScrollPane.ScrollBarPolicy.AS_NEEDED
                    : ScrollPane.ScrollBarPolicy.NEVER);
        }
        // Bảo đảm node .text của TextArea ẩn bằng opacity=0 (không chạm .textFill để giữ nguyên caret nhấp nháy)
        for (Node n : textArea.lookupAll(".text")) {
            if (n instanceof Text t) {
                t.setOpacity(0.0);
            }
        }
        Region content = (Region) textArea.lookup(".content");
        if (content != null) {
            double contentW = content.getWidth();
            if (contentW > 20.0) {
                emojiOverlayFlow.setMaxWidth(contentW);
            }
        }
    }

    private void renderOverlay(String text) {
        if (emojiOverlayFlow == null) {
            return;
        }
        emojiOverlayFlow.getChildren().clear();
        boolean empty = text == null || text.isEmpty();
        if (placeholderLabel != null) {
            placeholderLabel.setVisible(empty);
        }
        if (empty) {
            return;
        }

        Font editorFont = resolveEditorFont();
        Text metricsSample = new Text("Ág");
        metricsSample.setFont(editorFont);
        double lineHeight = metricsSample.getLayoutBounds().getHeight();
        double textBaseline = metricsSample.getBaselineOffset();

        StringBuilder buffer = new StringBuilder();
        StringBuilder currentLineText = new StringBuilder();
        for (int i = 0; i < text.length(); ) {
            int cp = text.codePointAt(i);
            int charCount = Character.charCount(cp);
            if (cp == '\n') {
                buffer.append('\n');
                emojiOverlayFlow.getChildren().add(makeOverlayText(buffer.toString(), editorFont));
                buffer.setLength(0);
                currentLineText.setLength(0);
                i += charCount;
                continue;
            }
            if (cp == 0xFE0F) {
                buffer.append(text, i, i + charCount);
                currentLineText.append(text, i, i + charCount);
                i += charCount;
                continue;
            }
            String token = text.substring(i, i + charCount);
            Image img = cp > 0xFF ? EmojiRenderer.getImage(token) : null;
            if (img != null) {
                if (!buffer.isEmpty()) {
                    emojiOverlayFlow.getChildren().add(makeOverlayText(buffer.toString(), editorFont));
                    buffer.setLength(0);
                }
                String rawWithSelector = token;
                int nextIdx = i + charCount;
                if (nextIdx < text.length() && text.codePointAt(nextIdx) == 0xFE0F) {
                    int selLen = Character.charCount(0xFE0F);
                    rawWithSelector = text.substring(i, nextIdx + selLen);
                    i = nextIdx + selLen;
                } else {
                    i = nextIdx;
                }
                double beforeW = measureTextWidth(currentLineText.toString(), editorFont);
                currentLineText.append(rawWithSelector);
                double afterW = measureTextWidth(currentLineText.toString(), editorFont);
                double advanceWidth = Math.max(1.0, afterW - beforeW);
                emojiOverlayFlow.getChildren().add(
                        makeOverlayEmojiNode(img, advanceWidth, lineHeight, textBaseline));
            } else {
                buffer.append(token);
                currentLineText.append(token);
                i += charCount;
            }
        }
        if (!buffer.isEmpty()) {
            emojiOverlayFlow.getChildren().add(makeOverlayText(buffer.toString(), editorFont));
        }
    }

    private double measureTextWidth(String s, Font font) {
        if (s == null || s.isEmpty()) {
            return 0.0;
        }
        Text probe = new Text(s);
        probe.setFont(font);
        return probe.getLayoutBounds().getWidth();
    }

    private Font resolveEditorFont() {
        Node textNode = textArea.lookup(".content .text");
        if (textNode instanceof Text t && t.getFont() != null) {
            return t.getFont();
        }
        Font f = textArea.getFont();
        if (f != null && Math.abs(f.getSize() - 14.0) < 0.5) {
            return f;
        }
        return Font.font("Be Vietnam Pro", 14.0);
    }

    private Text makeOverlayText(String s, Font font) {
        Text t = new Text(s);
        t.setFont(font);
        t.setFill(Color.web("#111827"));
        return t;
    }

    private Node makeOverlayEmojiNode(Image img, double advanceWidth, double lineHeight, double textBaseline) {
        double iconSize = Math.min(16.0, advanceWidth);

        ImageView iv = new ImageView(img);
        iv.setFitWidth(iconSize);
        iv.setFitHeight(iconSize);
        iv.setPreserveRatio(true);
        iv.setSmooth(true);

        StackPane box = new StackPane(iv) {
            @Override
            public double getBaselineOffset() {
                return textBaseline;
            }
        };
        box.setAlignment(Pos.CENTER);
        box.setMinSize(advanceWidth, lineHeight);
        box.setPrefSize(advanceWidth, lineHeight);
        box.setMaxSize(advanceWidth, lineHeight);
        return box;
    }

    private void updateEditorHeight() {
        int lines = countExplicitLines(textArea.getText());
        int clampedLines = Math.max(1, Math.min(MAX_VISIBLE_LINES, lines));
        double target = BASE_EDITOR_HEIGHT + (clampedLines - 1) * LINE_HEIGHT;
        textArea.setPrefHeight(target);
        textArea.setMinHeight(target);
        textArea.setMaxHeight(target);

        if (lines <= MAX_VISIBLE_LINES && textArea.getScrollTop() != 0.0) {
            textArea.setScrollTop(0.0);
        }
        syncTextAreaSkinHooks();
        requestLayout();
    }

    private int countExplicitLines(String text) {
        if (text == null || text.isEmpty()) {
            return 1;
        }
        int lines = 1;
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == '\n') {
                lines++;
            }
        }
        return lines;
    }

    private void setupInteractions() {
        typingIdleTimer.setOnFinished(e -> stopTypingNow());

        textArea.textProperty().addListener((obs, oldVal, newVal) -> {
            boolean hasText = (newVal != null && !newVal.trim().isEmpty());
            sendBtn.setDisable(!hasText);
            sendBtn.setOpacity(hasText ? 1.0 : 0.45);

            renderOverlay(newVal);
            Platform.runLater(this::updateEditorHeight);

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

        textArea.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ENTER) {
                e.consume();
                if (e.isShiftDown() || e.isControlDown()) {
                    int pos = textArea.getCaretPosition();
                    textArea.insertText(pos, "\n");
                } else {
                    submitText();
                }
            }
        });

        sendBtn.setOnAction(e -> submitText());

        emojiBtn.setOnAction(e -> toggleDrawer(getEmojiPicker()));
        stickerBtn.setOnAction(e -> toggleDrawer(getStickerPicker()));
        attachBtn.setOnAction(e -> toggleDrawer(getAttachmentTray()));
        micBtn.setOnAction(e -> toggleDrawer(getVoiceRecorderBar()));
    }

    private void submitText() {
        String text = textArea.getText();
        if (text != null && !text.trim().isEmpty()) {
            String msg = text.trim();
            typingIdleTimer.stop();
            typingActive = false;
            lastTypingSentMs = 0L;
            textArea.clear();
            closeDrawer();
            if (onSendCallback != null) {
                onSendCallback.accept(msg);
            }
        }
    }

    public TextArea getTextAreaForTest() {
        return textArea;
    }

    public TextFlow getEmojiOverlayForTest() {
        return emojiOverlayFlow;
    }

    public VBox getInputBarForTest() {
        return inputBar;
    }

    public void layoutNowForTest() {
        renderOverlay(textArea.getText());
        updateEditorHeight();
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
