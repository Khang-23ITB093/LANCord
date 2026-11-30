package edu.vku.lancord.server.ui;

import edu.vku.lancord.common.model.User;
import edu.vku.lancord.server.core.ClientHandler;
import edu.vku.lancord.server.core.ServerManager;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * Danh sách "Đang online" và thẻ "Chi tiết người dùng": đọc ảnh chụp từ {@link ServerManager#snapshotOnline()}.
 * Chỉ gọi từ FX thread; mọi phân giải file avatar đều chạy nền để không chặn FX thread.
 */
public class OnlineUsersView {

    private static final String[] AVATAR_COLORS = {
            "#0068FF", "#16A34A", "#D97706", "#7C3AED",
            "#DB2777", "#0891B2", "#4F46E5", "#059669"
    };

    private static final double LIST_AVATAR_SIZE = 36.0;
    private static final double DETAIL_AVATAR_SIZE = 48.0;

    private final ListView<ClientHandler> listView;
    private final Label titleLabel;
    private final StackPane detailAvatarHost;
    private final Label detailDisplayNameLabel;
    private final Label detailUsernameLabel;
    private final Label detailEndpointLabel;
    private final Label detailSinceLabel;
    private final Button filterUserLogsButton;
    private final Consumer<String> onFilterUserLogs;

    private final List<ClientHandler> shown = new ArrayList<>();
    private final Map<String, Path> resolvedPathCache = new HashMap<>();
    private final Set<String> resolvingAvatarKeys = new HashSet<>();
    private final Map<String, Image> avatarCache = new HashMap<>();
    private final ExecutorService avatarResolver = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "Console-Avatar-Resolver");
        thread.setDaemon(true);
        return thread;
    });

    private ClientHandler lastDetailHandler;
    private String lastDetailAvatarKey;
    private String lastDetailDisplayName;

    public OnlineUsersView(ListView<ClientHandler> listView,
                           Label titleLabel,
                           StackPane detailAvatarHost,
                           Label detailDisplayNameLabel,
                           Label detailUsernameLabel,
                           Label detailEndpointLabel,
                           Label detailSinceLabel,
                           Button filterUserLogsButton,
                           Consumer<String> onFilterUserLogs) {
        this.listView = listView;
        this.titleLabel = titleLabel;
        this.detailAvatarHost = detailAvatarHost;
        this.detailDisplayNameLabel = detailDisplayNameLabel;
        this.detailUsernameLabel = detailUsernameLabel;
        this.detailEndpointLabel = detailEndpointLabel;
        this.detailSinceLabel = detailSinceLabel;
        this.filterUserLogsButton = filterUserLogsButton;
        this.onFilterUserLogs = onFilterUserLogs;

        this.listView.setCellFactory(view -> new OnlineUserCell());
        this.listView.setPlaceholder(new Label("Không có ai online"));
        this.listView.getSelectionModel().selectedItemProperty().addListener(
                (obs, oldVal, newVal) -> updateDetailCard(newVal));
        this.filterUserLogsButton.setOnAction(event -> handleFilterSelectedUser());

        updateDetailCard(null);
    }

    /** Cập nhật danh sách và thẻ chi tiết; giữ nguyên người dùng đang chọn nếu còn online. */
    public void refresh() {
        List<ClientHandler> snapshot = ServerManager.snapshotOnline();
        snapshot.sort(Comparator.comparingInt(OnlineUsersView::userIdOf));
        titleLabel.setText("Đang online (" + snapshot.size() + ")");

        ClientHandler selected = listView.getSelectionModel().getSelectedItem();
        if (sameHandlers(snapshot)) {
            listView.refresh();
            updateDetailCard(selected);
            return;
        }

        shown.clear();
        shown.addAll(snapshot);
        listView.getItems().setAll(snapshot);

        if (selected != null && snapshot.contains(selected)) {
            listView.getSelectionModel().select(selected);
            updateDetailCard(selected);
        } else {
            listView.getSelectionModel().clearSelection();
            updateDetailCard(null);
        }
    }

    /** Dừng thread nền phân giải avatar khi đóng console. */
    public void shutdown() {
        avatarResolver.shutdownNow();
    }

    private void handleFilterSelectedUser() {
        if (onFilterUserLogs == null) {
            return;
        }
        ClientHandler selected = listView.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        User user = selected.getUser();
        if (user == null || user.getUsername() == null || user.getUsername().isBlank()) {
            return;
        }
        onFilterUserLogs.accept(user.getUsername());
    }

    private void updateDetailCard(ClientHandler handler) {
        if (handler == null) {
            if (lastDetailHandler != null || detailAvatarHost.getChildren().isEmpty()) {
                detailAvatarHost.getChildren().setAll(buildPlaceholderAvatar(DETAIL_AVATAR_SIZE));
            }
            lastDetailHandler = null;
            lastDetailAvatarKey = null;
            lastDetailDisplayName = null;
            detailDisplayNameLabel.setText("Chọn một người dùng để xem chi tiết");
            detailUsernameLabel.setText("—");
            detailEndpointLabel.setText("—");
            detailSinceLabel.setText("—");
            filterUserLogsButton.setDisable(true);
            return;
        }

        User user = handler.getUser();
        String displayName = displayNameText(user);
        String avatarKey = user == null ? "" : Objects.toString(user.getAvatarPath(), "");

        if (handler != lastDetailHandler
                || !Objects.equals(avatarKey, lastDetailAvatarKey)
                || !Objects.equals(displayName, lastDetailDisplayName)) {
            detailAvatarHost.getChildren().setAll(buildAvatarNode(user, DETAIL_AVATAR_SIZE));
            lastDetailHandler = handler;
            lastDetailAvatarKey = avatarKey;
            lastDetailDisplayName = displayName;
        }

        detailDisplayNameLabel.setText(displayName);
        if (user != null) {
            detailUsernameLabel.setText("@" + user.getUsername() + " · #" + user.getId());
            filterUserLogsButton.setDisable(user.getUsername() == null || user.getUsername().isBlank());
        } else {
            detailUsernameLabel.setText("Chưa xác thực");
            filterUserLogsButton.setDisable(true);
        }
        detailEndpointLabel.setText(handler.getRemoteEndpoint());
        detailSinceLabel.setText(durationText(System.currentTimeMillis() - handler.getConnectedAt()));
    }

    private Node buildPlaceholderAvatar(double size) {
        double radius = size / 2.0;
        StackPane container = new StackPane();
        container.setMinSize(size, size);
        container.setPrefSize(size, size);
        container.setMaxSize(size, size);

        Circle circle = new Circle(radius, Color.web("#E5E7EB"));
        Label label = new Label("?");
        label.setStyle("-fx-text-fill: #6B7280; -fx-font-weight: bold; -fx-font-size: "
                + Math.round(size * 0.40) + "px;");
        container.getChildren().addAll(circle, label);
        return container;
    }

    private Node buildAvatarNode(User user, double size) {
        double radius = size / 2.0;
        StackPane wrapper = new StackPane();
        wrapper.setMinSize(size, size);
        wrapper.setPrefSize(size, size);
        wrapper.setMaxSize(size, size);

        StackPane avatarBody = new StackPane();
        avatarBody.setMinSize(size, size);
        avatarBody.setPrefSize(size, size);
        avatarBody.setMaxSize(size, size);
        avatarBody.setClip(new Circle(radius, radius, radius));

        String bgHex = pickAvatarColor(user);
        Circle fallbackCircle = new Circle(radius, Color.web(bgHex));
        Label initialsLabel = new Label(initialsOf(user));
        initialsLabel.setStyle("-fx-text-fill: #FFFFFF; -fx-font-weight: bold; -fx-font-size: "
                + Math.round(size * 0.38) + "px;");
        avatarBody.getChildren().addAll(fallbackCircle, initialsLabel);

        Image image = resolveAvatarImage(user, size);
        if (image != null) {
            ImageView imageView = new ImageView(image);
            imageView.setFitWidth(size);
            imageView.setFitHeight(size);
            imageView.setPreserveRatio(true);
            imageView.setSmooth(true);
            imageView.visibleProperty().bind(image.errorProperty().not());
            avatarBody.getChildren().add(imageView);
        }

        double dotRadius = size <= 40.0 ? 4.5 : 5.5;
        Circle onlineDot = new Circle(dotRadius, Color.web(user != null ? "#16A34A" : "#9CA3AF"));
        onlineDot.setStroke(Color.WHITE);
        onlineDot.setStrokeWidth(2.0);
        StackPane.setAlignment(onlineDot, Pos.BOTTOM_RIGHT);

        wrapper.getChildren().addAll(avatarBody, onlineDot);
        return wrapper;
    }

    private Image resolveAvatarImage(User user, double targetSize) {
        if (user == null || user.getAvatarPath() == null || user.getAvatarPath().isBlank()) {
            return null;
        }
        String avatarKey = user.getAvatarPath().trim();
        if (!resolvedPathCache.containsKey(avatarKey)) {
            requestResolveAvatarAsync(avatarKey);
            return null;
        }
        Path path = resolvedPathCache.get(avatarKey);
        if (path == null) {
            return null;
        }
        String cacheKey = path.toAbsolutePath().toString();
        Image cached = avatarCache.get(cacheKey);
        if (cached != null && !cached.isError()) {
            return cached;
        }
        try {
            double reqSize = Math.max(targetSize * 2.0, 96.0);
            Image image = new Image(path.toUri().toString(), reqSize, reqSize, true, true, true);
            avatarCache.put(cacheKey, image);
            return image;
        } catch (RuntimeException e) {
            System.err.println("[OnlineUsersView] Không nạp được avatar " + path + ": " + e.getMessage());
            return null;
        }
    }

    private void requestResolveAvatarAsync(String avatarKey) {
        if (!resolvingAvatarKeys.add(avatarKey)) {
            return;
        }
        avatarResolver.submit(() -> {
            Path resolved = null;
            try {
                resolved = ServerManager.resolveAvatarFile(avatarKey);
            } catch (RuntimeException e) {
                System.err.println("[OnlineUsersView] Lỗi phân giải avatar '" + avatarKey + "': " + e.getMessage());
            }
            final Path finalPath = resolved;
            Platform.runLater(() -> onAvatarPathResolved(avatarKey, finalPath));
        });
    }

    private void onAvatarPathResolved(String avatarKey, Path resolved) {
        resolvingAvatarKeys.remove(avatarKey);
        resolvedPathCache.put(avatarKey, resolved);
        if (resolved != null) {
            listView.refresh();
            lastDetailAvatarKey = null;
            updateDetailCard(listView.getSelectionModel().getSelectedItem());
        }
    }

    private boolean sameHandlers(List<ClientHandler> snapshot) {
        if (snapshot.size() != shown.size()) {
            return false;
        }
        for (int i = 0; i < snapshot.size(); i++) {
            if (snapshot.get(i) != shown.get(i)) {
                return false;
            }
        }
        return true;
    }

    private static int userIdOf(ClientHandler handler) {
        User user = handler.getUser();
        return user == null ? Integer.MAX_VALUE : user.getId();
    }

    private static String displayNameText(User user) {
        if (user == null) {
            return "Chưa đăng nhập";
        }
        String name = user.getDisplayName();
        if (name == null || name.isBlank()) {
            return user.getUsername() != null ? user.getUsername() : "Chưa đăng nhập";
        }
        return name;
    }

    private static String initialsOf(User user) {
        if (user == null) {
            return "?";
        }
        String name = displayNameText(user).trim();
        if (name.isEmpty()) {
            return "?";
        }
        String[] parts = name.split("\\s+");
        if (parts.length >= 2) {
            char first = parts[0].charAt(0);
            char last = parts[parts.length - 1].charAt(0);
            return ("" + first + last).toUpperCase(Locale.ROOT);
        }
        return name.substring(0, Math.min(2, name.length())).toUpperCase(Locale.ROOT);
    }

    private static String pickAvatarColor(User user) {
        if (user == null) {
            return "#9CA3AF";
        }
        int index = Math.abs(user.getId()) % AVATAR_COLORS.length;
        return AVATAR_COLORS[index];
    }

    private static String durationText(long millis) {
        long seconds = Math.max(0, millis / 1000);
        if (seconds < 60) {
            return seconds + " giây";
        }
        long minutes = seconds / 60;
        if (minutes < 60) {
            return minutes + " phút";
        }
        return (minutes / 60) + " giờ " + (minutes % 60) + " phút";
    }

    /** Cell hiển thị một client đang kết nối trong ListView. */
    private final class OnlineUserCell extends ListCell<ClientHandler> {

        private final HBox root = new HBox(10.0);
        private final StackPane avatarSlot = new StackPane();
        private final VBox nameBox = new VBox(2.0);
        private final Label nameLabel = new Label();
        private final Label subLabel = new Label();
        private final VBox metaBox = new VBox(3.0);
        private final Label endpointLabel = new Label();
        private final Label durationLabel = new Label();

        private OnlineUserCell() {
            root.setAlignment(Pos.CENTER_LEFT);
            root.getStyleClass().add("online-row");

            avatarSlot.setMinSize(LIST_AVATAR_SIZE, LIST_AVATAR_SIZE);
            avatarSlot.setPrefSize(LIST_AVATAR_SIZE, LIST_AVATAR_SIZE);
            avatarSlot.setMaxSize(LIST_AVATAR_SIZE, LIST_AVATAR_SIZE);

            nameLabel.getStyleClass().add("online-name");
            subLabel.getStyleClass().add("online-sub");
            nameBox.getChildren().addAll(nameLabel, subLabel);
            HBox.setHgrow(nameBox, Priority.ALWAYS);

            metaBox.setAlignment(Pos.CENTER_RIGHT);
            endpointLabel.getStyleClass().add("endpoint-chip");
            durationLabel.getStyleClass().add("duration-chip");
            metaBox.getChildren().addAll(endpointLabel, durationLabel);

            root.getChildren().addAll(avatarSlot, nameBox, metaBox);
        }

        @Override
        protected void updateItem(ClientHandler handler, boolean empty) {
            super.updateItem(handler, empty);
            if (empty || handler == null) {
                setGraphic(null);
                setText(null);
                return;
            }
            User user = handler.getUser();
            avatarSlot.getChildren().setAll(buildAvatarNode(user, LIST_AVATAR_SIZE));
            nameLabel.setText(displayNameText(user));
            if (user != null) {
                subLabel.setText("@" + user.getUsername() + " · #" + user.getId());
            } else {
                subLabel.setText("Chưa xác thực");
            }
            endpointLabel.setText(handler.getRemoteEndpoint());
            durationLabel.setText(durationText(System.currentTimeMillis() - handler.getConnectedAt()));
            setGraphic(root);
            setText(null);
        }
    }
}
