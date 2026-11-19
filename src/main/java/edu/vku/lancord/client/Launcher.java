package edu.vku.lancord.client;

/**
 * Điểm vào tổng hợp (Non-JavaFX Application launcher) cho Fat JAR.
 * <p>
 * Lớp này KHÔNG kế thừa {@code javafx.application.Application}, giúp ứng dụng
 * có thể khởi chạy trực tiếp qua {@code java -jar target\LANCord.jar} mà không
 * bị lỗi mô-đun JavaFX trên Java 17+.
 * <ul>
 *   <li>{@code server} — Mở Server Console.</li>
 *   <li>{@code v2} / {@code client-v2} / {@code --ui-v2} — Mở Client UI v2 (Zalo Light).</li>
 *   <li>Không đối số — Mặc định mở Client UI v1 (hoặc UI v2 nếu có -Dlancord.ui=v2).</li>
 * </ul>
 */
public class Launcher {
    public static void main(String[] args) {
        if (args.length > 0 && "server".equalsIgnoreCase(args[0])) {
            edu.vku.lancord.server.ServerMain.main(args);
            return;
        }

        boolean isV2 = "v2".equalsIgnoreCase(System.getProperty("lancord.ui"));
        if (args.length > 0) {
            String first = args[0].toLowerCase();
            if ("v2".equals(first) || "client-v2".equals(first) || "ui-v2".equals(first) || "--ui-v2".equals(first) || "--v2".equals(first)) {
                isV2 = true;
            }
        }

        if (isV2) {
            System.setProperty("lancord.ui", "v2");
            ClientV2App.main(args);
        } else {
            ClientMain.main(args);
        }
    }
}
