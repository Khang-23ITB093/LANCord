package edu.vku.lancord.server;

import edu.vku.lancord.server.core.ServerRuntime;
import edu.vku.lancord.server.db.DatabaseManager;
import edu.vku.lancord.server.observe.EventKind;
import edu.vku.lancord.server.observe.ServerEventBus;
import edu.vku.lancord.server.ui.ServerConsoleApp;

import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.SQLException;

/**
 * Điểm vào của server.
 * <ul>
 *   <li>{@code server} — mở cửa sổ giám sát (mặc định).</li>
 *   <li>{@code server --headless [--port N]} — chỉ console, dùng cho máy không có GUI.</li>
 * </ul>
 * Port lấy theo thứ tự: {@code --port} → biến môi trường {@code LANCORD_PORT} → 8888.
 */
public class ServerMain {

    public static void main(String[] args) {
        forceUtf8Console();
        boolean headless = hasFlag(args, "--headless");
        int port = resolvePort(args);
        boolean portExplicit = hasExplicitPort(args);

        if (!prepareStorage()) {
            return;
        }
        edu.vku.lancord.server.mail.MailService.configureFromEnvOrPrefs();
        if (hasFlag(args, "--seed")) {
            edu.vku.lancord.server.db.DatabaseSeeder.runSeed();
            if (hasFlag(args, "--seed-only")) {
                return;
            }
        }
        boolean dbReady = checkDatabase();

        if (headless) {
            runHeadless(port, dbReady);
            return;
        }
        try {
            boolean windowOpened = ServerConsoleApp.open(port, portExplicit, dbReady);
            if (!windowOpened) {
                // JavaFX chỉ log lỗi FXML rồi thoát im lặng → không được coi là "đã chạy".
                System.err.println("[Server] Cửa sổ console không khởi tạo được — chuyển sang chế độ console.");
                runHeadless(port, dbReady);
            }
        } catch (Throwable t) {
            // Máy không có display, thiếu JavaFX, hoặc toolkit lỗi → vẫn phải chạy được như bản console cũ.
            System.err.println("[Server] Không mở được cửa sổ console (" + t + ") — chuyển sang chế độ console.");
            runHeadless(port, dbReady);
        }
    }

    /**
     * Windows console mặc định không dùng UTF-8 nên tiếng Việt trong log headless bị in thành "?".
     * Ép stdout/stderr sang UTF-8; console cũ vẫn nên chạy {@code chcp 65001} trước khi xem.
     */
    private static void forceUtf8Console() {
        System.setOut(new PrintStream(new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8));
        System.setErr(new PrintStream(new FileOutputStream(FileDescriptor.err), true, StandardCharsets.UTF_8));
    }

    /** Chế độ console: in mọi sự kiện ra stdout, giữ tiến trình sống tới khi Ctrl+C. */
    private static void runHeadless(int port, boolean dbReady) {
        ServerEventBus.setMirrorToConsole(true);
        System.out.println("Starting LANCord Server (headless) — port " + port
                + (dbReady ? "" : " · MySQL CHƯA kết nối được"));

        ServerRuntime runtime = new ServerRuntime();
        Runtime.getRuntime().addShutdownHook(new Thread(runtime::stop, "Server-Shutdown"));
        try {
            runtime.start(port);
        } catch (IOException e) {
            System.err.println("[Server] Không khởi động được: " + e.getMessage());
            return;
        }
        while (runtime.isRunning()) {
            try {
                Thread.sleep(500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    private static boolean prepareStorage() {
        try {
            Path storageDir = Paths.get("server_storage");
            if (!Files.exists(storageDir)) {
                Files.createDirectories(storageDir);
            }
            return true;
        } catch (IOException e) {
            System.err.println("[Server] Không tạo được thư mục server_storage: " + e.getMessage());
            return false;
        }
    }

    /**
     * Kiểm tra MySQL lúc khởi động nhưng <b>không thoát</b> nếu lỗi: cửa sổ console vẫn mở
     * để người chạy thấy lỗi, bật MySQL rồi bấm Start lại.
     */
    private static boolean checkDatabase() {
        try {
            DatabaseManager.getConnection();
            return true;
        } catch (SQLException e) {
            ServerEventBus.publish(EventKind.SERVER_ERROR, "MySQL", "chưa kết nối được: " + e.getMessage());
            System.err.println("[Server] MySQL chưa sẵn sàng: " + e.getMessage());
            return false;
        }
    }

    private static boolean hasFlag(String[] args, String flag) {
        for (String arg : args) {
            if (flag.equalsIgnoreCase(arg)) {
                return true;
            }
        }
        return false;
    }

    /** True khi port được chỉ định rõ (CLI hoặc biến môi trường) — khi đó không dùng giá trị nhớ trong Preferences. */
    private static boolean hasExplicitPort(String[] args) {
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if ("--port".equalsIgnoreCase(arg) && i + 1 < args.length) {
                return true;
            }
            if (arg != null && arg.toLowerCase().startsWith("--port=")) {
                return true;
            }
        }
        String fromEnv = System.getenv("LANCORD_PORT");
        return fromEnv != null && !fromEnv.isBlank();
    }

    private static int resolvePort(String[] args) {
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if ("--port".equalsIgnoreCase(arg) && i + 1 < args.length) {
                return parsePort(args[i + 1]);
            }
            if (arg != null && arg.toLowerCase().startsWith("--port=")) {
                return parsePort(arg.substring("--port=".length()));
            }
        }
        String fromEnv = System.getenv("LANCORD_PORT");
        if (fromEnv != null && !fromEnv.isBlank()) {
            return parsePort(fromEnv);
        }
        return ServerRuntime.DEFAULT_PORT;
    }

    private static int parsePort(String raw) {
        try {
            int value = Integer.parseInt(raw.trim());
            if (value >= ServerRuntime.MIN_PORT && value <= ServerRuntime.MAX_PORT) {
                return value;
            }
            System.err.println("[Server] Port ngoài khoảng " + ServerRuntime.MIN_PORT + "–"
                    + ServerRuntime.MAX_PORT + ": " + raw + " — dùng mặc định " + ServerRuntime.DEFAULT_PORT);
        } catch (NumberFormatException e) {
            System.err.println("[Server] Port không phải số: " + raw + " — dùng mặc định " + ServerRuntime.DEFAULT_PORT);
        }
        return ServerRuntime.DEFAULT_PORT;
    }
}
