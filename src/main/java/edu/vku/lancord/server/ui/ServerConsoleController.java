package edu.vku.lancord.server.ui;

import edu.vku.lancord.server.core.ClientHandler;
import edu.vku.lancord.server.core.ServerRuntime;
import edu.vku.lancord.server.mail.MailService;
import edu.vku.lancord.server.observe.EventKind;
import edu.vku.lancord.server.observe.ServerEvent;
import edu.vku.lancord.server.observe.ServerEventBus;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import javafx.util.Duration;

import java.io.File;
import java.io.IOException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.prefs.Preferences;

/**
 * Controller của cửa sổ server console: Start/Stop, chọn port, log, danh sách online và SMTP.
 * <p>
 * Mọi thứ ở đây chạy trên FX thread. Sự kiện được đọc theo lô 200 ms để một buổi demo
 * nhiều client không làm nghẽn giao diện.
 */
public class ServerConsoleController {

    /** Số sự kiện tối đa lấy mỗi nhịp 200 ms. */
    private static final int DRAIN_LIMIT = 200;

    private static final DateTimeFormatter EXPORT_TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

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
    @FXML private Button copyLogButton;
    @FXML private Button exportLogButton;
    @FXML private Button openLogButton;
    @FXML private Button clearButton;

    @FXML private HBox fileModeBanner;
    @FXML private Label fileModeLabel;
    @FXML private Button backToLiveButton;

    @FXML private TableView<ServerEvent> activityTable;
    @FXML private TableColumn<ServerEvent, String> timeColumn;
    @FXML private TableColumn<ServerEvent, String> kindColumn;
    @FXML private TableColumn<ServerEvent, String> actorColumn;
    @FXML private TableColumn<ServerEvent, String> detailColumn;
    @FXML private Button copyDetailButton;
    @FXML private TextArea logDetailArea;

    @FXML private Label onlineTitle;
    @FXML private ListView<ClientHandler> onlineListView;
    @FXML private StackPane detailAvatarHost;
    @FXML private Label detailDisplayNameLabel;
    @FXML private Label detailUsernameLabel;
    @FXML private Label detailEndpointLabel;
    @FXML private Label detailSinceLabel;
    @FXML private Button filterUserLogsButton;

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
    @FXML private Button testSmtpBtn;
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
        activityView.bindControls(
                groupFilter, searchField, hideContentCheck, pauseCheck, clearButton,
                logDetailArea, this::onExportLog);

        onlineView = new OnlineUsersView(
                onlineListView, onlineTitle,
                detailAvatarHost, detailDisplayNameLabel, detailUsernameLabel,
                detailEndpointLabel, detailSinceLabel, filterUserLogsButton,
                this::onFilterByUser);

        statusBar = new StatusBarView(countersLabel, uptimeLabel, droppedLabel);

        int port = ServerConsoleApp.isPortExplicit()
                ? ServerConsoleApp.getInitialPort()
                : rememberedPort(ServerConsoleApp.getInitialPort());
        portField.setText(String.valueOf(port));
        ipLabel.setText(describeLocalIps());

        dbLabel.getStyleClass().removeAll("pill-ok", "pill-bad");
        if (ServerConsoleApp.isDatabaseReady()) {
            dbLabel.setText("● MySQL OK");
            dbLabel.getStyleClass().add("pill-ok");
        } else {
            dbLabel.setText("● MySQL chưa kết nối");
            dbLabel.getStyleClass().add("pill-bad");
        }

        setRunningState(false);
        onlineView.refresh();

        MailService.configureFromEnvOrPrefs();
        if (MailService.isConfigured()) {
            smtpHostField.setText(MailService.getSmtpHost());
            smtpPortField.setText(String.valueOf(MailService.getSmtpPort()));
            smtpUserField.setText(MailService.getSmtpUser());
            smtpPassField.setText(PREFS.get("smtpPass", ""));
            smtpFromField.setText(MailService.getFromAddress());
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
    public void onCopySelectedLogs() {
        if (activityView == null) {
            return;
        }
        if (!activityView.copySelectedToClipboard()) {
            showInfoAlert("Sao chép log", "Vui lòng chọn ít nhất một dòng trong bảng Hoạt động.");
        }
    }

    @FXML
    public void onCopyDetailText() {
        if (logDetailArea == null) {
            return;
        }
        String selectedText = logDetailArea.getSelectedText();
        String toCopy = (selectedText != null && !selectedText.isEmpty())
                ? selectedText
                : logDetailArea.getText();
        if (toCopy == null || toCopy.isBlank()) {
            return;
        }
        ClipboardContent content = new ClipboardContent();
        content.putString(toCopy);
        Clipboard.getSystemClipboard().setContent(content);
    }

    @FXML
    public void onExportLog() {
        if (activityView == null) {
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Xuất log hoạt động");
        chooser.setInitialFileName("lancord-log-" + EXPORT_TIME_FORMAT.format(LocalDateTime.now()) + ".txt");
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Text log (*.txt)", "*.txt"),
                new FileChooser.ExtensionFilter("CSV (*.csv)", "*.csv"));

        File target = chooser.showSaveDialog(ownerWindow());
        if (target == null) {
            return;
        }
        try {
            activityView.exportLog(target.toPath());
            showInfoAlert("Xuất log thành công", "Đã lưu log ra file:\n" + target.getAbsolutePath());
        } catch (IOException e) {
            System.err.println("[Console] Không thể xuất log: " + e.getMessage());
            showErrorAlert("Xuất log thất bại", "Không ghi được file log: " + e.getMessage());
        }
    }

    @FXML
    public void onOpenLogFile() {
        if (activityView == null) {
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Mở file log đã lưu");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Log files (*.txt, *.log, *.csv)", "*.txt", "*.log", "*.csv"));

        File source = chooser.showOpenDialog(ownerWindow());
        if (source == null) {
            return;
        }
        try {
            int loaded = activityView.loadFromFile(source.toPath());
            fileModeLabel.setText("Đang xem file log: " + source.getName() + " (" + loaded + " dòng)");
            fileModeBanner.setVisible(true);
            fileModeBanner.setManaged(true);
            if (loaded == 0) {
                showInfoAlert("Mở file log", "File không có dòng sự kiện hợp lệ nào.");
            }
        } catch (IOException e) {
            System.err.println("[Console] Không thể đọc file log: " + e.getMessage());
            showErrorAlert("Mở file log thất bại", "Không đọc được file log: " + e.getMessage());
        }
    }

    @FXML
    public void onBackToLiveLog() {
        if (activityView == null) {
            return;
        }
        activityView.switchToLive();
        fileModeBanner.setVisible(false);
        fileModeBanner.setManaged(false);
    }

    private void onFilterByUser(String username) {
        if (username == null || username.isBlank()) {
            return;
        }
        groupFilter.setValue("Tất cả");
        searchField.setText(username);
        activityTable.requestFocus();
    }

    @FXML
    public void onSaveSmtp() {
        String host = trimOrEmpty(smtpHostField.getText());
        int port = parseSmtpPort(smtpPortField.getText(), 465);
        String user = trimOrEmpty(smtpUserField.getText());
        String pass = trimOrEmpty(smtpPassField.getText());
        String from = trimOrEmpty(smtpFromField.getText());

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
        setFeedback(smtpConnResultLabel, "✓ Đã lưu cấu hình SMTP.", "feedback-ok");
    }

    @FXML
    public void onTestConnection() {
        String hostText = trimOrEmpty(smtpHostField.getText());
        String host = hostText.isEmpty() ? "smtp.gmail.com" : hostText;
        int port = parseSmtpPort(smtpPortField.getText(), 465);
        String user = trimOrEmpty(smtpUserField.getText());
        String pass = trimOrEmpty(smtpPassField.getText());

        if (user.isEmpty() || !user.contains("@")) {
            setFeedback(smtpConnResultLabel, "Vui lòng nhập địa chỉ Email/Username hợp lệ!", "feedback-error");
            return;
        }
        if (pass.isEmpty()) {
            setFeedback(smtpConnResultLabel, "Vui lòng nhập Mật khẩu ứng dụng (App Password)!", "feedback-error");
            return;
        }

        testConnBtn.setDisable(true);
        saveSmtpBtn.setDisable(true);
        setFeedback(smtpConnResultLabel,
                "Đang kiểm tra kết nối và xác thực tới " + host + ":" + port + "...", "feedback-info");

        Thread worker = new Thread(() -> {
            try {
                runtime.testSmtpConnection(host, port, user, pass);
                Platform.runLater(() -> onSmtpConnectionSuccess());
            } catch (Exception e) {
                Platform.runLater(() -> onSmtpConnectionFailure(e.getMessage()));
            }
        }, "SMTP-Conn-Test");
        worker.setDaemon(true);
        worker.start();
    }

    private void onSmtpConnectionSuccess() {
        testConnBtn.setDisable(false);
        saveSmtpBtn.setDisable(false);
        setFeedback(smtpConnResultLabel, "✓ Kết nối và xác thực SMTP thành công!", "feedback-ok");
    }

    private void onSmtpConnectionFailure(String message) {
        testConnBtn.setDisable(false);
        saveSmtpBtn.setDisable(false);
        setFeedback(smtpConnResultLabel, "✗ " + message, "feedback-error");
    }

    @FXML
    public void onTestSmtp() {
        String testEmail = trimOrEmpty(smtpTestEmailField.getText());
        if (testEmail.isEmpty()) {
            setFeedback(smtpTestResultLabel, "Vui lòng nhập email nhận thử nghiệm.", "feedback-error");
            return;
        }
        testSmtpBtn.setDisable(true);
        setFeedback(smtpTestResultLabel, "Đang gửi...", "feedback-muted");

        Thread worker = new Thread(() -> {
            try {
                runtime.testSmtp(testEmail);
                Platform.runLater(() -> onSmtpTestSuccess(testEmail));
            } catch (Exception e) {
                Platform.runLater(() -> onSmtpTestFailure(e.getMessage()));
            }
        }, "SMTP-Test");
        worker.setDaemon(true);
        worker.start();
    }

    private void onSmtpTestSuccess(String testEmail) {
        testSmtpBtn.setDisable(false);
        setFeedback(smtpTestResultLabel, "✓ Gửi thử thành công tới " + testEmail, "feedback-ok");
    }

    private void onSmtpTestFailure(String message) {
        testSmtpBtn.setDisable(false);
        setFeedback(smtpTestResultLabel, "✗ Thất bại: " + message, "feedback-error");
    }

    private void updateSmtpChip() {
        smtpStatusChip.getStyleClass().removeAll("pill-ok", "pill-running");
        if (MailService.isConfigured()) {
            smtpStatusChip.setText("● Đã cấu hình (" + MailService.getSmtpUser() + ")");
            smtpStatusChip.getStyleClass().add("pill-ok");
        } else {
            smtpStatusChip.setText("● Dev-mode (In mã OTP ra Activity Log)");
            smtpStatusChip.getStyleClass().add("pill-running");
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
        if (onlineView != null) {
            onlineView.shutdown();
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
        stateLabel.getStyleClass().removeAll("pill-running", "pill-stopped");
        stateLabel.getStyleClass().add(running ? "pill-running" : "pill-stopped");
        stateLabel.setText(running ? "● Đang chạy · port " + runtime.getPort() : "● Đã dừng");
    }

    /** Đọc port từ ô nhập. Trả -1 (và báo trên log) nếu không hợp lệ. */
    private int readPort() {
        String raw = trimOrEmpty(portField.getText());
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

    private static int parseSmtpPort(String raw, int fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            int parsed = Integer.parseInt(raw.trim());
            return parsed > 0 ? parsed : fallback;
        } catch (NumberFormatException e) {
            System.err.println("[Console] Port SMTP không hợp lệ \"" + raw + "\", dùng mặc định " + fallback);
            return fallback;
        }
    }

    private static void setFeedback(Label label, String message, String cssClass) {
        label.getStyleClass().removeAll("feedback-ok", "feedback-error", "feedback-info", "feedback-muted");
        label.getStyleClass().add(cssClass);
        label.setText(message);
    }

    private static String trimOrEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    private Window ownerWindow() {
        if (activityTable != null && activityTable.getScene() != null) {
            return activityTable.getScene().getWindow();
        }
        return null;
    }

    private void showInfoAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, content);
        alert.setTitle(title);
        alert.setHeaderText(null);
        Window owner = ownerWindow();
        if (owner != null) {
            alert.initOwner(owner);
        }
        alert.showAndWait();
    }

    private void showErrorAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.ERROR, content);
        alert.setTitle(title);
        alert.setHeaderText(null);
        Window owner = ownerWindow();
        if (owner != null) {
            alert.initOwner(owner);
        }
        alert.showAndWait();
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
                String nicName = ((nic.getName() == null ? "" : nic.getName()) + " "
                        + (nic.getDisplayName() == null ? "" : nic.getDisplayName())).toLowerCase(Locale.ROOT);
                if (!nic.isUp() || nic.isLoopback() || nic.isVirtual()) {
                    continue;
                }
                if (nicName.contains("virtualbox") || nicName.contains("host-only") || nicName.contains("vbox")
                        || nicName.contains("vmnet") || nicName.contains("vmware") || nicName.contains("wsl")
                        || nicName.contains("docker") || nicName.contains("hyper-v")
                        || nicName.contains("vethernet") || nicName.contains("veth")
                        || nicName.contains("tailscale") || nicName.contains("radmin")
                        || nicName.contains("hamachi") || nicName.contains("zerotier")
                        || nicName.contains("npcap") || nicName.contains("bluetooth")
                        || nicName.contains("wi-fi direct") || nicName.contains("loopback")
                        || nicName.contains("tap") || nicName.contains("tun")) {
                    continue;
                }
                Enumeration<InetAddress> addresses = nic.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress address = addresses.nextElement();
                    if (address instanceof Inet4Address && !address.isLoopbackAddress() && !address.isLinkLocalAddress()) {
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
