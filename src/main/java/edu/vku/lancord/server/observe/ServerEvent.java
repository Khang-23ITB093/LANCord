package edu.vku.lancord.server.observe;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Một dòng hoạt động của server.
 * Bất biến: tạo ra ở thread mạng của {@code ClientHandler}, chỉ được đọc ở FX thread của console.
 */
public record ServerEvent(long timeMillis, EventKind kind, String actor, String detail) {

    private static final DateTimeFormatter CLOCK =
            DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneId.systemDefault());

    public ServerEvent {
        actor = (actor == null || actor.isBlank()) ? "-" : actor;
        detail = detail == null ? "" : detail;
    }

    public static ServerEvent of(EventKind kind, String actor, String detail) {
        return new ServerEvent(System.currentTimeMillis(), kind, actor, detail);
    }

    /** Giờ:phút:giây để hiện ở cột đầu của bảng. */
    public String getTimeText() {
        return CLOCK.format(Instant.ofEpochMilli(timeMillis));
    }

    /** Một dòng cho chế độ console (headless): {@code [12:03:41] Đăng nhập · alice · từ 192.168.1.7}. */
    public String toConsoleLine() {
        StringBuilder line = new StringBuilder();
        line.append('[').append(getTimeText()).append("] ");
        line.append(kind.getLabel()).append(" · ").append(actor);
        if (!detail.isBlank()) {
            line.append(" · ").append(detail);
        }
        return line.toString();
    }
}
