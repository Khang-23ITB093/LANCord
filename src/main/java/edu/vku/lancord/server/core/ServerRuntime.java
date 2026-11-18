package edu.vku.lancord.server.core;

import edu.vku.lancord.server.observe.EventKind;
import edu.vku.lancord.server.observe.ServerEventBus;

import java.io.IOException;
import java.net.BindException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Vòng đời của server TCP: mở cổng, nhận kết nối, đóng tất cả khi dừng.
 * <p>
 * Tách khỏi {@code ServerMain} để cửa sổ console có thể Start/Stop nhiều lần
 * trong cùng một tiến trình (trước đây vòng {@code accept} nằm thẳng trong {@code main}).
 */
public class ServerRuntime {

    public static final int DEFAULT_PORT = 8888;
    public static final int MIN_PORT = 1024;
    public static final int MAX_PORT = 65535;

    /** Trần số client đồng thời — giữ như bản cũ để không đổi hành vi tải. */
    private static final int MAX_CLIENTS = 50;

    private volatile boolean running;
    private int port = DEFAULT_PORT;
    private ServerSocket serverSocket;
    private ExecutorService pool;

    public boolean isRunning() {
        return running;
    }

    public int getPort() {
        return port;
    }

    /**
     * Bind cổng và bắt đầu nhận client. Chặn tới khi bind xong, để lỗi (port bị chiếm,
     * port không hợp lệ) ném thẳng cho UI hiện thông báo thay vì chết âm thầm.
     */
    public synchronized void start(int requestedPort) throws IOException {
        if (running) {
            return;
        }
        if (requestedPort < MIN_PORT || requestedPort > MAX_PORT) {
            throw new IOException("Port phải trong khoảng " + MIN_PORT + "–" + MAX_PORT + " (nhận được " + requestedPort + ")");
        }
        try {
            serverSocket = new ServerSocket(requestedPort);
        } catch (BindException e) {
            throw new IOException("Port " + requestedPort + " đang bị chiếm hoặc không được phép mở", e);
        }
        port = serverSocket.getLocalPort();
        pool = Executors.newFixedThreadPool(MAX_CLIENTS);
        running = true;

        Thread acceptThread = new Thread(this::acceptLoop, "Server-Accept");
        acceptThread.setDaemon(true);
        acceptThread.start();

        ServerEventBus.publish(EventKind.SERVER_START, "server",
                "port " + port + " · tối đa " + MAX_CLIENTS + " client");
    }

    private void acceptLoop() {
        while (running) {
            try {
                Socket socket = serverSocket.accept();
                String ip = socket.getInetAddress() == null
                        ? "?" : socket.getInetAddress().getHostAddress();
                ServerEventBus.publish(EventKind.CLIENT_CONNECT, ip, "kết nối mới");
                pool.execute(new ClientHandler(socket));
            } catch (IOException e) {
                // Đóng serverSocket trong stop() cũng làm accept() ném IOException → đây là đường thoát bình thường.
                if (!running) {
                    break;
                }
                ServerEventBus.publish(EventKind.SERVER_ERROR, "server", "accept lỗi: " + e.getMessage());
            } catch (RuntimeException e) {
                // pool đã shutdown trong lúc có kết nối mới → bỏ qua, vòng lặp sẽ dừng ở lần kiểm tra running.
                if (running) {
                    ServerEventBus.publish(EventKind.SERVER_ERROR, "server", "không nhận được client: " + e.getMessage());
                }
            }
        }
    }

    /**
     * Dừng server: đóng cổng, đóng mọi phiên, xoá trạng thái static.
     * Không chờ thread client kết thúc (sẽ làm treo FX thread) — các thread đó tự thoát
     * khi socket đóng, và {@link ServerManager#resetForRestart()} đã dọn sạch trạng thái.
     */
    public synchronized void stop() {
        if (!running) {
            return;
        }
        running = false;
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (IOException e) {
            ServerEventBus.publish(EventKind.SERVER_ERROR, "server", "đóng cổng lỗi: " + e.getMessage());
        }
        ServerManager.resetForRestart();
        if (pool != null) {
            pool.shutdownNow();
        }
        ServerEventBus.publish(EventKind.SERVER_STOP, "server", "port " + port);
    }
}
