package edu.vku.lancord.client.ui.v2.app;

import java.util.prefs.Preferences;

/**
 * Cấu hình server dùng chung cho mọi màn hình auth (một nguồn duy nhất thay vì mỗi
 * controller tự đọc Preferences với key riêng).
 */
public final class ServerConfig {

    private static final String PREF_IP = "lancord_server_ip";
    private static final String PREF_PORT = "lancord_server_port";
    private static final String PREF_REMEMBER = "lancord_remember_user";
    private static final String DEFAULT_IP = "127.0.0.1";
    private static final int DEFAULT_PORT = 8888;

    private static final Preferences PREFS = Preferences.userNodeForPackage(ServerConfig.class);

    private ServerConfig() {
    }

    public static String getHost() {
        String ip = PREFS.get(PREF_IP, DEFAULT_IP);
        return ip == null || ip.isBlank() ? DEFAULT_IP : ip.trim();
    }

    public static void setHost(String host) {
        if (host != null && !host.isBlank()) {
            PREFS.put(PREF_IP, host.trim());
        }
    }

    public static int getPort() {
        int port = PREFS.getInt(PREF_PORT, DEFAULT_PORT);
        return port > 0 ? port : DEFAULT_PORT;
    }

    public static void setPort(int port) {
        if (port > 0) {
            PREFS.putInt(PREF_PORT, port);
        }
    }

    public static String getRememberedUser() {
        String u = PREFS.get(PREF_REMEMBER, "");
        return u == null ? "" : u;
    }

    public static void rememberUser(String username) {
        if (username != null && !username.isBlank()) {
            PREFS.put(PREF_REMEMBER, username.trim());
        }
    }

    /** Đọc port từ ô nhập; trả -1 nếu không hợp lệ. */
    public static int parsePort(String raw) {
        if (raw == null || raw.isBlank()) {
            return DEFAULT_PORT;
        }
        try {
            int port = Integer.parseInt(raw.trim());
            return (port >= 1024 && port <= 65535) ? port : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    public static int defaultPort() {
        return DEFAULT_PORT;
    }
}
