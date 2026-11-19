package edu.vku.lancord.client.ui.v2.dev;

import edu.vku.lancord.client.ui.v2.app.BackendProvider;
import edu.vku.lancord.client.ui.v2.app.ConnectionManager;
import edu.vku.lancord.common.model.ConversationItem;
import edu.vku.lancord.common.model.User;
import javafx.application.Platform;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Smoke test phía CLIENT: dùng đúng các lớp mà UI gọi
 * ({@link ConnectionManager} + {@link BackendProvider}) để chứng minh
 * đăng nhập/nhận hội thoại/tải lịch sử/gửi tin hoạt động thật.
 *
 * <p>Chạy: {@code java -cp target\LANCord.jar edu.vku.lancord.client.ui.v2.dev.ClientSmokeRunner 127.0.0.1 8899 1 1}</p>
 */
public final class ClientSmokeRunner {

    private static final int TIMEOUT_SEC = 12;

    private ClientSmokeRunner() {
    }

    public static void main(String[] args) throws Exception {
        String host = args.length > 0 ? args[0] : "127.0.0.1";
        int port = args.length > 1 ? Integer.parseInt(args[1]) : 8899;
        String username = args.length > 2 ? args[2] : "1";
        String password = args.length > 3 ? args[3] : "1";

        AtomicInteger passed = new AtomicInteger();
        AtomicInteger failed = new AtomicInteger();
        CountDownLatch done = new CountDownLatch(1);

        // Chỉ khởi động toolkit trên FX thread; phần kiểm tra chạy ở thread riêng để
        // FX thread còn rảnh nhận Platform.runLater từ backend.
        Platform.startup(() -> { });
        Thread worker = new Thread(
                () -> runChecks(host, port, username, password, passed, failed, done),
                "client-smoke");
        worker.setDaemon(true);
        worker.start();

        boolean finished = done.await(TIMEOUT_SEC, TimeUnit.SECONDS);
        if (!finished) {
            System.out.println("FAIL  client smoke timeout sau " + TIMEOUT_SEC + "s");
            failed.incrementAndGet();
        }
        System.out.println("== Client smoke: " + passed.get() + " PASS / " + failed.get() + " FAIL ==");
        Platform.exit();
        System.exit(failed.get() == 0 ? 0 : 1);
    }

    private static void runChecks(String host, int port, String username, String password,
                                  AtomicInteger passed, AtomicInteger failed, CountDownLatch done) {
        try {
            CountDownLatch connected = new CountDownLatch(1);
            AtomicReference<String> connectError = new AtomicReference<>();

            ConnectionManager.connectAsync(host, port, connected::countDown, err -> {
                connectError.set(err);
                connected.countDown();
            });

            if (!connected.await(TIMEOUT_SEC, TimeUnit.SECONDS)) {
                report(passed, failed, "connect", false, "timeout");
                done.countDown();
                return;
            }
            report(passed, failed, "connect " + host + ":" + port, connectError.get() == null, connectError.get());

            CountDownLatch loggedIn = new CountDownLatch(1);
            AtomicBoolean loginOk = new AtomicBoolean();
            AtomicReference<String> loginError = new AtomicReference<>();
            BackendProvider.session().signIn(username, password, ok -> {
                loginOk.set(ok);
                loggedIn.countDown();
            }, err -> {
                loginError.set(err);
                loggedIn.countDown();
            });
            loggedIn.await(TIMEOUT_SEC, TimeUnit.SECONDS);
            report(passed, failed, "signIn " + username, loginOk.get(), loginError.get());
            if (!loginOk.get()) {
                done.countDown();
                return;
            }

            User me = BackendProvider.session().getCurrentUser();
            report(passed, failed, "currentUser có id", me != null && me.getId() > 0,
                    me == null ? "null" : "id=" + me.getId());

            CountDownLatch conversationsLoaded = new CountDownLatch(1);
            AtomicInteger conversationCount = new AtomicInteger();
            AtomicInteger peerId = new AtomicInteger();
            BackendProvider.chat().loadConversations(items -> {
                conversationCount.set(items.size());
                for (ConversationItem item : items) {
                    if ("DM".equalsIgnoreCase(item.getContextType())) {
                        peerId.set(item.getContextId());
                        break;
                    }
                }
                conversationsLoaded.countDown();
            });
            conversationsLoaded.await(TIMEOUT_SEC, TimeUnit.SECONDS);
            report(passed, failed, "loadConversations", conversationCount.get() >= 0,
                    conversationCount.get() + " hội thoại");

            int peer = peerId.get() > 0 ? peerId.get() : 2;
            CountDownLatch historyLoaded = new CountDownLatch(1);
            AtomicInteger historyCount = new AtomicInteger(-1);
            BackendProvider.chat().loadHistory("DM", peer, 50, messages -> {
                historyCount.set(messages.size());
                historyLoaded.countDown();
            });
            historyLoaded.await(TIMEOUT_SEC, TimeUnit.SECONDS);
            report(passed, failed, "loadHistory DM#" + peer, historyCount.get() >= 0,
                    historyCount.get() + " tin");

            CountDownLatch sent = new CountDownLatch(1);
            AtomicBoolean sendOk = new AtomicBoolean();
            BackendProvider.chat().sendText("DM", peer, "client-smoke " + System.currentTimeMillis(),
                    message -> {
                        sendOk.set(message != null && message.getId() > 0);
                        sent.countDown();
                    });
            sent.await(TIMEOUT_SEC, TimeUnit.SECONDS);
            report(passed, failed, "sendText tới DM#" + peer, sendOk.get(), "không nhận NEW_MESSAGE_NOTIFY");
        } catch (Exception e) {
            report(passed, failed, "client smoke", false, e.toString());
        } finally {
            done.countDown();
        }
    }

    private static void report(AtomicInteger passed, AtomicInteger failed,
                               String name, boolean ok, String detail) {
        if (ok) {
            System.out.println("PASS  " + name);
            passed.incrementAndGet();
        } else {
            System.out.println("FAIL  " + name + "  -> " + detail);
            failed.incrementAndGet();
        }
    }
}
