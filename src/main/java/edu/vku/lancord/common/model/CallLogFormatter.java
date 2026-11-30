package edu.vku.lancord.common.model;

/**
 * Chuyển chuỗi log cuộc gọi {@code ::LANCORD_CALL::VIDEO|MISSED|0} thành text gọn hiển thị ở sidebar và thông báo.
 */
public final class CallLogFormatter {
    public static final String PREFIX = "::LANCORD_CALL::";

    private CallLogFormatter() {
    }

    public static boolean isCallLog(String content) {
        return content != null && content.startsWith(PREFIX);
    }

    public static String formatPreview(String content, boolean outgoing) {
        if (!isCallLog(content)) {
            return content == null ? "" : content;
        }
        String[] parts = content.substring(PREFIX.length()).split("\\|");
        boolean video = parts.length > 0 && "VIDEO".equalsIgnoreCase(parts[0]);
        String status = parts.length > 1 ? parts[1].toUpperCase() : "ENDED";
        String icon = video ? "📹 " : "📞 ";

        if ("MISSED".equals(status) || "REJECTED".equals(status)) {
            return icon + (outgoing
                    ? (video ? "Cuộc gọi video nhỡ" : "Cuộc gọi nhỡ")
                    : (video ? "Bạn bị nhỡ cuộc gọi video" : "Bạn bị nhỡ cuộc gọi thoại"));
        }
        if ("CANCELLED".equals(status)) {
            return icon + (outgoing ? "Đã hủy cuộc gọi" : "Bạn bị nhỡ cuộc gọi");
        }
        return icon + (video ? "Cuộc gọi video" : "Cuộc gọi thoại");
    }
}
