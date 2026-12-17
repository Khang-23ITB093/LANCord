package edu.vku.lancord.client.ui.v2.app;

import edu.vku.lancord.client.network.TCPConnection;
import edu.vku.lancord.client.ui.v2.net.NetworkBackend;
import edu.vku.lancord.client.ui.v2.state.AppState;
import javafx.application.Platform;

import javax.net.ssl.SSLException;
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
    private static String connectedHost;
    private static int connectedPort = -1;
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
     * Kết nối (hoặc tái sử dụng kết nối đang mở cùng host:port) rồi gắn backend.
     * Chạy socket connect ở thread nền; callback về FX thread.
     */
    public static void connectAsync(String host, int port,
                                    Runnable onConnected,
                                    Consumer<String> onError) {
        String normalizedHost = host == null ? "" : host.trim();
        if (connection != null && connection.isConnected()
                && normalizedHost.equalsIgnoreCase(connectedHost)
                && port == connectedPort) {
            installBackend(connection);
            runOnFx(onConnected);
            return;
        }
        if (connection != null) {
            connection.setOnDisconnected(null);
            connection.close();
            connection = null;
            connectedHost = null;
            connectedPort = -1;
        }

        Thread worker = new Thread(() -> {
            try {
                TCPConnection conn = new TCPConnection();
                conn.connect(normalizedHost, port, CONNECT_TIMEOUT_MS);
                Platform.runLater(() -> {
                    connection = conn;
                    connectedHost = normalizedHost;
                    connectedPort = port;
                    lastError = null;
                    AppState.getInstance().setDisconnected(false);
                    installBackend(conn);
                    if (onConnected != null) {
                        onConnected.run();
                    }
                });
            } catch (IOException e) {
                lastError = formatConnectError(normalizedHost, port, e);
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

    private static String formatConnectError(String host, int port, IOException e) {
        String detail = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
        String lower = detail.toLowerCase(java.util.Locale.ROOT);
        if (e instanceof SSLException
                || lower.contains("fingerprint changed")
                || lower.contains("unrecognized ssl")
                || lower.contains("certificate")) {
            return "Lỗi TLS tới " + host + ":" + port
                    + " (lệch bản TLS client/server hoặc chứng chỉ server đã đổi — dùng -Dlancord.tls.resetPin=true nếu server đổi máy): "
                    + detail;
        }
        return "Không kết nối được " + host + ":" + port + " — " + detail;
    }

    private static void installBackend(TCPConnection conn) {
        NetworkBackend backend = NetworkBackend.getInstance();
        backend.bind(conn);
        backend.setOnDisconnected(reason -> {
            if (connection == conn) {
                connection = null;
                connectedHost = null;
                connectedPort = -1;
            }
            AppState.getInstance().setDisconnected(true);
            AppState.getInstance().setBannerMessage(reason);
        });
        BackendProvider.install(backend);
    }

    public static void close() {
        if (connection != null) {
            connection.setOnDisconnected(null);
            connection.close();
            connection = null;
        }
        connectedHost = null;
        connectedPort = -1;
        NetworkBackend.getInstance().clearSessionState();
        AvatarRegistry.clearSession();
        BackendProvider.uninstall();
        AppState.getInstance().resetSession();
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
