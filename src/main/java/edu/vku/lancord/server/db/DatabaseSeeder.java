package edu.vku.lancord.server.db;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.Statement;

public class DatabaseSeeder {

    public static boolean runSeed() {
        System.out.println("[DatabaseSeeder] Đang kết nối MySQL và nạp dữ liệu mẫu (seed_lancord_data.sql)...");
        try (InputStream is = DatabaseSeeder.class.getResourceAsStream("/migration/seed_lancord_data.sql")) {
            if (is == null) {
                System.err.println("[DatabaseSeeder] Không tìm thấy resource /migration/seed_lancord_data.sql");
                return false;
            }
            Connection conn = DatabaseManager.getConnection();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                StringBuilder sb = new StringBuilder();
                String line;
                int count = 0;
                while ((line = reader.readLine()) != null) {
                    String trimmed = line.trim();
                    if (trimmed.startsWith("--") || trimmed.isEmpty()) {
                        continue;
                    }
                    sb.append(line).append("\n");
                    if (trimmed.endsWith(";")) {
                        String sql = sb.toString().trim();
                        if (sql.endsWith(";")) {
                            sql = sql.substring(0, sql.length() - 1).trim();
                        }
                        if (!sql.isEmpty()) {
                            try (Statement stmt = conn.createStatement()) {
                                stmt.execute(sql);
                                count++;
                            }
                        }
                        sb.setLength(0);
                    }
                }
                System.out.println("[DatabaseSeeder] Nạp dữ liệu mẫu thành công (" + count + " câu lệnh SQL đã thực thi)!");
                return true;
            }
        } catch (Exception e) {
            System.err.println("[DatabaseSeeder] Lỗi khi nạp dữ liệu: " + e.getMessage());
            return false;
        }
    }
}
