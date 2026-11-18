package edu.vku.lancord.server.ui;

import edu.vku.lancord.server.observe.EventKind;
import edu.vku.lancord.server.observe.ServerEvent;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.util.List;
import java.util.Locale;

/**
 * Bảng "Hoạt động": hiện sự kiện server, kèm lọc theo nhóm, tìm text,
 * ẩn/hiện nội dung tin nhắn, tạm dừng tự cuộn và xoá log.
 * <p>
 * Chỉ được gọi từ FX thread (controller đẩy dữ liệu vào qua {@link #append}).
 */
public class ActivityLogView {

    /** Giữ tối đa 5.000 dòng để bộ nhớ không tăng vô hạn trong một buổi demo dài. */
    private static final int MAX_ROWS = 5_000;

    private final TableView<ServerEvent> table;
    private final ObservableList<ServerEvent> items = FXCollections.observableArrayList();
    private final FilteredList<ServerEvent> filtered;

    private ComboBox<String> groupFilter;
    private TextField searchField;
    private CheckBox hideContentCheck;
    private CheckBox pauseCheck;

    public ActivityLogView(TableView<ServerEvent> table,
                           TableColumn<ServerEvent, String> timeColumn,
                           TableColumn<ServerEvent, String> kindColumn,
                           TableColumn<ServerEvent, String> actorColumn,
                           TableColumn<ServerEvent, String> detailColumn) {
        this.table = table;
        this.filtered = new FilteredList<>(items, event -> true);
        table.setItems(filtered);

        timeColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getTimeText()));
        kindColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().kind().getLabel()));
        actorColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().actor()));
        detailColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(detailText(cell.getValue())));

        table.setRowFactory(view -> new GroupedRow());
        table.setPlaceholder(new Label("Chưa có hoạt động nào — bấm Start rồi đăng nhập client."));
    }

    /** Nối các điều khiển lọc. Gọi một lần từ {@code initialize()} của controller. */
    public void bindFilters(ComboBox<String> groupFilter, TextField searchField,
                            CheckBox hideContentCheck, CheckBox pauseCheck, Button clearButton) {
        this.groupFilter = groupFilter;
        this.searchField = searchField;
        this.hideContentCheck = hideContentCheck;
        this.pauseCheck = pauseCheck;

        groupFilter.setItems(FXCollections.observableArrayList(EventKind.GROUPS));
        groupFilter.getSelectionModel().selectFirst();
        groupFilter.valueProperty().addListener((observable, oldValue, newValue) -> applyFilter());
        searchField.textProperty().addListener((observable, oldValue, newValue) -> applyFilter());
        hideContentCheck.selectedProperty().addListener((observable, oldValue, newValue) -> table.refresh());
        clearButton.setOnAction(event -> items.clear());
        applyFilter();
    }

    /** Thêm một lô sự kiện mới (đã lấy từ {@code ServerEventBus.drain}). */
    public void append(List<ServerEvent> batch) {
        if (batch.isEmpty()) {
            return;
        }
        items.addAll(batch);
        int excess = items.size() - MAX_ROWS;
        if (excess > 0) {
            items.remove(0, excess);
        }
        boolean autoScroll = pauseCheck == null || !pauseCheck.isSelected();
        if (autoScroll && !filtered.isEmpty()) {
            table.scrollTo(filtered.size() - 1);
        }
    }

    /** Số dòng đang giữ trong bộ nhớ (đã tính cả dòng bị lọc khỏi màn hình). */
    public int size() {
        return items.size();
    }

    private void applyFilter() {
        filtered.setPredicate(this::matches);
    }

    private boolean matches(ServerEvent event) {
        String group = groupFilter == null ? null : groupFilter.getValue();
        if (group != null && !"Tất cả".equals(group) && !group.equals(event.kind().getGroup())) {
            return false;
        }
        String raw = searchField == null ? null : searchField.getText();
        if (raw == null || raw.isBlank()) {
            return true;
        }
        String needle = raw.trim().toLowerCase(Locale.ROOT);
        return containsIgnoreCase(event.actor(), needle)
                || containsIgnoreCase(event.detail(), needle)
                || containsIgnoreCase(event.kind().getLabel(), needle);
    }

    private static boolean containsIgnoreCase(String haystack, String loweredNeedle) {
        return haystack != null && haystack.toLowerCase(Locale.ROOT).contains(loweredNeedle);
    }

    /** Che phần nội dung tin nhắn khi checkbox "Ẩn nội dung" đang bật. */
    private String detailText(ServerEvent event) {
        boolean hiding = hideContentCheck != null && hideContentCheck.isSelected();
        boolean isChat = event.kind() == EventKind.CHAT_DM || event.kind() == EventKind.CHAT_GROUP;
        if (!hiding || !isChat) {
            return event.detail();
        }
        int marker = event.detail().lastIndexOf(':');
        if (marker < 0) {
            return "(nội dung đang ẩn)";
        }
        return event.detail().substring(0, marker + 1) + " (nội dung đang ẩn)";
    }

    private static String cssClassFor(EventKind kind) {
        switch (kind) {
            case SERVER_START:
            case SERVER_STOP:
                return "row-system";
            case CLIENT_CONNECT:
                return "row-connect";
            case CLIENT_DISCONNECT:
                return "row-logout";
            case LOGIN_OK:
            case REGISTER_OK:
            case SESSION_REPLACED:
                return "row-login";
            case CHAT_DM:
            case CHAT_GROUP:
            case HISTORY_LOAD:
                return "row-chat";
            case FILE_UPLOAD_START:
            case FILE_UPLOAD_DONE:
            case FILE_DOWNLOAD:
                return "row-file";
            case LIVE_START:
            case LIVE_STOP:
            case CALL_REQUEST:
            case CALL_ACCEPT:
            case CALL_REJECT:
                return "row-call";
            default:
                return "row-error";
        }
    }

    /** Dòng bảng tự gắn class màu theo nhóm sự kiện. */
    private static final class GroupedRow extends TableRow<ServerEvent> {
        @Override
        protected void updateItem(ServerEvent item, boolean empty) {
            super.updateItem(item, empty);
            getStyleClass().removeIf(styleClass -> styleClass.startsWith("row-"));
            if (empty || item == null) {
                return;
            }
            getStyleClass().add(cssClassFor(item.kind()));
        }
    }
}
