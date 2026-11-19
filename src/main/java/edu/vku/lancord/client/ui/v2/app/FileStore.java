package edu.vku.lancord.client.ui.v2.app;

import edu.vku.lancord.client.ui.v2.state.AppState;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Thư mục làm việc của client v2: file tải về, avatar cache, bản ghi âm tạm.
 * Tách khỏi {@code ClientMain.getDownloadDir()} (v1 dùng user của LoginController).
 */
public final class FileStore {

    private FileStore() {
    }

    public static String currentUsername() {
        if (AppState.getInstance().getCurrentUser() != null) {
            String name = AppState.getInstance().getCurrentUser().getUsername();
            if (name != null && !name.isBlank()) {
                return name.replaceAll("[^a-zA-Z0-9._-]", "_");
            }
        }
        return "default";
    }

    public static Path baseDir() {
        return Paths.get("client_downloads", currentUsername());
    }

    public static Path downloadDir() {
        return ensure(baseDir().resolve("downloads"));
    }

    public static Path avatarDir() {
        return ensure(baseDir().resolve("avatars"));
    }

    public static Path voiceDir() {
        return ensure(baseDir().resolve("voice"));
    }

    public static Path ensure(Path dir) {
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            System.err.println("[FileStore] Không tạo được thư mục " + dir + ": " + e.getMessage());
        }
        return dir;
    }

    /** Tránh ghi đè khi hai file cùng tên. */
    public static Path uniqueDownloadPath(String originalName) {
        String safe = originalName == null || originalName.isBlank() ? "file" : originalName.replaceAll("[\\\\/:*?\"<>|]", "_");
        Path target = downloadDir().resolve(safe);
        if (!Files.exists(target)) {
            return target;
        }
        int dot = safe.lastIndexOf('.');
        String stem = dot > 0 ? safe.substring(0, dot) : safe;
        String ext = dot > 0 ? safe.substring(dot) : "";
        int index = 1;
        while (Files.exists(target)) {
            target = downloadDir().resolve(stem + "(" + index + ")" + ext);
            index++;
        }
        return target;
    }
}
