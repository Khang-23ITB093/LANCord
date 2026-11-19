package edu.vku.lancord.client.ui.v2.app;

import edu.vku.lancord.client.network.TCPConnection;
import edu.vku.lancord.client.ui.v2.net.NetworkBackend;
import edu.vku.lancord.client.ui.v2.state.AppState;
import javafx.application.Platform;

import java.io.IOException;
import java.util.function.Consumer;

/**
 * Giữ kết nối TCP của client v2: mở socket (có timeout), gắn {@link NetworkBackend}
 * và đẩy sự kiện mất kết nối lên {@link AppState}.
 *
 * <p>Mọi callback trả về trên JavaFX Application Thread.</p>
 */
public final class ConnectionManager {

    private static final int CONNECT_TIMEOUT_MS = 5000;

    private static TCPConnection connection;
    private static String lastError;

    private ConnectionManager() {
    }

    public static TCPConnection connection() {
        return connection;
    }

    public static String getLastError() {
        return lastError;
    }

    /**
     * Kết nối (hoặc tái sử dụng kết nối đang mở) rồi gắn backend.
     * Chạy socket connect ở thread nền; callback về FX thread.
     */
    public static void connectAsync(String host, int port,
                                    Runnable onConnected,
                                    Consumer<String> onError) {
        if (connection != null && connection.isConnected()) {
            installBackend(connection);
            runOnFx(onConnected);
            return;
        }

        Thread worker = new Thread(() -> {
            try {
                TCPConnection conn = new TCPConnection();
                conn.connect(host, port, CONNECT_TIMEOUT_MS);
                Platform.runLater(() -> {
                    connection = conn;
                    lastError = null;
                    AppState.getInstance().setDisconnected(false);
                    installBackend(conn);
                    if (onConnected != null) {
                        onConnected.run();
                    }
                });
            } catch (IOException e) {
                lastError = "Không kết nối được " + host + ":" + port + " — " + e.getMessage();
                Platform.runLater(() -> {
                    if (onError != null) {
                        onError.accept(lastError);
                    }
                });
            }
        }, "lancord-connect");
        worker.setDaemon(true);
        worker.start();
    }

    private static void installBackend(TCPConnection conn) {
        NetworkBackend backend = NetworkBackend.getInstance();
        backend.bind(conn);
        backend.setOnDisconnected(reason -> {
            AppState.getInstance().setDisconnected(true);
            AppState.getInstance().setBannerMessage(reason);
        });
        BackendProvider.install(backend);
    }

    public static void close() {
        if (connection != null) {
            connection.close();
            connection = null;
        }
        BackendProvider.uninstall();
        AppState.getInstance().setDisconnected(false);
        AppState.getInstance().setBannerMessage(null);
        AppState.getInstance().setCurrentUser(null);
        AppState.getInstance().getConversations().clear();
        AppState.getInstance().setTotalUnread(0);
    }

    private static void runOnFx(Runnable r) {
        if (r == null) {
            return;
        }
        if (Platform.isFxApplicationThread()) {
            r.run();
        } else {
            Platform.runLater(r);
        }
    }
}
