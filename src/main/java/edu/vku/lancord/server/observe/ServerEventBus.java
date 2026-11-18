package edu.vku.lancord.server.observe;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Cầu nối giữa thread mạng của server và cửa sổ console.
 * <p>
 * Quy tắc quan trọng: {@link #publish} <b>không bao giờ chặn</b> — nó chỉ {@code offer} vào queue.
 * Queue đầy (UI chết hoặc quá tải) thì bỏ sự kiện và tăng bộ đếm {@link #getDropped()},
 * để một cửa sổ console chậm không thể làm đứng cả server.
 */
public final class ServerEventBus {

    /** Đủ cho vài phút hoạt động cao điểm; vượt quá thì UI đang không đọc được. */
    public static final int CAPACITY = 5_000;

    private static final BlockingQueue<ServerEvent> QUEUE = new ArrayBlockingQueue<>(CAPACITY);
    private static final AtomicLong dropped = new AtomicLong();

    /** Headless bật cờ này để sự kiện ra console; chế độ GUI để tắt cho đỡ trùng. */
    private static volatile boolean mirrorToConsole = false;

    private ServerEventBus() {
    }

    /** Phát một sự kiện. Không chặn, không ném lỗi. */
    public static void publish(EventKind kind, String actor, String detail) {
        ServerEvent event = ServerEvent.of(kind, actor, detail);
        if (mirrorToConsole) {
            System.out.println(event.toConsoleLine());
        }
        if (!QUEUE.offer(event)) {
            dropped.incrementAndGet();
        }
    }

    /**
     * Lấy tối đa {@code max} sự kiện cũ nhất. Chỉ gọi từ FX thread (qua {@code Timeline}).
     */
    public static List<ServerEvent> drain(int max) {
        List<ServerEvent> batch = new ArrayList<>(Math.min(max, 256));
        QUEUE.drainTo(batch, max);
        return batch;
    }

    public static void setMirrorToConsole(boolean value) {
        mirrorToConsole = value;
    }

    public static boolean isMirrorToConsole() {
        return mirrorToConsole;
    }

    /** Số sự kiện đã bị bỏ vì queue đầy — hiện trên thanh trạng thái. */
    public static long getDropped() {
        return dropped.get();
    }

    public static int getPending() {
        return QUEUE.size();
    }
}
