package edu.vku.lancord.server.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseManager {
    // Đọc từ biến môi trường, giữ default cho máy dev. Không hard-code mật khẩu thật trong code.
    private static final String URL = env("LANCORD_DB_URL",
            "jdbc:mysql://localhost:3306/lancord?allowPublicKeyRetrieval=true&useSSL=false");
    private static final String USER = env("LANCORD_DB_USER", "root");
    private static final String PASSWORD = env("LANCORD_DB_PASSWORD", "");

    /** Kiểm tra connection còn sống tối đa 1 lần mỗi 30s để không ping DB theo từng query. */
    private static final long CHECK_INTERVAL_MS = 30_000;

    private static Connection connection;
    private static long lastCheckAt = 0;

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        return (value == null || value.isBlank()) ? fallback : value;
    }

    /**
     * Một Connection dùng chung cho mọi ClientHandler: tạo lười + có khoá,
     * và tự tạo lại khi MySQL restart/timeout thay vì chết vĩnh viễn giữa buổi demo.
     */
    public static synchronized Connection getConnection() throws SQLException {
        if (connection != null) {
            if (System.currentTimeMillis() - lastCheckAt < CHECK_INTERVAL_MS) {
                return connection;
            }
            boolean alive;
            try {
                alive = !connection.isClosed() && connection.isValid(2);
            } catch (SQLException e) {
                alive = false;
            }
            if (alive) {
                lastCheckAt = System.currentTimeMillis();
                return connection;
            }
            closeQuietly();
        }

        loadDriver();
        try {
            connection = DriverManager.getConnection(URL, USER, PASSWORD);
            lastCheckAt = System.currentTimeMillis();
            System.out.println("[DB] Đã kết nối MySQL.");
            return connection;
        } catch (SQLException e) {
            connection = null;
            System.err.println("[DB] Kết nối thất bại: " + e.getMessage()
                    + " — kiểm tra MySQL đang chạy và biến LANCORD_DB_URL / LANCORD_DB_USER / LANCORD_DB_PASSWORD.");
            throw e;
        }
    }

    private static void loadDriver() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("Không nạp được MySQL JDBC driver (thiếu mysql-connector-j?)", e);
        }
    }

    private static void closeQuietly() {
        try {
            connection.close();
        } catch (SQLException e) {
            System.err.println("[DB] Lỗi đóng connection cũ: " + e.getMessage());
        }
        connection = null;
        lastCheckAt = 0;
    }
}
