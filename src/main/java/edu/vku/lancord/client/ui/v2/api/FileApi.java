package edu.vku.lancord.client.ui.v2.api;

import edu.vku.lancord.common.model.FileMetadata;

import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;

/**
 * Gửi/nhận file, ảnh, audio. Callback chạy trên JavaFX Application Thread,
 * trừ {@code onProgress} (chạy trên thread nền, cập nhật UI phải tự bọc runLater).
 */
public interface FileApi {

    void upload(File file, String contextType, int contextId,
                Consumer<FileMetadata> done, Consumer<String> onError);

    /** Tải file về {@code client_downloads/<user>/} và trả đường dẫn đã lưu. */
    void download(FileMetadata meta, Consumer<Path> done, Consumer<String> onError);

    /**
     * Nạp file media vào cache cục bộ {@code client_downloads/<user>/media/} (single-flight theo fileId).
     * Nếu file đã tồn tại trong cache thì trả về ngay, không gửi request trùng.
     */
    void fetch(FileMetadata meta, Consumer<Path> done, Consumer<String> onError);

    void listFiles(String contextType, int contextId, Consumer<List<FileMetadata>> done);

    /** Người khác upload file vào hội thoại mình đang xem (FILE_UPLOAD_NOTIFY). */
    EventSubscription onFileReceived(Consumer<FileMetadata> listener);
}
