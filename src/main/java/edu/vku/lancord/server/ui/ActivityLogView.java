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
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Bảng "Hoạt động": hiện sự kiện server, kèm lọc theo nhóm, tìm text,
 * ẩn/hiện nội dung tin nhắn, sao chép nhiều dòng, xem/xuất file log.
 * <p>
 * Chỉ được gọi từ FX thread (controller đẩy dữ liệu vào qua {@link #append}).
 */
public class ActivityLogView {

    /** Giữ tối đa 5.000 dòng để bộ nhớ không tăng vô hạn trong một buổi demo dài. */
    private static final int MAX_ROWS = 5_000;

    private final TableView<ServerEvent> table;
    private final ObservableList<ServerEvent> liveItems = FXCollections.observableArrayList();
    private final FilteredList<ServerEvent> liveFiltered;
    private final ObservableList<ServerEvent> fileItems = FXCollections.observableArrayList();
    private final FilteredList<ServerEvent> fileFiltered;

    private ComboBox<String> groupFilter;
    private TextField searchField;
    private CheckBox hideContentCheck;
    private CheckBox pauseCheck;
    private TextArea logDetailArea;
    private Runnable onExportRequested;

    private boolean viewingFile;

    public ActivityLogView(TableView<ServerEvent> table,
                           TableColumn<ServerEvent, String> timeColumn,
                           TableColumn<ServerEvent, String> kindColumn,
                           TableColumn<ServerEvent, String> actorColumn,
                           TableColumn<ServerEvent, String> detailColumn) {
        this.table = table;
        this.liveFiltered = new FilteredList<>(liveItems, event -> true);
        this.fileFiltered = new FilteredList<>(fileItems, event -> true);

        table.setItems(liveFiltered);
        table.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);

        timeColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getTimeText()));
        kindColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().kind().getLabel()));
        kindColumn.setCellFactory(col -> new KindBadgeCell());
        actorColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().actor()));
        detailColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(detailText(cell.getValue())));

        table.setRowFactory(view -> new GroupedRow());
        table.setPlaceholder(new Label("Chưa có hoạt động nào — bấm Khởi động rồi đăng nhập client."));

        installShortcutsAndContextMenu();
    }

    /** Nối các điều khiển lọc và vùng hiển thị chi tiết. Gọi một lần từ {@code initialize()} của controller. */
    public void bindControls(ComboBox<String> groupFilter,
                             TextField searchField,
                             CheckBox hideContentCheck,
                             CheckBox pauseCheck,
                             Button clearButton,
                             TextArea logDetailArea,
                             Runnable onExportRequested) {
        this.groupFilter = groupFilter;
        this.searchField = searchField;
        this.hideContentCheck = hideContentCheck;
        this.pauseCheck = pauseCheck;
        this.logDetailArea = logDetailArea;
        this.onExportRequested = onExportRequested;

        groupFilter.setItems(FXCollections.observableArrayList(EventKind.GROUPS));
        groupFilter.getSelectionModel().selectFirst();
        groupFilter.valueProperty().addListener((observable, oldValue, newValue) -> applyFilter());
        searchField.textProperty().addListener((observable, oldValue, newValue) -> applyFilter());
        hideContentCheck.selectedProperty().addListener((observable, oldValue, newValue) -> onHideContentToggled());
        clearButton.setOnAction(event -> clearCurrent());
        table.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldValue, newValue) -> updateDetailArea(newValue));

        applyFilter();
    }

    /** Thêm một lô sự kiện mới vào live log (luôn ghi nhận kể cả khi đang xem file log). */
    public void append(List<ServerEvent> batch) {
        if (batch.isEmpty()) {
            return;
        }
        liveItems.addAll(batch);
        int excess = liveItems.size() - MAX_ROWS;
        if (excess > 0) {
            liveItems.remove(0, excess);
        }
        if (!viewingFile) {
            boolean autoScroll = pauseCheck == null || !pauseCheck.isSelected();
            if (autoScroll && !liveFiltered.isEmpty()) {
                table.scrollTo(liveFiltered.size() - 1);
            }
        }
    }

    /** Số dòng live đang giữ trong bộ nhớ. */
    public int size() {
        return liveItems.size();
    }

    public boolean isViewingFile() {
        return viewingFile;
    }

    /** Định dạng các dòng đang chọn để đưa vào clipboard. */
    public String formatSelectedForClipboard() {
        ObservableList<ServerEvent> selected = table.getSelectionModel().getSelectedItems();
        if (selected == null || selected.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < selected.size(); i++) {
            ServerEvent event = selected.get(i);
            if (event == null) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(System.lineSeparator());
            }
            sb.append(exportLineFor(event));
        }
        return sb.toString();
    }

    /** Sao chép các dòng đang chọn trong bảng vào system clipboard. */
    public boolean copySelectedToClipboard() {
        String text = formatSelectedForClipboard();
        if (text.isEmpty()) {
            return false;
        }
        ClipboardContent content = new ClipboardContent();
        content.putString(text);
        Clipboard.getSystemClipboard().setContent(content);
        return true;
    }

    /** Xuất danh sách đang hiển thị (theo bộ lọc hiện tại) ra file `.csv` hoặc `.txt`/`.log`. */
    public void exportLog(Path targetFile) throws IOException {
        List<ServerEvent> source = viewingFile ? fileFiltered : liveFiltered;
        String fileName = targetFile.getFileName().toString().toLowerCase(Locale.ROOT);
        boolean isCsv = fileName.endsWith(".csv");

        try (BufferedWriter writer = Files.newBufferedWriter(targetFile, StandardCharsets.UTF_8)) {
            if (isCsv) {
                // UTF-8 BOM để Excel mở tiếng Việt không bị lỗi dấu.
                writer.write('\uFEFF');
                writer.write("Thời gian,Hoạt động,Nhóm,Người dùng,Chi tiết");
                writer.newLine();
                for (ServerEvent event : source) {
                    writer.write(csvCell(event.getFullTimeText()));
                    writer.write(',');
                    writer.write(csvCell(event.kind().getLabel()));
                    writer.write(',');
                    writer.write(csvCell(event.kind().getGroup()));
                    writer.write(',');
                    writer.write(csvCell(event.actor()));
                    writer.write(',');
                    writer.write(csvCell(detailText(event)));
                    writer.newLine();
                }
            } else {
                for (ServerEvent event : source) {
                    writer.write(exportLineFor(event));
                    writer.newLine();
                }
            }
        }
    }

    /** Đọc file log đã xuất (.txt, .log, .csv) và chuyển bảng sang chế độ xem file (live log vẫn ghi ngầm). */
    public int loadFromFile(Path sourceFile) throws IOException {
        String content = Files.readString(sourceFile, StandardCharsets.UTF_8);
        if (content.startsWith("\uFEFF")) {
            content = content.substring(1);
        }
        String fileName = sourceFile.getFileName().toString().toLowerCase(Locale.ROOT);
        boolean isCsv = fileName.endsWith(".csv");

        List<ServerEvent> parsed = isCsv ? parseCsvContent(content) : parseTextContent(content);
        viewingFile = true;
        fileItems.setAll(parsed);
        table.setItems(fileFiltered);
        applyFilter();
        updateDetailArea(null);
        if (!fileFiltered.isEmpty()) {
            table.scrollTo(0);
        }
        return parsed.size();
    }

    private static List<ServerEvent> parseTextContent(String content) {
        List<ServerEvent> parsed = new ArrayList<>();
        String[] lines = content.split("\\R");
        for (String line : lines) {
            if (line == null || line.isBlank()) {
                continue;
            }
            ServerEvent event = ServerEvent.fromExportLine(line);
            if (event != null) {
                parsed.add(event);
            }
        }
        return parsed;
    }

    private static List<ServerEvent> parseCsvContent(String content) {
        List<ServerEvent> parsed = new ArrayList<>();
        List<List<String>> rows = parseCsvRows(content);
        for (int i = 0; i < rows.size(); i++) {
            List<String> row = rows.get(i);
            if (row.isEmpty() || (row.size() == 1 && row.get(0).isBlank())) {
                continue;
            }
            if (i == 0 && "Thời gian".equalsIgnoreCase(row.get(0).trim())) {
                continue;
            }
            if (row.size() >= 5) {
                parsed.add(ServerEvent.fromCsvColumns(row.get(0), row.get(1), row.get(3), row.get(4)));
            } else {
                ServerEvent fallback = ServerEvent.fromExportLine(String.join(",", row));
                if (fallback != null) {
                    parsed.add(fallback);
                }
            }
        }
        return parsed;
    }

    private static List<List<String>> parseCsvRows(String content) {
        List<List<String>> rows = new ArrayList<>();
        List<String> currentRow = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < content.length(); i++) {
            char c = content.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < content.length() && content.charAt(i + 1) == '"') {
                        field.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    field.append(c);
                }
            } else if (c == '"') {
                inQuotes = true;
            } else if (c == ',') {
                currentRow.add(field.toString());
                field.setLength(0);
            } else if (c == '\r' || c == '\n') {
                if (c == '\r' && i + 1 < content.length() && content.charAt(i + 1) == '\n') {
                    i++;
                }
                currentRow.add(field.toString());
                field.setLength(0);
                rows.add(currentRow);
                currentRow = new ArrayList<>();
            } else {
                field.append(c);
            }
        }
        if (field.length() > 0 || !currentRow.isEmpty()) {
            currentRow.add(field.toString());
            rows.add(currentRow);
        }
        return rows;
    }

    /** Thoát chế độ xem file, quay lại luồng live log hiện tại. */
    public void switchToLive() {
        viewingFile = false;
        fileItems.clear();
        table.setItems(liveFiltered);
        applyFilter();
        updateDetailArea(table.getSelectionModel().getSelectedItem());
        boolean autoScroll = pauseCheck == null || !pauseCheck.isSelected();
        if (autoScroll && !liveFiltered.isEmpty()) {
            table.scrollTo(liveFiltered.size() - 1);
        }
    }

    /** Xoá toàn bộ dòng của danh sách đang xem (live hoặc file). */
    public void clearCurrent() {
        if (viewingFile) {
            fileItems.clear();
        } else {
            liveItems.clear();
        }
        updateDetailArea(null);
    }

    public void clearLive() {
        liveItems.clear();
        if (!viewingFile) {
            updateDetailArea(null);
        }
    }

    private void installShortcutsAndContextMenu() {
        KeyCodeCombination copyCombo = new KeyCodeCombination(KeyCode.C, KeyCombination.CONTROL_DOWN);
        table.setOnKeyPressed(keyEvent -> {
            if (copyCombo.match(keyEvent)) {
                copySelectedToClipboard();
                keyEvent.consume();
            }
        });

        MenuItem copyItem = new MenuItem("Sao chép dòng đã chọn");
        copyItem.setOnAction(event -> copySelectedToClipboard());

        MenuItem exportItem = new MenuItem("Xuất log đang hiển thị...");
        exportItem.setOnAction(event -> {
            if (onExportRequested != null) {
                onExportRequested.run();
            }
        });

        ContextMenu menu = new ContextMenu(copyItem, exportItem);
        table.setContextMenu(menu);
    }

    private void onHideContentToggled() {
        table.refresh();
        updateDetailArea(table.getSelectionModel().getSelectedItem());
    }

    private void updateDetailArea(ServerEvent selected) {
        if (logDetailArea == null) {
            return;
        }
        if (selected == null) {
            logDetailArea.clear();
            return;
        }
        logDetailArea.setText(detailedText(selected));
    }

    private void applyFilter() {
        liveFiltered.setPredicate(this::matches);
        fileFiltered.setPredicate(this::matches);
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

    private boolean isHidingChat(ServerEvent event) {
        boolean hiding = hideContentCheck != null && hideContentCheck.isSelected();
        return hiding && (event.kind() == EventKind.CHAT_DM || event.kind() == EventKind.CHAT_GROUP);
    }

    /** Che phần nội dung tin nhắn khi checkbox "Ẩn nội dung tin nhắn" đang bật. */
    private String detailText(ServerEvent event) {
        if (!isHidingChat(event)) {
            return event.detail();
        }
        int marker = event.detail().lastIndexOf(':');
        if (marker < 0) {
            return "(nội dung đang ẩn)";
        }
        return event.detail().substring(0, marker + 1) + " (nội dung đang ẩn)";
    }

    private String detailedText(ServerEvent event) {
        if (!isHidingChat(event)) {
            return event.toDetailedText();
        }
        String rawDetail = event.detail();
        String masked = detailText(event);
        String full = event.toDetailedText();
        if (!rawDetail.isEmpty()) {
            int idx = full.lastIndexOf(rawDetail);
            if (idx >= 0) {
                return full.substring(0, idx) + masked + full.substring(idx + rawDetail.length());
            }
        }
        return full + System.lineSeparator() + "Chi tiết: " + masked;
    }

    private String exportLineFor(ServerEvent event) {
        if (!isHidingChat(event)) {
            return event.toExportLine();
        }
        ServerEvent maskedEvent = new ServerEvent(
                event.timeMillis(), event.kind(), event.actor(), detailText(event));
        return maskedEvent.toExportLine();
    }

    private static String csvCell(String value) {
        String safe = value == null ? "" : value;
        String escaped = safe.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }

    private static String categorySuffix(EventKind kind) {
        switch (kind) {
            case SERVER_START:
            case SERVER_STOP:
                return "system";
            case CLIENT_CONNECT:
                return "connect";
            case CLIENT_DISCONNECT:
                return "logout";
            case LOGIN_OK:
            case REGISTER_OK:
            case SESSION_REPLACED:
                return "login";
            case CHAT_DM:
            case CHAT_GROUP:
            case HISTORY_LOAD:
                return "chat";
            case FILE_UPLOAD_START:
            case FILE_UPLOAD_DONE:
            case FILE_DOWNLOAD:
                return "file";
            case LIVE_START:
            case LIVE_STOP:
            case CALL_REQUEST:
            case CALL_ACCEPT:
            case CALL_REJECT:
                return "call";
            default:
                return "error";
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
            getStyleClass().add("row-" + categorySuffix(item.kind()));
        }
    }

    /** Cell cột "Hoạt động" hiển thị nhãn sự kiện dưới dạng pill phẳng. */
    private static final class KindBadgeCell extends TableCell<ServerEvent, String> {
        private final Label badge = new Label();

        private KindBadgeCell() {
            badge.getStyleClass().add("kind-pill");
        }

        @Override
        protected void updateItem(String item, boolean empty) {
            super.updateItem(item, empty);
            badge.getStyleClass().removeIf(styleClass -> styleClass.startsWith("kind-")
                    && !"kind-pill".equals(styleClass));
            if (empty || item == null) {
                setGraphic(null);
                setText(null);
                return;
            }
            ServerEvent rowEvent = getTableRow() == null ? null : getTableRow().getItem();
            String suffix = rowEvent == null ? "system" : categorySuffix(rowEvent.kind());
            badge.getStyleClass().add("kind-" + suffix);
            badge.setText(item);
            setGraphic(badge);
            setText(null);
        }
    }
}
