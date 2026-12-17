package edu.vku.lancord.client;

/**
 * Điểm vào tổng hợp (Non-JavaFX Application launcher) cho Fat JAR.
 * <p>
 * Lớp này KHÔNG kế thừa {@code javafx.application.Application}, giúp ứng dụng
 * có thể khởi chạy trực tiếp qua {@code java -jar target\LANCord.jar} mà không
 * bị lỗi mô-đun JavaFX trên Java 17+.
 * <ul>
 *   <li>{@code server} — Mở Server Console.</li>
 *   <li>Mặc định (không đối số hoặc cờ client) — Mở Client UI v2 (Zalo Light).</li>
 * </ul>
 */
public class Launcher {
    public static void main(String[] args) {
        if (System.getProperty("java.net.preferIPv4Stack") == null) {
            System.setProperty("java.net.preferIPv4Stack", "true");
        }
        if (args.length > 0 && "server".equalsIgnoreCase(args[0])) {
            edu.vku.lancord.server.ServerMain.main(args);
            return;
        }

        System.setProperty("lancord.ui", "v2");
        ClientMain.main(args);
    }
}
