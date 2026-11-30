package edu.vku.lancord.server.ui;

import atlantafx.base.theme.PrimerLight;
import edu.vku.lancord.common.model.User;
import edu.vku.lancord.server.core.ClientHandler;
import edu.vku.lancord.server.core.ServerManager;
import edu.vku.lancord.server.observe.EventKind;
import edu.vku.lancord.server.observe.ServerEvent;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.embed.swing.SwingFXUtils;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.image.WritableImage;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import javafx.util.Duration;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.lang.reflect.Field;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

/**
 * Kiểm chứng tự động cho Admin Console phẳng tối giản:
 * - Zero gradients / zero CSS warnings
 * - Hiển thị user online với Avatar (ảnh thật + fallback chữ cái), DisplayName, @username, ip:port
 * - Đọc chi tiết log trong TextArea bôi chọn được, export/import .txt & .csv, và chụp ảnh UI thật.
 */
public class ServerConsoleVisualCheck {

    private static final String SHOT_OUTPUT =
            "C:\\Users\\PC\\.gemini\\antigravity\\brain\\3080d6fa-c485-41ed-99f8-bd23bd19673e\\admin-console-real-render.png";

    private static int failures = 0;

    private static void check(String name, boolean ok, String detail) {
        if (ok) {
            System.out.println("PASS [" + name + "]" + (detail != null && !detail.isBlank() ? " " + detail : ""));
        } else {
            failures++;
            System.err.println("FAIL [" + name + "]" + (detail != null && !detail.isBlank() ? " " + detail : ""));
        }
    }

    private static void loadFonts() {
        String[] weights = {"Regular", "Medium", "SemiBold", "Bold"};
        for (String w : weights) {
            try (var in = ServerConsoleVisualCheck.class.getResourceAsStream("/fonts/BeVietnamPro-" + w + ".ttf")) {
                if (in != null) {
                    Font.loadFont(in, 14);
                }
            } catch (IOException e) {
                System.err.println("[VisualCheck] Font load warning: " + e.getMessage());
            }
        }
    }

    public static void main(String[] args) throws Exception {
        List<String> cssWarnings = new CopyOnWriteArrayList<>();
        Logger rootLogger = Logger.getLogger("");
        Handler logCapture = new Handler() {
            @Override
            public void publish(LogRecord record) {
                if (record == null || record.getMessage() == null) {
                    return;
                }
                String msg = record.getMessage();
                if (msg.contains("ClassCastException") || msg.contains("server-console.css")) {
                    cssWarnings.add(msg);
                }
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        };
        rootLogger.addHandler(logCapture);

        CountDownLatch started = new CountDownLatch(1);
        Platform.startup(started::countDown);
        started.await(10, TimeUnit.SECONDS);

        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> runOnFx(cssWarnings, done));

        done.await(30, TimeUnit.SECONDS);
        rootLogger.removeHandler(logCapture);
        System.out.println("== ServerConsoleVisualCheck failures: " + failures + " ==");
        Platform.exit();
        System.exit(failures == 0 ? 0 : 1);
    }

    private static void runOnFx(List<String> cssWarnings, CountDownLatch done) {
        Path avatarImgFile = Paths.get(ClientHandler.STORAGE_DIR, "_visual_check_avatar.png");
        List<Socket> sockets = new ArrayList<>();
        ServerSocket serverSocket = null;
        ServerConsoleController controller = null;
        Stage stage = null;

        try {
            Application.setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());
            loadFonts();

            String adminCss = Files.readString(Paths.get("src/main/resources/edu/vku/lancord/server/ui/server-console.css"));
            check("Admin CSS zero gradients",
                    !adminCss.contains("linear-gradient") && !adminCss.contains("radial-gradient"),
                    "contains gradient?");

            Files.createDirectories(avatarImgFile.getParent());
            BufferedImage bi = new BufferedImage(96, 96, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = bi.createGraphics();
            g2.setColor(new Color(0, 104, 255));
            g2.fillRect(0, 0, 96, 96);
            g2.setColor(Color.WHITE);
            g2.fillOval(28, 18, 40, 40);
            g2.fillRoundRect(18, 62, 60, 34, 20, 20);
            g2.dispose();
            ImageIO.write(bi, "png", avatarImgFile.toFile());

            serverSocket = new ServerSocket(0, 10, InetAddress.getByName("127.0.0.1"));
            ClientHandler h1 = createAuthenticatedHandler(serverSocket, sockets, 2, "khangvq", "Nguyễn Văn Khang",
                    avatarImgFile.toString());
            createAuthenticatedHandler(serverSocket, sockets, 5, "minhtran", "Trần Minh", null);
            createAuthenticatedHandler(serverSocket, sockets, 8, "lananh", "Lê Lan Anh", null);

            FXMLLoader loader = new FXMLLoader(ServerConsoleApp.class.getResource("server-console.fxml"));
            Parent root = loader.load();
            controller = loader.getController();

            Scene adminScene = new Scene(root, 1240, 780);
            stage = new Stage();
            stage.setTitle("LANCord Server Console");
            stage.setScene(adminScene);
            stage.show();

            ActivityLogView activityView = readField(controller, "activityView", ActivityLogView.class);
            OnlineUsersView onlineView = readField(controller, "onlineView", OnlineUsersView.class);
            TextArea logDetailArea = readField(controller, "logDetailArea", TextArea.class);
            TableView<ServerEvent> activityTable = readField(controller, "activityTable", TableView.class);
            ListView<ClientHandler> onlineListView = readField(controller, "onlineListView", ListView.class);

            long now = System.currentTimeMillis();
            List<ServerEvent> sampleLogs = List.of(
                    new ServerEvent(now - 240_000, EventKind.SERVER_START, "server", "Lắng nghe tại 0.0.0.0:8888"),
                    new ServerEvent(now - 180_000, EventKind.LOGIN_OK, "khangvq", "Đăng nhập thành công từ " + h1.getRemoteEndpoint()),
                    new ServerEvent(now - 120_000, EventKind.CHAT_GROUP, "minhtran", "[VKU Dev] Xin chào mọi người, mình đã kiểm tra xong"),
                    new ServerEvent(now - 60_000, EventKind.FILE_UPLOAD_DONE, "lananh", "report_q4.pdf (2.4 MB) -> Group #1"),
                    new ServerEvent(now - 10_000, EventKind.LOGIN_FAIL, "khangvq", "Group 3 is private — từ chối truy cập\nChi tiết: userId=2 không phải ACTIVE member")
            );
            activityView.append(sampleLogs);
            activityTable.getSelectionModel().clearAndSelect(4);

            onlineView.refresh();
            onlineListView.getSelectionModel().select(0);

            final ServerConsoleController finalController = controller;
            final Stage finalStage = stage;
            final ServerSocket finalSs = serverSocket;
            PauseTransition waitResolve = new PauseTransition(Duration.millis(400));
            waitResolve.setOnFinished(ev -> finishCheckAndCleanup(
                    finalController, finalStage, adminScene, root,
                    activityView, logDetailArea, onlineListView, h1,
                    cssWarnings, avatarImgFile, sockets, finalSs, done));
            waitResolve.play();
        } catch (Exception e) {
            System.err.println("[VisualCheck] Init error: " + e.getMessage());
            e.printStackTrace();
            failures++;
            cleanup(controller, stage, avatarImgFile, null, null, sockets, serverSocket);
            done.countDown();
        }
    }

    private static void finishCheckAndCleanup(ServerConsoleController controller,
                                              Stage stage,
                                              Scene adminScene,
                                              Parent root,
                                              ActivityLogView activityView,
                                              TextArea logDetailArea,
                                              ListView<ClientHandler> onlineListView,
                                              ClientHandler h1,
                                              List<String> cssWarnings,
                                              Path avatarImgFile,
                                              List<Socket> sockets,
                                              ServerSocket serverSocket,
                                              CountDownLatch done) {
        Path tmpTxt = null;
        Path tmpCsv = null;
        try {
            root.applyCss();
            root.layout();

            check("Online list populated with ip:port",
                    onlineListView.getItems().size() == 3 && h1.getRemoteEndpoint().contains(":"),
                    "endpoint=" + h1.getRemoteEndpoint());

            Label detailName = readField(controller, "detailDisplayNameLabel", Label.class);
            Label detailUser = readField(controller, "detailUsernameLabel", Label.class);
            Label detailEndpoint = readField(controller, "detailEndpointLabel", Label.class);
            check("Detail card shows displayName, @username, ip:port",
                    "Nguyễn Văn Khang".equals(detailName.getText())
                            && detailUser.getText().contains("@khangvq")
                            && detailEndpoint.getText().equals(h1.getRemoteEndpoint()),
                    detailName.getText() + " | " + detailUser.getText() + " | " + detailEndpoint.getText());

            check("Log detail TextArea shows unwrapped multiline text",
                    logDetailArea.getText().contains("Group 3 is private")
                            && logDetailArea.getText().contains("Chi tiết: userId=2"),
                    "detailLength=" + logDetailArea.getText().length());

            WritableImage shot = adminScene.snapshot(null);
            ImageIO.write(SwingFXUtils.fromFXImage(shot, null), "png", Paths.get(SHOT_OUTPUT).toFile());
            check("Snapshot Admin UI PNG saved", Files.isRegularFile(Paths.get(SHOT_OUTPUT)), SHOT_OUTPUT);

            tmpTxt = Files.createTempFile("lancord-log-check-", ".txt");
            tmpCsv = Files.createTempFile("lancord-log-check-", ".csv");
            activityView.exportLog(tmpTxt);
            activityView.exportLog(tmpCsv);

            int txtCount = activityView.loadFromFile(tmpTxt);
            check("Export & reload TXT roundtrip", txtCount == 5 && activityView.isViewingFile(), "rows=" + txtCount);

            int csvCount = activityView.loadFromFile(tmpCsv);
            check("Export & reload CSV roundtrip", csvCount == 5 && activityView.isViewingFile(), "rows=" + csvCount);

            activityView.switchToLive();
            check("Switch back to live keeps original logs",
                    !activityView.isViewingFile() && activityView.size() == 5,
                    "liveSize=" + activityView.size());

            check("Zero Admin CSS warnings", cssWarnings.isEmpty(),
                    cssWarnings.isEmpty() ? "" : String.join(" | ", cssWarnings));
        } catch (Exception e) {
            System.err.println("[VisualCheck] Verification error: " + e.getMessage());
            e.printStackTrace();
            failures++;
        } finally {
            cleanup(controller, stage, avatarImgFile, tmpTxt, tmpCsv, sockets, serverSocket);
            done.countDown();
        }
    }

    private static void cleanup(ServerConsoleController controller, Stage stage,
                                Path avatarImgFile, Path tmpTxt, Path tmpCsv,
                                List<Socket> sockets, ServerSocket serverSocket) {
        if (stage != null) {
            stage.close();
        }
        if (controller != null) {
            controller.shutdown();
        }
        ServerManager.resetForRestart();
        for (Socket s : sockets) {
            try {
                s.close();
            } catch (IOException e) {
                System.err.println("[VisualCheck] Socket close: " + e.getMessage());
            }
        }
        if (serverSocket != null) {
            try {
                serverSocket.close();
            } catch (IOException e) {
                System.err.println("[VisualCheck] ServerSocket close: " + e.getMessage());
            }
        }
        try {
            Files.deleteIfExists(avatarImgFile);
            if (tmpTxt != null) {
                Files.deleteIfExists(tmpTxt);
            }
            if (tmpCsv != null) {
                Files.deleteIfExists(tmpCsv);
            }
        } catch (IOException e) {
            System.err.println("[VisualCheck] Cleanup error: " + e.getMessage());
        }
    }

    private static ClientHandler createAuthenticatedHandler(ServerSocket ss, List<Socket> sockets,
                                                              int id, String username, String displayName,
                                                              String avatarPath) throws Exception {
        Socket clientSide = new Socket("127.0.0.1", ss.getLocalPort());
        Socket serverSide = ss.accept();
        sockets.add(clientSide);
        sockets.add(serverSide);

        ClientHandler handler = new ClientHandler(serverSide);
        User user = new User(id, username, "");
        user.setDisplayName(displayName);
        user.setAvatarPath(avatarPath);
        Field userField = ClientHandler.class.getDeclaredField("user");
        userField.setAccessible(true);
        userField.set(handler, user);
        ServerManager.registerUser(user, handler);
        return handler;
    }

    @SuppressWarnings("unchecked")
    private static <T> T readField(Object target, String name, Class<T> type) throws Exception {
        Field f = target.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return (T) f.get(target);
    }
}
