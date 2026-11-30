package edu.vku.lancord.client.ui.v2.app;

import edu.vku.lancord.client.ui.v2.components.AvatarView;
import edu.vku.lancord.common.model.FileMetadata;
import javafx.application.Platform;
import javafx.scene.image.Image;

import java.io.File;
import java.lang.ref.WeakReference;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Cache và đồng bộ avatar dùng chung trên toàn UI v2 và qua mạng LAN.
 * Hỗ trợ tham chiếu {@code avatar-file:<fileId>} tải qua TCP {@code FileApi.fetch}.
 */
public final class AvatarRegistry {

    public static final String FILE_PREFIX = "avatar-file:";

    private static final Map<Integer, String> USER_AVATARS = new ConcurrentHashMap<>();
    private static final Map<Integer, String> USER_NAMES = new ConcurrentHashMap<>();
    private static final Map<String, Image> IMAGE_CACHE = new ConcurrentHashMap<>();
    private static final Set<String> IN_FLIGHT = ConcurrentHashMap.newKeySet();
    private static final List<WeakReference<AvatarView>> VIEWS = new ArrayList<>();

    private AvatarRegistry() {
    }

    public static void register(AvatarView view) {
        if (view == null) {
            return;
        }
        Runnable task = () -> {
            Iterator<WeakReference<AvatarView>> it = VIEWS.iterator();
            while (it.hasNext()) {
                AvatarView existing = it.next().get();
                if (existing == null) {
                    it.remove();
                } else if (existing == view) {
                    return;
                }
            }
            VIEWS.add(new WeakReference<>(view));
        };
        if (Platform.isFxApplicationThread()) {
            task.run();
        } else {
            Platform.runLater(task);
        }
    }

    public static void clearSession() {
        USER_AVATARS.clear();
        USER_NAMES.clear();
        IMAGE_CACHE.clear();
        IN_FLIGHT.clear();
    }

    public static String resolveAvatarPath(int userId, String candidatePath) {
        if (userId > 0) {
            String known = USER_AVATARS.get(userId);
            if (known != null && !known.isBlank()) {
                if (candidatePath == null || candidatePath.isBlank() || candidatePath.startsWith("server_storage/")) {
                    return known;
                }
                if (!known.equals(candidatePath) && candidatePath.startsWith(FILE_PREFIX)) {
                    USER_AVATARS.put(userId, candidatePath);
                    return candidatePath;
                }
                return known;
            }
            if (candidatePath != null && !candidatePath.isBlank() && !candidatePath.startsWith("server_storage/")) {
                USER_AVATARS.put(userId, candidatePath);
            }
        }
        return candidatePath;
    }

    public static void seedLocalFile(int userId, String displayName, String avatarRef, Path localFile) {
        if (avatarRef == null || avatarRef.isBlank() || localFile == null || !Files.exists(localFile)) {
            return;
        }
        int fileId = parseFileId(avatarRef);
        if (fileId > 0) {
            try {
                Path cacheTarget = FileStore.mediaCachePath(fileId, "avatar.png");
                if (cacheTarget.getParent() != null) {
                    Files.createDirectories(cacheTarget.getParent());
                }
                Files.copy(localFile, cacheTarget, StandardCopyOption.REPLACE_EXISTING);
            } catch (Exception ignored) {
            }
        }
        try {
            Image img = new Image(localFile.toUri().toString(), false);
            if (!img.isError()) {
                IMAGE_CACHE.put(avatarRef, img);
            }
        } catch (Exception ignored) {
        }
        if (userId > 0) {
            USER_AVATARS.put(userId, avatarRef);
            if (displayName != null && !displayName.isBlank()) {
                USER_NAMES.put(userId, displayName);
            }
            refreshViewsForUser(userId);
        }
    }

    public static void updateUser(int userId, String displayName, String avatarPath) {
        if (userId <= 0) {
            return;
        }
        boolean nameChanged = false;
        if (displayName != null && !displayName.isBlank()) {
            String prevName = USER_NAMES.put(userId, displayName);
            nameChanged = !displayName.equals(prevName);
        }

        boolean pathChanged = false;
        if (avatarPath != null && !avatarPath.isBlank() && !avatarPath.startsWith("server_storage/")) {
            String prevPath = USER_AVATARS.put(userId, avatarPath);
            pathChanged = !Objects.equals(prevPath, avatarPath);
        }

        if (nameChanged || pathChanged) {
            if (avatarPath != null && avatarPath.startsWith(FILE_PREFIX)) {
                requestRemoteAvatar(avatarPath, () -> refreshViewsForUser(userId));
            }
            refreshViewsForUser(userId);
        }
    }

    public static Image getCachedImage(String avatarPath, double targetDiameter, Runnable onLoaded) {
        if (avatarPath == null || avatarPath.isBlank()) {
            return null;
        }
        Image cached = IMAGE_CACHE.get(avatarPath);
        if (cached != null && !cached.isError()) {
            return cached;
        }

        if (avatarPath.startsWith(FILE_PREFIX)) {
            int fileId = parseFileId(avatarPath);
            if (fileId > 0) {
                Path disk = FileStore.mediaCachePath(fileId, "avatar.png");
                if (Files.exists(disk)) {
                    try {
                        Image img = new Image(disk.toUri().toString(), false);
                        if (!img.isError()) {
                            IMAGE_CACHE.put(avatarPath, img);
                            return img;
                        }
                    } catch (Exception ignored) {
                    }
                }
                requestRemoteAvatar(avatarPath, onLoaded);
            }
            return null;
        }

        try {
            Image img = null;
            if (avatarPath.startsWith("/") || avatarPath.startsWith("http") || avatarPath.startsWith("file:")) {
                img = new Image(avatarPath, targetDiameter, targetDiameter, true, true, true);
            } else {
                File f = new File(avatarPath);
                if (f.exists()) {
                    img = new Image(f.toURI().toString(), false);
                }
            }
            if (img != null && !img.isError()) {
                IMAGE_CACHE.put(avatarPath, img);
                return img;
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    public static int parseFileId(String avatarRef) {
        if (avatarRef == null || !avatarRef.startsWith(FILE_PREFIX)) {
            return -1;
        }
        try {
            return Integer.parseInt(avatarRef.substring(FILE_PREFIX.length()).trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static void requestRemoteAvatar(String avatarRef, Runnable onLoaded) {
        int fileId = parseFileId(avatarRef);
        if (fileId <= 0 || IMAGE_CACHE.containsKey(avatarRef) || !BackendProvider.isReady()) {
            return;
        }
        if (!IN_FLIGHT.add(avatarRef)) {
            return;
        }
        FileMetadata meta = new FileMetadata();
        meta.setId(fileId);
        meta.setOriginalName("avatar.png");
        BackendProvider.file().fetch(meta, path -> {
            IN_FLIGHT.remove(avatarRef);
            if (path != null && Files.exists(path)) {
                try {
                    Image img = new Image(path.toUri().toString(), false);
                    if (!img.isError()) {
                        IMAGE_CACHE.put(avatarRef, img);
                        refreshViewsForAvatarRef(avatarRef);
                        if (onLoaded != null) {
                            onLoaded.run();
                        }
                    }
                } catch (Exception ignored) {
                }
            }
        }, err -> IN_FLIGHT.remove(avatarRef));
    }

    private static void refreshViewsForUser(int userId) {
        Runnable task = () -> {
            String path = USER_AVATARS.get(userId);
            String name = USER_NAMES.get(userId);
            Iterator<WeakReference<AvatarView>> it = VIEWS.iterator();
            while (it.hasNext()) {
                AvatarView view = it.next().get();
                if (view == null) {
                    it.remove();
                    continue;
                }
                if (view.getBoundUserId() == userId) {
                    view.refreshFromRegistry(name, path);
                }
            }
        };
        if (Platform.isFxApplicationThread()) {
            task.run();
        } else {
            Platform.runLater(task);
        }
    }

    private static void refreshViewsForAvatarRef(String avatarRef) {
        Runnable task = () -> {
            Iterator<WeakReference<AvatarView>> it = VIEWS.iterator();
            while (it.hasNext()) {
                AvatarView view = it.next().get();
                if (view == null) {
                    it.remove();
                    continue;
                }
                if (avatarRef.equals(view.getBoundAvatarPath())) {
                    view.refreshFromRegistry(null, avatarRef);
                }
            }
        };
        if (Platform.isFxApplicationThread()) {
            task.run();
        } else {
            Platform.runLater(task);
        }
    }
}
