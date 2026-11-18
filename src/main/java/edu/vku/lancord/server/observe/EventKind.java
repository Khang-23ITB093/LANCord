package edu.vku.lancord.server.observe;

import java.util.List;

/**
 * Loại hoạt động mà server console hiển thị.
 * Mỗi loại thuộc một nhóm (dùng cho ô lọc trên UI) và có nhãn tiếng Việt.
 */
public enum EventKind {
    SERVER_START("Hệ thống", "Khởi động"),
    SERVER_STOP("Hệ thống", "Dừng server"),
    SERVER_ERROR("Lỗi", "Lỗi server"),

    CLIENT_CONNECT("Kết nối", "Kết nối"),
    CLIENT_DISCONNECT("Kết nối", "Ngắt kết nối"),

    LOGIN_OK("Đăng nhập", "Đăng nhập"),
    LOGIN_FAIL("Đăng nhập", "Đăng nhập thất bại"),
    REGISTER_OK("Đăng nhập", "Đăng ký"),
    REGISTER_FAIL("Đăng nhập", "Đăng ký thất bại"),
    SESSION_REPLACED("Đăng nhập", "Thay phiên cũ"),

    CHAT_DM("Tin nhắn", "Tin nhắn riêng"),
    CHAT_GROUP("Tin nhắn", "Tin nhắn nhóm"),
    HISTORY_LOAD("Tin nhắn", "Tải lịch sử"),

    FILE_UPLOAD_START("File", "Bắt đầu upload"),
    FILE_UPLOAD_DONE("File", "Upload xong"),
    FILE_DOWNLOAD("File", "Tải file"),

    LIVE_START("Gọi & Live", "Bắt đầu live"),
    LIVE_STOP("Gọi & Live", "Kết thúc live"),
    CALL_REQUEST("Gọi & Live", "Gọi"),
    CALL_ACCEPT("Gọi & Live", "Nhận cuộc gọi"),
    CALL_REJECT("Gọi & Live", "Từ chối cuộc gọi"),

    UNKNOWN_MESSAGE("Lỗi", "Message lạ"),
    SEND_FAIL("Lỗi", "Gửi thất bại"),
    INTERNAL_ERROR("Lỗi", "Lỗi xử lý");

    /** Nhóm hiển thị trong ô lọc — "Tất cả" luôn đứng đầu. */
    public static final List<String> GROUPS = List.of(
            "Tất cả", "Hệ thống", "Kết nối", "Đăng nhập", "Tin nhắn", "File", "Gọi & Live", "Lỗi");

    private final String group;
    private final String label;

    EventKind(String group, String label) {
        this.group = group;
        this.label = label;
    }

    public String getGroup() {
        return group;
    }

    public String getLabel() {
        return label;
    }
}
