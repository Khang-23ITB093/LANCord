package edu.vku.lancord.server.ui;

import edu.vku.lancord.server.observe.EventKind;
import edu.vku.lancord.server.observe.ServerEvent;
import javafx.scene.control.Label;

import java.util.List;

/**
 * Thanh trạng thái dưới cùng: đếm sự kiện theo nhóm, thời gian chạy và số sự kiện bị bỏ.
 * Chỉ gọi từ FX thread.
 */
public class StatusBarView {

    private final Label countersLabel;
    private final Label uptimeLabel;
    private final Label droppedLabel;

    private int logins;
    private int messages;
    private int calls;
    private int lives;
    private int files;
    private int errors;

    public StatusBarView(Label countersLabel, Label uptimeLabel, Label droppedLabel) {
        this.countersLabel = countersLabel;
        this.uptimeLabel = uptimeLabel;
        this.droppedLabel = droppedLabel;
        updateCounters();
    }

    /** Cộng dồn một lô sự kiện vừa hiện trên bảng. */
    public void accept(List<ServerEvent> batch) {
        if (batch.isEmpty()) {
            return;
        }
        for (ServerEvent event : batch) {
            count(event.kind());
        }
        updateCounters();
    }

    private void count(EventKind kind) {
        switch (kind) {
            case LOGIN_OK:
            case REGISTER_OK:
                logins++;
                break;
            case CHAT_DM:
            case CHAT_GROUP:
                messages++;
                break;
            case CALL_REQUEST:
                calls++;
                break;
            case LIVE_START:
                lives++;
                break;
            case FILE_UPLOAD_DONE:
                files++;
                break;
            case LOGIN_FAIL:
            case REGISTER_FAIL:
            case SERVER_ERROR:
            case INTERNAL_ERROR:
            case SEND_FAIL:
            case UNKNOWN_MESSAGE:
                errors++;
                break;
            default:
                break;
        }
    }

    private void updateCounters() {
        countersLabel.setText(logins + " đăng nhập · " + messages + " tin nhắn · " + calls
                + " cuộc gọi · " + lives + " live · " + files + " file · " + errors + " lỗi");
    }

    /** {@code startedAt} = 0 nghĩa là server đang dừng. */
    public void setUptime(long startedAtMs) {
        if (startedAtMs <= 0) {
            uptimeLabel.setText("—");
            return;
        }
        long seconds = Math.max(0, (System.currentTimeMillis() - startedAtMs) / 1000);
        long hours = seconds / 3600;
        long minutes = (seconds % 3600) / 60;
        long secs = seconds % 60;
        uptimeLabel.setText(String.format("%02d:%02d:%02d", hours, minutes, secs));
    }

    public void setDropped(long dropped) {
        droppedLabel.setText("bỏ " + dropped);
    }
}
