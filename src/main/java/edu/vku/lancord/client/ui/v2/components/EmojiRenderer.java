package edu.vku.lancord.client.ui.v2.components;

import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;

import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Hiển thị Emoji có màu từ bộ Google Noto Emoji PNG cục bộ
 * ({@code /edu/vku/lancord/client/ui/v2/emoji/emoji_u<hex>.png}), tránh lỗi emoji trắng đen của JavaFX trên Windows.
 */
public final class EmojiRenderer {

    private static final String EMOJI_BASE = "/edu/vku/lancord/client/ui/v2/emoji/emoji_u";
    private static final Map<String, Image> CACHE = new ConcurrentHashMap<>();
    private static final Image MISSING = new Image("data:image/gif;base64,R0lGODlhAQABAIAAAAAAAP///yH5BAEAAAAALAAAAAABAAEAAAIBRAA7");

    private EmojiRenderer() {
    }

    public static Node nodeFor(String emoji, double size) {
        Image img = getImage(emoji);
        if (img != null) {
            ImageView iv = new ImageView(img);
            iv.setFitWidth(size);
            iv.setFitHeight(size);
            iv.setPreserveRatio(true);
            iv.setSmooth(true);
            return iv;
        }
        Label fallback = new Label(emoji != null ? emoji : "");
        fallback.setStyle("-fx-font-size: " + Math.max(12, (int) (size * 0.85)) + "px;");
        return fallback;
    }

    public static boolean containsSupportedEmoji(String text) {
        if (text == null || text.isEmpty()) {
            return false;
        }
        for (int i = 0; i < text.length(); ) {
            int cp = text.codePointAt(i);
            int next = i + Character.charCount(cp);
            if (cp > 0xFF) {
                String single = text.substring(i, next);
                if (getImage(single) != null) {
                    return true;
                }
            }
            i = next;
        }
        return false;
    }

    public static TextFlow buildRichTextFlow(String text, String textStyleClass, double emojiSize) {
        TextFlow flow = new TextFlow();
        StringBuilder buffer = new StringBuilder();
        for (int i = 0; i < text.length(); ) {
            int cp = text.codePointAt(i);
            int charCount = Character.charCount(cp);
            if (cp == 0xFE0F) {
                i += charCount;
                continue;
            }
            String token = text.substring(i, i + charCount);
            Image img = cp > 0xFF ? getImage(token) : null;
            if (img != null) {
                if (!buffer.isEmpty()) {
                    flow.getChildren().add(makeText(buffer.toString(), textStyleClass));
                    buffer.setLength(0);
                }
                ImageView iv = new ImageView(img);
                iv.setFitWidth(emojiSize);
                iv.setFitHeight(emojiSize);
                iv.setPreserveRatio(true);
                iv.setSmooth(true);
                flow.getChildren().add(iv);
            } else {
                buffer.append(token);
            }
            i += charCount;
        }
        if (!buffer.isEmpty()) {
            flow.getChildren().add(makeText(buffer.toString(), textStyleClass));
        }
        return flow;
    }

    private static Text makeText(String s, String styleClass) {
        Text t = new Text(s);
        if (styleClass != null && !styleClass.isBlank()) {
            t.getStyleClass().add(styleClass);
        }
        return t;
    }

    public static Image getImage(String emoji) {
        if (emoji == null || emoji.isEmpty()) {
            return null;
        }
        String key = toHexKey(emoji);
        if (key.isEmpty()) {
            return null;
        }
        Image cached = CACHE.computeIfAbsent(key, k -> {
            String path = EMOJI_BASE + k + ".png";
            try (InputStream in = EmojiRenderer.class.getResourceAsStream(path)) {
                if (in != null) {
                    Image loaded = new Image(in);
                    if (!loaded.isError()) {
                        return loaded;
                    }
                }
            } catch (Exception ignored) {
            }
            return MISSING;
        });
        return cached == MISSING ? null : cached;
    }

    private static String toHexKey(String emoji) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < emoji.length(); ) {
            int cp = emoji.codePointAt(i);
            i += Character.charCount(cp);
            if (cp == 0xFE0F) {
                continue;
            }
            if (!sb.isEmpty()) {
                sb.append('_');
            }
            sb.append(Integer.toHexString(cp));
        }
        return sb.toString();
    }
}
