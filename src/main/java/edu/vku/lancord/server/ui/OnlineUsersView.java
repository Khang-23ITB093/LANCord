package edu.vku.lancord.server.ui;

import edu.vku.lancord.common.model.User;
import edu.vku.lancord.server.core.ClientHandler;
import edu.vku.lancord.server.core.ServerManager;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Bảng "Đang online": đọc ảnh chụp từ {@link ServerManager#snapshotOnline()}.
 * Chỉ gọi từ FX thread.
 */
public class OnlineUsersView {

    private final TableView<ClientHandler> table;
    private final Label title;
    private final List<ClientHandler> shown = new ArrayList<>();

    public OnlineUsersView(TableView<ClientHandler> table, Label title,
                          TableColumn<ClientHandler, String> idColumn,
                          TableColumn<ClientHandler, String> userColumn,
                          TableColumn<ClientHandler, String> ipColumn,
                          TableColumn<ClientHandler, String> sinceColumn) {
        this.table = table;
        this.title = title;

        idColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(userIdText(cell.getValue())));
        userColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(userNameText(cell.getValue())));
        ipColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getRemoteAddress()));
        sinceColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                durationText(System.currentTimeMillis() - cell.getValue().getConnectedAt())));

        table.setPlaceholder(new Label("Không có ai online"));
    }

    /** Cập nhật bảng. Danh sách không đổi thì chỉ vẽ lại (giữ nguyên dòng đang chọn). */
    public void refresh() {
        List<ClientHandler> snapshot = ServerManager.snapshotOnline();
        snapshot.sort(Comparator.comparingInt(OnlineUsersView::userIdOf));
        title.setText("Đang online (" + snapshot.size() + ")");

        if (sameHandlers(snapshot)) {
            table.refresh();
            return;
        }
        shown.clear();
        shown.addAll(snapshot);
        table.getItems().setAll(snapshot);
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

    private static String userIdText(ClientHandler handler) {
        User user = handler.getUser();
        return user == null ? "-" : "#" + user.getId();
    }

    private static String userNameText(ClientHandler handler) {
        User user = handler.getUser();
        return user == null ? "chưa đăng nhập" : user.getUsername();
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
}
