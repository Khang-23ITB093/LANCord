package edu.vku.lancord.client.ui.v2.components;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import java.io.IOException;

/**
 * Thẻ lịch sử cuộc gọi kiểu Zalo hiển thị trong chat sau khi cuộc gọi kết thúc/nhỡ/từ chối.
 */
public class ChatCallCard extends VBox {
    public static final String PREFIX = "::LANCORD_CALL::";

    @FXML private Label titleLabel;
    @FXML private StackPane iconHost;
    @FXML private Label subtitleLabel;
    @FXML private Button callBackBtn;

    public ChatCallCard() {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/edu/vku/lancord/client/ui/v2/components/chat-call-card.fxml"));
        loader.setRoot(this);
        loader.setController(this);
        try {
            loader.load();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load chat-call-card.fxml", e);
        }
    }

    /**
     * Format payload: {@code ::LANCORD_CALL::VIDEO|ENDED|70} hoặc {@code ::LANCORD_CALL::VOICE|MISSED|0}.
     */
    public static String encode(boolean video, String status, long durationSec) {
        return PREFIX + (video ? "VIDEO" : "VOICE") + "|" + (status == null ? "ENDED" : status) + "|" + Math.max(0, durationSec);
    }

    public static boolean isCallLogPayload(String content) {
        return content != null && content.startsWith(PREFIX);
    }

    public void setCallLog(String rawContent, boolean outgoing, Runnable onCallBack) {
        String[] parts = rawContent != null && rawContent.startsWith(PREFIX)
                ? rawContent.substring(PREFIX.length()).split("\\|")
                : new String[]{"VOICE", "ENDED", "0"};

        boolean video = parts.length > 0 && "VIDEO".equalsIgnoreCase(parts[0]);
        String status = parts.length > 1 ? parts[1].toUpperCase() : "ENDED";
        long durationSec = 0;
        if (parts.length > 2) {
            try {
                durationSec = Long.parseLong(parts[2]);
            } catch (NumberFormatException ignored) {
            }
        }

        boolean missedOrRejected = "MISSED".equals(status) || "REJECTED".equals(status) || "CANCELLED".equals(status);

        if (missedOrRejected) {
            String title;
            if ("CANCELLED".equals(status)) {
                title = outgoing ? "Đã hủy cuộc gọi" : "Bạn bị nhỡ";
            } else {
                title = outgoing ? "Cuộc gọi nhỡ" : "Bạn bị nhỡ";
            }
            titleLabel.setText(title);
            titleLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: 700; -fx-text-fill: #DC2626;");
            iconHost.getChildren().setAll(Icon.of(video ? "video-off" : "phone-missed", 16.0, Color.web("#DC2626")));
            subtitleLabel.setText(video ? "Cuộc gọi video" : "Cuộc gọi thoại");
        } else {
            String dir = outgoing ? "đi" : "đến";
            String typeName = video ? "video" : "thoại";
            titleLabel.setText("Cuộc gọi " + typeName + " " + dir);
            titleLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: 700; -fx-text-fill: -zc-ink;");
            iconHost.getChildren().setAll(Icon.of(video ? "video" : "phone", 16.0, Color.web("#10B981")));
            subtitleLabel.setText(formatVietnameseDuration(durationSec));
        }

        callBackBtn.setOnAction(e -> {
            if (onCallBack != null) {
                onCallBack.run();
            }
        });
    }

    private static String formatVietnameseDuration(long totalSec) {
        long min = totalSec / 60;
        long sec = totalSec % 60;
        return min + " phút " + sec + " giây";
    }
}
