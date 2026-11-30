package edu.vku.lancord.server.observe;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Một dòng hoạt động của server.
 * Bất biến: tạo ra ở thread mạng của {@code ClientHandler}, chỉ được đọc ở FX thread của console.
 */
public record ServerEvent(long timeMillis, EventKind kind, String actor, String detail) {

    private static final DateTimeFormatter CLOCK =
            DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneId.systemDefault());

    private static final DateTimeFormatter FULL_CLOCK =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS").withZone(ZoneId.systemDefault());

    public ServerEvent {
        kind = kind == null ? EventKind.INTERNAL_ERROR : kind;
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

    /** Ngày giờ đầy đủ kèm mili-giây dùng cho chi tiết và xuất log. */
    public String getFullTimeText() {
        return FULL_CLOCK.format(Instant.ofEpochMilli(timeMillis));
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

    /** Khối nhiều dòng dễ đọc dùng để hiển thị chi tiết sự kiện trên console. */
    public String toDetailedText() {
        StringBuilder sb = new StringBuilder();
        sb.append("Thời gian: ").append(getFullTimeText()).append('\n');
        sb.append("Loại: ").append(kind.getLabel()).append(" (").append(kind.name()).append(")\n");
        sb.append("Nhóm: ").append(kind.getGroup()).append('\n');
        sb.append("Người dùng: ").append(actor).append('\n');
        sb.append("Chi tiết: ").append(detail.isBlank() ? "-" : detail);
        return sb.toString();
    }

    /** Một dòng chuẩn để xuất/lưu file log (escape xuống dòng). */
    public String toExportLine() {
        String safeActor = actor.replace("\r", "").replace("\n", " ");
        String escapedDetail = detail.replace("\r", "").replace("\n", "\\n");
        return "[" + getFullTimeText() + "] [" + kind.name() + "] [" + kind.getLabel() + "] "
                + safeActor + " | " + escapedDetail;
    }

    /**
     * Khôi phục {@link ServerEvent} từ một dòng trong file log đã xuất hoặc file log bất kỳ.
     * Trả về {@code null} nếu dòng rỗng; luôn fallback an toàn, không ném ngoại lệ.
     */
    public static ServerEvent fromExportLine(String rawLine) {
        if (rawLine == null || rawLine.isBlank()) {
            return null;
        }
        String trimmed = rawLine.trim();

        // 1. Thử parse theo định dạng toExportLine():
        //    [yyyy-MM-dd HH:mm:ss.SSS] [KIND_NAME] [Label] actor | detail
        ServerEvent parsedExport = tryParseExportLine(trimmed);
        if (parsedExport != null) {
            return parsedExport;
        }

        // 2. Thử parse theo định dạng toConsoleLine():
        //    [HH:mm:ss] Label · actor · detail
        ServerEvent parsedConsole = tryParseConsoleLine(trimmed);
        if (parsedConsole != null) {
            return parsedConsole;
        }

        // 3. Fallback cho dòng log bất kỳ (.txt / .log)
        EventKind fallbackKind = inferFallbackKind(trimmed);
        return new ServerEvent(System.currentTimeMillis(), fallbackKind, "-", trimmed);
    }

    /** Khôi phục {@link ServerEvent} từ các cột đã xuất CSV (Thời gian, Hoạt động, Nhóm, Người dùng, Chi tiết). */
    public static ServerEvent fromCsvColumns(String timeText, String kindLabel, String actor, String detail) {
        long millis = parseFullTimestamp(timeText == null ? "" : timeText.trim());
        if (millis < 0) {
            millis = parseShortTimestamp(timeText == null ? "" : timeText.trim());
        }
        if (millis < 0) {
            millis = System.currentTimeMillis();
        }
        EventKind resolvedKind = lookupEventKind(kindLabel);
        if (resolvedKind == null) {
            resolvedKind = inferFallbackKind((kindLabel == null ? "" : kindLabel) + " " + (detail == null ? "" : detail));
        }
        return new ServerEvent(millis, resolvedKind, actor, detail);
    }

    private static ServerEvent tryParseExportLine(String line) {
        if (!line.startsWith("[")) {
            return null;
        }
        int firstClose = line.indexOf("] [");
        if (firstClose <= 1) {
            return null;
        }
        int secondOpen = firstClose + 2;
        int secondClose = line.indexOf("] [", secondOpen);
        if (secondClose <= secondOpen + 1) {
            return null;
        }
        int thirdOpen = secondClose + 2;
        int thirdClose = line.indexOf(']', thirdOpen);
        if (thirdClose <= thirdOpen + 1) {
            return null;
        }

        String timeText = line.substring(1, firstClose).trim();
        String kindText = line.substring(secondOpen + 1, secondClose).trim();
        String labelText = line.substring(thirdOpen + 1, thirdClose).trim();
        String rest = line.substring(thirdClose + 1).trim();

        long millis = parseFullTimestamp(timeText);
        if (millis < 0) {
            return null;
        }

        EventKind resolvedKind = lookupEventKind(kindText);
        if (resolvedKind == null) {
            resolvedKind = lookupEventKind(labelText);
        }
        if (resolvedKind == null) {
            resolvedKind = inferFallbackKind(line);
        }

        String parsedActor = "-";
        String parsedDetail = "";
        int sepIdx = rest.indexOf(" | ");
        if (sepIdx >= 0) {
            parsedActor = rest.substring(0, sepIdx).trim();
            parsedDetail = rest.substring(sepIdx + 3).replace("\\n", "\n");
        } else if (!rest.isEmpty()) {
            parsedActor = rest;
        }
        return new ServerEvent(millis, resolvedKind, parsedActor, parsedDetail);
    }

    private static ServerEvent tryParseConsoleLine(String line) {
        if (!line.startsWith("[")) {
            return null;
        }
        int closeBracket = line.indexOf("] ");
        if (closeBracket <= 1) {
            return null;
        }
        String timeText = line.substring(1, closeBracket).trim();
        long millis = parseShortTimestamp(timeText);
        if (millis < 0) {
            return null;
        }

        String body = line.substring(closeBracket + 2).trim();
        String[] parts = body.split(" · ", 3);
        if (parts.length < 2) {
            return null;
        }

        EventKind resolvedKind = lookupEventKind(parts[0].trim());
        if (resolvedKind == null) {
            resolvedKind = inferFallbackKind(line);
        }
        String parsedActor = parts[1].trim();
        String parsedDetail = parts.length >= 3 ? parts[2] : "";
        return new ServerEvent(millis, resolvedKind, parsedActor, parsedDetail);
    }

    private static long parseFullTimestamp(String text) {
        try {
            LocalDateTime ldt = LocalDateTime.parse(text, FULL_CLOCK);
            return ldt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        } catch (Exception e) {
            return -1L;
        }
    }

    private static long parseShortTimestamp(String text) {
        try {
            LocalTime time = LocalTime.parse(text, CLOCK);
            return LocalDateTime.of(LocalDate.now(), time)
                    .atZone(ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli();
        } catch (Exception e) {
            return -1L;
        }
    }

    private static EventKind lookupEventKind(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        String normalized = token.trim();
        for (EventKind candidate : EventKind.values()) {
            if (candidate.name().equalsIgnoreCase(normalized)
                    || candidate.getLabel().equalsIgnoreCase(normalized)) {
                return candidate;
            }
        }
        return null;
    }

    private static EventKind inferFallbackKind(String line) {
        String lower = line.toLowerCase(Locale.ROOT);
        if (lower.contains("error") || lower.contains("exception")
                || lower.contains("lỗi") || lower.contains("thất bại")) {
            return EventKind.INTERNAL_ERROR;
        }
        return EventKind.SERVER_START;
    }
}
