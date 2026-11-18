package edu.vku.lancord.server.ui;

import atlantafx.base.theme.PrimerDark;
import edu.vku.lancord.server.core.ServerRuntime;
import edu.vku.lancord.server.observe.ServerEventBus;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Cửa sổ giám sát server (JavaFX + FXML).
 * <p>
 * Đóng cửa sổ = dừng server và thoát; toàn bộ vòng đời server nằm trong
 * {@link ServerConsoleController} để mỗi lần Start/Stop không tạo thêm tài nguyên.
 */
public class ServerConsoleApp extends Application {

    private static int initialPort = ServerRuntime.DEFAULT_PORT;
    private static boolean portExplicit;
    private static boolean databaseReady;
    /** True khi cửa sổ đã dựng xong; nếu FXML lỗi, JavaFX chỉ log rồi thoát nên cần cờ này để fallback. */
    private static volatile boolean started;

    private ServerConsoleController controller;

    /**
     * Gọi từ {@code ServerMain} (không phải FX thread). Trả về khi cửa sổ đóng.
     *
     * @return true nếu cửa sổ đã mở được; false nếu khởi tạo thất bại (FXML lỗi, toolkit lỗi)
     */
    public static boolean open(int port, boolean portFromCommandLine, boolean dbReady) {
        initialPort = port;
        portExplicit = portFromCommandLine;
        databaseReady = dbReady;
        // Cửa sổ là nơi hiện log → không in trùng ra console.
        ServerEventBus.setMirrorToConsole(false);
        Application.launch(ServerConsoleApp.class);
        return started;
    }

    public static int getInitialPort() {
        return initialPort;
    }

    /** True khi port đến từ {@code --port} hoặc {@code LANCORD_PORT} (không ghi đè bằng giá trị nhớ). */
    public static boolean isPortExplicit() {
        return portExplicit;
    }

    public static boolean isDatabaseReady() {
        return databaseReady;
    }

    @Override
    public void start(Stage stage) throws Exception {
        Application.setUserAgentStylesheet(new PrimerDark().getUserAgentStylesheet());

        FXMLLoader loader = new FXMLLoader(ServerConsoleApp.class.getResource("server-console.fxml"));
        Parent root = loader.load();
        controller = loader.getController();

        stage.setTitle("LANCord Server Console");
        stage.setScene(new Scene(root, 1120, 700));
        stage.setOnCloseRequest(event -> controller.shutdown());
        stage.show();
        started = true;
    }

    @Override
    public void stop() {
        if (controller != null) {
            controller.shutdown();
        }
    }
}
