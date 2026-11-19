package edu.vku.lancord.client.ui.v2.app;

import edu.vku.lancord.client.ui.v2.api.ChatApi;
import edu.vku.lancord.client.ui.v2.api.DirectoryApi;
import edu.vku.lancord.client.ui.v2.api.FileApi;
import edu.vku.lancord.client.ui.v2.api.GroupAdminApi;
import edu.vku.lancord.client.ui.v2.api.MediaApi;
import edu.vku.lancord.client.ui.v2.api.ProfileApi;
import edu.vku.lancord.client.ui.v2.api.SessionApi;
import edu.vku.lancord.client.ui.v2.net.NetworkBackend;

/**
 * Một chỗ duy nhất để UI lấy service.
 *
 * <p>Trước đây mỗi controller gọi thẳng {@code MockBackend.getInstance()} nên bấm nút chỉ đổi
 * dữ liệu trong RAM. Từ R1, UI chỉ đi qua lớp này; implementation là {@link NetworkBackend}
 * (được gắn sau khi {@link ConnectionManager} kết nối TCP).</p>
 */
public final class BackendProvider {

    private static NetworkBackend backend;

    private BackendProvider() {
    }

    /** Gắn backend thật. Gọi sau khi đã tạo TCPConnection và trước khi gửi message đầu tiên. */
    public static void install(NetworkBackend instance) {
        backend = instance;
    }

    /** Backend hiện tại; ném lỗi rõ ràng nếu UI gọi khi chưa có kết nối. */
    public static NetworkBackend backend() {
        if (backend == null) {
            throw new IllegalStateException("Chưa khởi tạo backend — phải kết nối server trước");
        }
        return backend;
    }

    public static boolean isReady() {
        return backend != null;
    }

    public static SessionApi session() {
        return backend();
    }

    public static ProfileApi profile() {
        return backend();
    }

    public static DirectoryApi directory() {
        return backend();
    }

    public static ChatApi chat() {
        return backend();
    }

    public static MediaApi media() {
        return backend();
    }

    public static GroupAdminApi groupAdmin() {
        return backend();
    }

    public static FileApi file() {
        return backend();
    }

    /** Ngắt tham chiếu khi đăng xuất để màn auth không dùng nhầm phiên cũ. */
    public static void uninstall() {
        backend = null;
    }
}
