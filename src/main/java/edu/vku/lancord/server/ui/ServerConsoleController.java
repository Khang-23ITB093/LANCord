package edu.vku.lancord.server.ui;

import edu.vku.lancord.server.core.ClientHandler;
import edu.vku.lancord.server.core.ServerRuntime;
import edu.vku.lancord.server.observe.EventKind;
import edu.vku.lancord.server.observe.ServerEvent;
import edu.vku.lancord.server.observe.ServerEventBus;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.util.Duration;

import java.io.IOException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.prefs.Preferences;

/**
 * Controller của cửa sổ server console: Start/Stop, chọn port, và nhịp đọc sự kiện từ bus.
 * <p>
 * Mọi thứ ở đây chạy trên FX thread. Sự kiện được đọc theo lô 200 ms để một buổi demo
 * nhiều client không làm nghẽn giao diện.
 */
public class ServerConsoleController {

    /** Số sự kiện tối đa lấy mỗi nhịp 200 ms. */
    private static final int DRAIN_LIMIT = 200;

    private static final Preferences PREFS = Preferences.userNodeForPackage(ServerConsoleController.class);
    private static final String PREF_PORT = "lastPort";

    @FXML private TextField portField;
    @FXML private Label ipLabel;
    @FXML private Button startButton;
    @FXML private Button stopButton;
    @FXML private Label dbLabel;
    @FXML private Label stateLabel;

    @FXML private ComboBox<String> groupFilter;
    @FXML private TextField searchField;
    @FXML private CheckBox hideContentCheck;
    @FXML private CheckBox pauseCheck;
    @FXML private Button clearButton;

    @FXML private TableView<ServerEvent> activityTable;
    @FXML private TableColumn<ServerEvent, String> timeColumn;
    @FXML private TableColumn<ServerEvent, String> kindColumn;
    @FXML private TableColumn<ServerEvent, String> actorColumn;
    @FXML private TableColumn<ServerEvent, String> detailColumn;

    @FXML private Label onlineTitle;
    @FXML private TableView<ClientHandler> onlineTable;
    @FXML private TableColumn<ClientHandler, String> onlineIdColumn;
    @FXML private TableColumn<ClientHandler, String> onlineUserColumn;
    @FXML private TableColumn<ClientHandler, String> onlineIpColumn;
    @FXML private TableColumn<ClientHandler, String> onlineSinceColumn;

    @FXML private Label countersLabel;
    @FXML private Label uptimeLabel;
    @FXML private Label droppedLabel;

    @FXML private Label smtpStatusChip;
    @FXML private TextField smtpHostField;
    @FXML private TextField smtpPortField;
    @FXML private TextField smtpUserField;
    @FXML private PasswordField smtpPassField;
    @FXML private TextField smtpFromField;
    @FXML private Button saveSmtpBtn;
    @FXML private Button testConnBtn;
    @FXML private Label smtpConnResultLabel;
    @FXML private TextField smtpTestEmailField;
    @FXML private Label smtpTestResultLabel;

    private final ServerRuntime runtime = new ServerRuntime();
    private ActivityLogView activityView;
    private OnlineUsersView onlineView;
    private StatusBarView statusBar;
    private Timeline logTimer;
    private Timeline clockTimer;
    private long startedAt;

    @FXML
    public void initialize() {
        activityView = new ActivityLogView(activityTable, timeColumn, kindColumn, actorColumn, detailColumn);
        activityView.bindFilters(groupFilter, searchField, hideContentCheck, pauseCheck, clearButton);
        onlineView = new OnlineUsersView(onlineTable, onlineTitle,
                onlineIdColumn, onlineUserColumn, onlineIpColumn, onlineSinceColumn);
        statusBar = new StatusBarView(countersLabel, uptimeLabel, droppedLabel);

        int port = ServerConsoleApp.isPortExplicit()
                ? ServerConsoleApp.getInitialPort()
                : rememberedPort(ServerConsoleApp.getInitialPort());
        portField.setText(String.valueOf(port));
        ipLabel.setText(describeLocalIps());

        if (ServerConsoleApp.isDatabaseReady()) {
            dbLabel.setText("● MySQL OK");
            dbLabel.getStyleClass().add("badge-ok");
        } else {
            dbLabel.setText("● MySQL chưa kết nối");
            dbLabel.getStyleClass().add("badge-bad");
        }

        setRunningState(false);
        onlineView.refresh();
        edu.vku.lancord.server.mail.MailService.configureFromEnvOrPrefs();
        if (edu.vku.lancord.server.mail.MailService.isConfigured()) {
            smtpHostField.setText(edu.vku.lancord.server.mail.MailService.getSmtpHost());
            smtpPortField.setText(String.valueOf(edu.vku.lancord.server.mail.MailService.getSmtpPort()));
            smtpUserField.setText(edu.vku.lancord.server.mail.MailService.getSmtpUser());
            smtpPassField.setText(PREFS.get("smtpPass", ""));
            smtpFromField.setText(edu.vku.lancord.server.mail.MailService.getFromAddress());
        } else {
            smtpHostField.setText(PREFS.get("smtpHost", "smtp.gmail.com"));
            smtpPortField.setText(PREFS.get("smtpPort", "465"));
            smtpUserField.setText(PREFS.get("smtpUser", ""));
            smtpPassField.setText(PREFS.get("smtpPass", ""));
            smtpFromField.setText(PREFS.get("smtpFrom", ""));
        }
        updateSmtpChip();
        startTimers();
    }

    @FXML
    public void onSaveSmtp() {
        String host = smtpHostField.getText() != null ? smtpHostField.getText().trim() : "";
        int parsedPort = 465;
        try {
            if (smtpPortField.getText() != null && !smtpPortField.getText().isBlank()) {
                parsedPort = Integer.parseInt(smtpPortField.getText().trim());
            }
        } catch (Exception ignored) {}
        final int port = parsedPort;
        String user = smtpUserField.getText() != null ? smtpUserField.getText().trim() : "";
        String pass = smtpPassField.getText() != null ? smtpPassField.getText().trim() : "";
        String from = smtpFromField.getText() != null ? smtpFromField.getText().trim() : "";

        PREFS.put("smtpHost", host);
        PREFS.put("smtpPort", String.valueOf(port));
        PREFS.put("smtpUser", user);
        if (pass.isEmpty()) {
            PREFS.remove("smtpPass");
        } else {
            PREFS.put("smtpPass", pass);
        }
        PREFS.put("smtpFrom", from);

        runtime.applySmtp(host, port, user, pass, from);
        updateSmtpChip();
        smtpConnResultLabel.setText("✓ Đã lưu cấu hình SMTP.");
        smtpConnResultLabel.setStyle("-fx-text-fill: #248046;");
    }

    @FXML
    public void onTestConnection() {
        String host = smtpHostField.getText() != null ? smtpHostField.getText().trim() : "smtp.gmail.com";
        int parsedPort = 465;
        try {
            if (smtpPortField.getText() != null && !smtpPortField.getText().isBlank()) {
                parsedPort = Integer.parseInt(smtpPortField.getText().trim());
            }
        } catch (Exception ignored) {}
        final int port = parsedPort;
        String user = smtpUserField.getText() != null ? smtpUserField.getText().trim() : "";
        String pass = smtpPassField.getText() != null ? smtpPassField.getText().trim() : "";

        if (user.isEmpty() || !user.contains("@")) {
            smtpConnResultLabel.setText("Vui lòng nhập địa chỉ Email/Username hợp lệ!");
            smtpConnResultLabel.setStyle("-fx-text-fill: #DA373C;");
            return;
        }
        if (pass.isEmpty()) {
            smtpConnResultLabel.setText("Vui lòng nhập Mật khẩu ứng dụng (App Password)!");
            smtpConnResultLabel.setStyle("-fx-text-fill: #DA373C;");
            return;
        }

        testConnBtn.setDisable(true);
        saveSmtpBtn.setDisable(true);
        smtpConnResultLabel.setText("Đang kiểm tra kết nối và xác thực tới " + host + ":" + port + "...");
        smtpConnResultLabel.setStyle("-fx-text-fill: #5865F2;");

        new Thread(() -> {
            try {
                runtime.testSmtpConnection(host, port, user, pass);
                javafx.application.Platform.runLater(() -> {
                    testConnBtn.setDisable(false);
                    saveSmtpBtn.setDisable(false);
                    smtpConnResultLabel.setText("✅ Kết nối và xác thực SMTP thành công!");
                    smtpConnResultLabel.setStyle("-fx-text-fill: #248046; -fx-font-weight: bold;");
                });
            } catch (Exception e) {
                javafx.application.Platform.runLater(() -> {
                    testConnBtn.setDisable(false);
                    saveSmtpBtn.setDisable(false);
                    smtpConnResultLabel.setText("❌ " + e.getMessage());
                    smtpConnResultLabel.setStyle("-fx-text-fill: #DA373C;");
                });
            }
        }, "SMTP-Conn-Test").start();
    }

    @FXML
    public void onTestSmtp() {
        String testEmail = smtpTestEmailField.getText() != null ? smtpTestEmailField.getText().trim() : "";
        if (testEmail.isEmpty()) {
            smtpTestResultLabel.setText("Vui lòng nhập email nhận thử nghiệm.");
            smtpTestResultLabel.setStyle("-fx-text-fill: #DA373C;");
            return;
        }
        smtpTestResultLabel.setText("Đang gửi...");
        smtpTestResultLabel.setStyle("-fx-text-fill: #DBDEE1;");
        new Thread(() -> {
            try {
                runtime.testSmtp(testEmail);
                javafx.application.Platform.runLater(() -> {
                    smtpTestResultLabel.setText("✓ Gửi thử thành công tới " + testEmail);
                    smtpTestResultLabel.setStyle("-fx-text-fill: #248046;");
                });
            } catch (Exception e) {
                javafx.application.Platform.runLater(() -> {
                    smtpTestResultLabel.setText("✗ Thất bại: " + e.getMessage());
                    smtpTestResultLabel.setStyle("-fx-text-fill: #DA373C;");
                });
            }
        }, "SMTP-Test").start();
    }

    private void updateSmtpChip() {
        if (edu.vku.lancord.server.mail.MailService.isConfigured()) {
            smtpStatusChip.setText("● Đã cấu hình (" + edu.vku.lancord.server.mail.MailService.getSmtpUser() + ")");
            smtpStatusChip.setStyle("-fx-text-fill: #248046; -fx-font-weight: bold;");
        } else {
            smtpStatusChip.setText("● Dev-mode (In mã OTP ra Activity Log)");
            smtpStatusChip.setStyle("-fx-text-fill: #5865F2; -fx-font-weight: bold;");
        }
    }

    @FXML
    public void onStartServer() {
        int port = readPort();
        if (port < 0) {
            return;
        }
        portField.getStyleClass().remove("input-error");
        startButton.setDisable(true);
        try {
            runtime.start(port);
            startedAt = System.currentTimeMillis();
            rememberPort(port);
            portField.setDisable(true);
            stopButton.setDisable(false);
            setRunningState(true);
            refreshPeriodic();
        } catch (IOException e) {
            // Port bị chiếm / không hợp lệ: hiện ngay trên bảng hoạt động, không thoát app.
            startButton.setDisable(false);
            ServerEventBus.publish(EventKind.SERVER_ERROR, "server", e.getMessage());
            drainEvents();
        }
    }

    @FXML
    public void onStopServer() {
        runtime.stop();
        startedAt = 0;
        startButton.setDisable(false);
        stopButton.setDisable(true);
        portField.setDisable(false);
        setRunningState(false);
        drainEvents();
        refreshPeriodic();
    }

    /** Dừng mọi thứ khi cửa sổ đóng — nếu không, process còn thread accept nên không thoát. */
    public void shutdown() {
        if (logTimer != null) {
            logTimer.stop();
        }
        if (clockTimer != null) {
            clockTimer.stop();
        }
        runtime.stop();
    }

    private void startTimers() {
        logTimer = new Timeline(new KeyFrame(Duration.millis(200), event -> drainEvents()));
        logTimer.setCycleCount(Animation.INDEFINITE);
        logTimer.play();

        clockTimer = new Timeline(new KeyFrame(Duration.seconds(1), event -> refreshPeriodic()));
        clockTimer.setCycleCount(Animation.INDEFINITE);
        clockTimer.play();
    }

    private void drainEvents() {
        if (activityView == null) {
            return;
        }
        List<ServerEvent> batch = ServerEventBus.drain(DRAIN_LIMIT);
        activityView.append(batch);
        statusBar.accept(batch);
        statusBar.setDropped(ServerEventBus.getDropped());
    }

    private void refreshPeriodic() {
        boolean running = runtime.isRunning();
        stateLabel.setText(running ? "● Đang chạy · port " + runtime.getPort() : "● Đã dừng");
        statusBar.setUptime(running ? startedAt : 0);
        onlineView.refresh();
    }

    private void setRunningState(boolean running) {
        stateLabel.getStyleClass().removeAll("badge-ok", "badge-bad");
        stateLabel.getStyleClass().add(running ? "badge-ok" : "badge-bad");
        stateLabel.setText(running ? "● Đang chạy · port " + runtime.getPort() : "● Đã dừng");
    }

    /** Đọc port từ ô nhập. Trả -1 (và báo trên log) nếu không hợp lệ. */
    private int readPort() {
        String raw = portField.getText() == null ? "" : portField.getText().trim();
        try {
            int port = Integer.parseInt(raw);
            if (port < ServerRuntime.MIN_PORT || port > ServerRuntime.MAX_PORT) {
                throw new NumberFormatException("ngoài khoảng");
            }
            return port;
        } catch (NumberFormatException e) {
            if (!portField.getStyleClass().contains("input-error")) {
                portField.getStyleClass().add("input-error");
            }
            ServerEventBus.publish(EventKind.SERVER_ERROR, "server",
                    "Port không hợp lệ: \"" + raw + "\" — cần số trong khoảng "
                            + ServerRuntime.MIN_PORT + "–" + ServerRuntime.MAX_PORT);
            drainEvents();
            return -1;
        }
    }

    /**
     * IP để client nhập vào màn login: các địa chỉ IPv4 của máy chạy server, bỏ loopback và
     * card ảo (VirtualBox/VMware/WSL/Docker) vì client trong LAN không vào được qua các địa chỉ đó.
     */
    private static String describeLocalIps() {
        List<String> found = new ArrayList<>();
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface nic = interfaces.nextElement();
                String nicName = nic.getName() == null ? "" : nic.getName().toLowerCase(Locale.ROOT);
                if (!nic.isUp() || nic.isLoopback() || nic.isVirtual()) {
                    continue;
                }
                if (nicName.startsWith("vbox") || nicName.startsWith("vmnet")
                        || nicName.contains("vmware") || nicName.contains("wsl")
                        || nicName.contains("docker") || nicName.contains("veth")) {
                    continue;
                }
                Enumeration<InetAddress> addresses = nic.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress address = addresses.nextElement();
                    if (address instanceof Inet4Address && !address.isLoopbackAddress()) {
                        String ip = address.getHostAddress();
                        if (!found.contains(ip)) {
                            found.add(ip);
                        }
                    }
                }
            }
        } catch (SocketException e) {
            System.err.println("[Console] Không đọc được danh sách IP: " + e.getMessage());
        }
        if (found.isEmpty()) {
            return "127.0.0.1";
        }
        return String.join(" · ", found);
    }

    /**
     * Port nhớ từ lần chạy trước. Preferences có thể không ghi được (registry bị khoá,
     * chạy trong sandbox) — đó chỉ là tiện ích nên lỗi không được làm hỏng nút Start.
     */
    private static int rememberedPort(int fallback) {
        try {
            return PREFS.getInt(PREF_PORT, fallback);
        } catch (RuntimeException e) {
            System.err.println("[Console] Không đọc được port đã nhớ: " + e.getMessage());
            return fallback;
        }
    }

    private static void rememberPort(int port) {
        try {
            PREFS.putInt(PREF_PORT, port);
        } catch (RuntimeException e) {
            System.err.println("[Console] Không lưu được port đã chọn: " + e.getMessage());
        }
    }
}
