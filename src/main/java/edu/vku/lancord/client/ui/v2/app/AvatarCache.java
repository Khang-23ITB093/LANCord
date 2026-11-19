package edu.vku.lancord.client.ui.v2.app;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.prefs.Preferences;

/**
 * Nhớ avatar đã tải/chọn trên máy này theo tên hiển thị.
 *
 * <p>Server lưu {@code avatar_path} trỏ tới file trong {@code server_storage} — máy khác không đọc
 * được đường dẫn đó. Vì vậy client cache ảnh về máy và ưu tiên dùng cache.</p>
 */
public final class AvatarCache {

    private static final Preferences PREFS = Preferences.userNodeForPackage(AvatarCache.class);
    private static final String PREFIX = "avatar:";

    private AvatarCache() {
    }

    public static void put(String displayName, Path localFile) {
        if (displayName == null || displayName.isBlank() || localFile == null) {
            return;
        }
        PREFS.put(PREFIX + displayName.trim().toLowerCase(), localFile.toAbsolutePath().toString());
    }

    public static Path get(String displayName) {
        if (displayName == null || displayName.isBlank()) {
            return null;
        }
        String raw = PREFS.get(PREFIX + displayName.trim().toLowerCase(), null);
        if (raw == null || raw.isBlank()) {
            return null;
        }
        Path path = Paths.get(raw);
        return Files.exists(path) ? path : null;
    }
}
