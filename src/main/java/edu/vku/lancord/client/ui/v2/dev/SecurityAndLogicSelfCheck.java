package edu.vku.lancord.client.ui.v2.dev;

import com.fasterxml.jackson.databind.node.ObjectNode;
import edu.vku.lancord.client.network.TCPConnection;
import edu.vku.lancord.client.network.TlsClientFactory;
import edu.vku.lancord.client.udp.UDPHeader;
import edu.vku.lancord.client.udp.UDPStreamReceiver;
import edu.vku.lancord.client.udp.UDPStreamSender;
import edu.vku.lancord.client.ui.v2.api.StreamInfo;
import edu.vku.lancord.client.ui.v2.app.AppBootstrap;
import edu.vku.lancord.client.ui.v2.components.DelayedActionButton;
import edu.vku.lancord.client.ui.v2.components.GroupCard;
import edu.vku.lancord.client.ui.v2.net.NetworkBackend;
import edu.vku.lancord.client.ui.v2.state.AppState;
import edu.vku.lancord.common.model.GroupDetail;
import edu.vku.lancord.common.model.GroupSummary;
import edu.vku.lancord.common.model.User;
import edu.vku.lancord.common.protocol.JsonUtil;
import edu.vku.lancord.common.protocol.MediaCipher;
import edu.vku.lancord.common.protocol.Message;
import edu.vku.lancord.common.protocol.MessageType;
import javafx.application.Platform;
import javafx.css.PseudoClass;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.net.DatagramSocket;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.security.cert.CertificateException;
import java.util.Arrays;
import java.util.Enumeration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

/**
 * Pure client-side UI v2 logic & state-sync self-check (respects 10-architecture.md).
 */
public class SecurityAndLogicSelfCheck {

    private static final AtomicInteger failures = new AtomicInteger(0);

    public static void main(String[] args) throws Exception {
        CountDownLatch fxReady = new CountDownLatch(1);
        Platform.startup(fxReady::countDown);
        if (!fxReady.await(10, TimeUnit.SECONDS)) {
            System.err.println("FAIL JavaFX startup timeout");
            System.exit(1);
        }

        CountDownLatch fxTestsDone = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                Scene scene = new Scene(new StackPane(), 800, 600);
                AppBootstrap.applyStylesheets(scene);
                testDelayedActionButton(scene);
                testGroupCardStates();
                testTofuPinning();
                testRouterAndCallbackSync(fxTestsDone);
            } catch (Throwable t) {
                t.printStackTrace();
                failures.incrementAndGet();
                fxTestsDone.countDown();
            }
        });

        if (!fxTestsDone.await(15, TimeUnit.SECONDS)) {
            System.err.println("FAIL FX tests timeout");
            System.exit(1);
        }

        testUdpUnicastFallbackDelivery();

        System.out.println("== SecurityAndLogicSelfCheck failures: " + failures.get() + " ==");
        Platform.exit();
        System.exit(failures.get() == 0 ? 0 : 1);
    }

    private static void check(String name, boolean cond) {
        if (!cond) {
            System.err.println("FAIL [" + name + "]");
            failures.incrementAndGet();
        } else {
            System.out.println("PASS [" + name + "]");
        }
    }

    private static void testDelayedActionButton(Scene scene) {
        StackPane root = (StackPane) scene.getRoot();
        Button btn = new Button("Request");
        btn.getStyleClass().add("btn-primary");
        root.getChildren().setAll(btn);

        AtomicBoolean committed = new AtomicBoolean(false);
        DelayedActionButton.trigger(btn, 3, () -> committed.set(true));
        check("DelayedActionButton starts countdown", "Cancel (3s)".equals(btn.getText()));

        DelayedActionButton.trigger(btn, 3, () -> committed.set(true));
        check("DelayedActionButton second click cancels & restores", "Request".equals(btn.getText()) && !committed.get());

        DelayedActionButton.trigger(btn, 3, () -> committed.set(true));
        root.getChildren().clear();
        check("DelayedActionButton stopped cleanly on detach", !committed.get());
    }

    private static void testGroupCardStates() {
        GroupCard card = new GroupCard();
        GroupSummary pending = new GroupSummary(7, "Alpha", "desc", null, "APPROVAL", true, 5, 1, "PENDING");
        card.setGroup(pending, null);
        Button btn = (Button) card.lookup(".button");
        check("GroupCard PENDING shows Cancel request", btn != null && "Cancel request".equals(btn.getText()));

        GroupSummary joined = new GroupSummary(7, "Alpha", "desc", null, "APPROVAL", true, 6, 1, "MEMBER");
        card.setGroup(joined, null);
        check("GroupCard MEMBER shows Joined", btn != null && "Joined".equals(btn.getText()));

        GroupSummary banned = new GroupSummary(7, "Alpha", "desc", null, "APPROVAL", true, 6, 1, "BANNED");
        card.setGroup(banned, null);
        check("GroupCard BANNED shows disabled Banned", btn != null && "Banned".equals(btn.getText()) && btn.isDisabled());
    }

    private static void testTofuPinning() {
        String testHost = "selfcheck-tofu.lancord.local";
        int testPort = 18888;
        String fp1 = "AA:BB:CC:DD:EE:FF:00:11:22:33:44:55:66:77:88:99:AA:BB:CC:DD:EE:FF:00:11:22:33:44:55:66:77:88:99";
        String fp2 = "11:22:33:44:55:66:77:88:99:00:AA:BB:CC:DD:EE:FF:11:22:33:44:55:66:77:88:99:00:AA:BB:CC:DD:EE:FF";
        TlsClientFactory.clearPin(testHost, testPort);
        try {
            TlsClientFactory.verifyOrPinFingerprint(testHost, testPort, fp1);
            check("TOFU pins first certificate fingerprint",
                    fp1.equalsIgnoreCase(TlsClientFactory.getPinnedFingerprint(testHost, testPort)));
            TlsClientFactory.verifyOrPinFingerprint(testHost, testPort, fp1);
            check("TOFU accepts matching certificate fingerprint", true);
            boolean mitmRejected = false;
            try {
                TlsClientFactory.verifyOrPinFingerprint(testHost, testPort, fp2);
            } catch (CertificateException expected) {
                mitmRejected = true;
            }
            check("TOFU rejects changed certificate fingerprint", mitmRejected);
        } catch (CertificateException e) {
            check("TOFU unexpected exception", false);
        } finally {
            TlsClientFactory.clearPin(testHost, testPort);
        }
    }

    private static void testRouterAndCallbackSync(CountDownLatch doneLatch) {
        AppState.getInstance().resetSession();
        NetworkBackend backend = NetworkBackend.getInstance();
        backend.clearSessionState();
        backend.bind(new TCPConnection() {
            @Override public boolean isConnected() { return true; }
            @Override public void sendMessage(Message m) {}
        });

        User me = new User();
        me.setId(10);
        me.setUsername("tester");
        AppState.getInstance().setCurrentUser(me);

        GroupDetail sel = new GroupDetail(42, "Team", "d", null, "APPROVAL", true, 3, 0, "PENDING", 1, "Owner", null, List.of());
        AppState.getInstance().setSelectedGroup(sel);

        AtomicInteger membershipChangedCount = new AtomicInteger(0);
        var sub = backend.onGroupMembershipChanged(membershipChangedCount::incrementAndGet);
        AtomicReference<StreamInfo> streamStarted = new AtomicReference<>();
        var streamSub = backend.onStreamStarted(streamStarted::set);

        ObjectNode started = JsonUtil.createObjectNode();
        started.put("channelId", 5);
        started.put("groupId", 0);
        started.put("multicastIp", "230.0.0.10");
        started.put("multicastPort", 9999);
        started.put("mediaKey", "MDEyMzQ1Njc4OWFiY2RlZg==");
        started.put("peerIp", "10.205.185.99");
        started.put("senderId", 3);
        started.put("userId", 1);
        backend.simulateIncomingForTest(new Message(MessageType.STREAM_STARTED, started));

        ObjectNode declined = JsonUtil.createObjectNode();
        declined.put("groupId", 42);
        declined.put("approved", false);
        backend.simulateIncomingForTest(new Message(MessageType.GROUP_JOIN_DECISION_NOTIFY, declined));

        ObjectNode approved = JsonUtil.createObjectNode();
        approved.put("groupId", 42);
        approved.put("approved", true);
        backend.simulateIncomingForTest(new Message(MessageType.GROUP_JOIN_DECISION_NOTIFY, approved));

        ObjectNode left = JsonUtil.createObjectNode();
        left.put("groupId", 42);
        left.put("userId", 8);
        backend.simulateIncomingForTest(new Message(MessageType.GROUP_MEMBER_LEFT, left));

        AtomicReference<String> cancelStatus = new AtomicReference<>();
        backend.cancelGroupJoinStatus(42, cancelStatus::set);
        ObjectNode joinResp = JsonUtil.createObjectNode();
        joinResp.put("groupId", 42);
        joinResp.put("status", "JOINED");
        backend.simulateIncomingForTest(new Message(MessageType.GROUP_JOIN_RESP, joinResp));

        // Step A: flush events above, then test joinGroup + ERROR
        Platform.runLater(() -> {
            check("BackendMessageRouter parses STREAM_STARTED mediaKey and peerIp",
                    streamStarted.get() != null
                            && "MDEyMzQ1Njc4OWFiY2RlZg==".equals(streamStarted.get().mediaKey)
                            && "10.205.185.99".equals(streamStarted.get().peerIp));
            streamSub.close();
            check("Declined cleared selectedGroup", AppState.getInstance().getSelectedGroup() == null);
            check("Membership changed fired on decline + approve + left + joinResp", membershipChangedCount.get() >= 4);
            check("cancelGroupJoinStatus received JOINED", "JOINED".equals(cancelStatus.get()));

            AtomicReference<String> errStatus = new AtomicReference<>();
            backend.joinGroup(42, errStatus::set);
            backend.simulateIncomingForTest(new Message(MessageType.ERROR, JsonUtil.valueToTree("You are banned")));

            // Step B: verify joinGroup ERROR, then test push vs non-push GROUP_JOIN_REQUESTS_RESP
            Platform.runLater(() -> {
                check("ERROR unlocked joinGroup callback", "ERROR:You are banned".equals(errStatus.get()));

                AtomicReference<List<?>> explicitList = new AtomicReference<>();
                backend.listJoinRequests(42, explicitList::set);
                ObjectNode pushReq = JsonUtil.createObjectNode();
                pushReq.put("groupId", 42);
                pushReq.put("push", true);
                pushReq.set("requests", JsonUtil.valueToTree(List.of()));
                backend.simulateIncomingForTest(new Message(MessageType.GROUP_JOIN_REQUESTS_RESP, pushReq));

                Platform.runLater(() -> {
                    check("Unsolicited push did not steal listJoinRequests callback", explicitList.get() == null);

                    AtomicReference<Boolean> decisionResolved = new AtomicReference<>();
                    backend.decideJoinRequest(42, 99, true, decisionResolved::set);
                    ObjectNode nonPushReq = JsonUtil.createObjectNode();
                    nonPushReq.put("groupId", 42);
                    nonPushReq.put("push", false);
                    nonPushReq.set("requests", JsonUtil.valueToTree(List.of()));
                    backend.simulateIncomingForTest(new Message(MessageType.GROUP_JOIN_REQUESTS_RESP, nonPushReq));

                    Platform.runLater(() -> {
                        check("Explicit GROUP_JOIN_REQUESTS_RESP delivered listJoinRequests", explicitList.get() != null);
                        check("Non-push GROUP_JOIN_REQUESTS_RESP did not steal decideJoinRequest", decisionResolved.get() == null);

                        // Consume decision via push=true
                        backend.simulateIncomingForTest(new Message(MessageType.GROUP_JOIN_REQUESTS_RESP, pushReq));
                        Platform.runLater(() -> {
                            check("Push GROUP_JOIN_REQUESTS_RESP resolved decideJoinRequest", Boolean.TRUE.equals(decisionResolved.get()));

                            AtomicReference<String> friendSendErr = new AtomicReference<>();
                            backend.sendFriendRequest(77, ok -> {}, friendSendErr::set);
                            backend.simulateIncomingForTest(new Message(MessageType.ERROR, JsonUtil.valueToTree("Cannot send friend request")));

                            Platform.runLater(() -> {
                                check("sendFriendRequest ERROR rolled back outgoingFriendRequestIds",
                                        !AppState.getInstance().getOutgoingFriendRequestIds().contains(77)
                                                && "Cannot send friend request".equals(friendSendErr.get()));

                                AtomicReference<String> loginDisconnectErr = new AtomicReference<>();
                                backend.signIn("u", "p", ok -> {}, loginDisconnectErr::set);
                                backend.simulateDisconnectedForTest("TLS handshake mismatch");

                                backend.bind(null);
                                AtomicReference<String> disconnStatus = new AtomicReference<>();
                                backend.joinGroup(42, disconnStatus::set);
                                Platform.runLater(() -> {
                                    check("Disconnected socket unlocks pending signIn error callback",
                                            "TLS handshake mismatch".equals(loginDisconnectErr.get()));
                                    check("Disconnected send unlocks joinGroup callback",
                                            disconnStatus.get() != null && disconnStatus.get().startsWith("ERROR:"));
                                    checkClientCssGroupCardHover();
                                    sub.close();
                                    backend.clearSessionState();
                                    AppState.getInstance().resetSession();
                                    doneLatch.countDown();
                                });
                            });
                        });
                    });
                });
            });
        });
    }

    private static void checkClientCssGroupCardHover() {
        List<String> cssWarnings = new CopyOnWriteArrayList<>();
        Logger rootLogger = Logger.getLogger("");
        Handler capture = new Handler() {
            @Override
            public void publish(LogRecord record) {
                if (record != null && record.getMessage() != null) {
                    String msg = record.getMessage();
                    if (msg.contains("ClassCastException") || msg.contains("-zc-brand")) {
                        cssWarnings.add(msg);
                    }
                }
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        };
        rootLogger.addHandler(capture);
        try {
            VBox box = new VBox();
            GroupCard card = new GroupCard();
            card.setGroup(new GroupSummary(9, "CSS Test", "Verify hover paint", null, "OPEN", true, 3, 1, "NONE"), null);
            Label chLabel = new Label("#general");
            chLabel.getStyleClass().add("channel-name");
            HBox chRow = new HBox(chLabel);
            chRow.getStyleClass().addAll("channel-row", "channel-active");
            box.getChildren().addAll(card, chRow);

            Scene scene = new Scene(box, 420, 260);
            scene.getStylesheets().addAll(
                    SecurityAndLogicSelfCheck.class.getResource("/edu/vku/lancord/client/ui/v2/theme/tokens.css").toExternalForm(),
                    SecurityAndLogicSelfCheck.class.getResource("/edu/vku/lancord/client/ui/v2/theme/zalo-light.css").toExternalForm(),
                    SecurityAndLogicSelfCheck.class.getResource("/edu/vku/lancord/client/ui/v2/theme/components.css").toExternalForm()
            );
            box.applyCss();
            box.layout();
            card.pseudoClassStateChanged(PseudoClass.getPseudoClass("hover"), true);
            card.applyCss();

            check("Client CSS .group-card:hover & .channel-active zero ClassCastException", cssWarnings.isEmpty());
        } finally {
            rootLogger.removeHandler(capture);
        }
    }

    private static void testUdpUnicastFallbackDelivery() {
        UDPStreamReceiver receiver = null;
        UDPStreamSender sender = null;
        UDPStreamSender wrongKeySender = null;
        try {
            int port;
            try (DatagramSocket probe = new DatagramSocket(0)) {
                port = probe.getLocalPort();
            }
            String lanIp = findLocalNonLoopbackIpv4();
            String mediaKey = MediaCipher.generateKeyBase64();
            String wrongKey = MediaCipher.generateKeyBase64();
            byte[] expected = new byte[12_000];
            for (int i = 0; i < expected.length; i++) {
                expected[i] = (byte) (i * 31 + 7);
            }
            CountDownLatch receivedLatch = new CountDownLatch(1);
            AtomicReference<byte[]> receivedPayload = new AtomicReference<>();
            AtomicInteger receivedSender = new AtomicInteger(0);
            AtomicInteger unexpectedFromWrongKey = new AtomicInteger(0);

            receiver = new UDPStreamReceiver("230.0.0.250", port, (sid, mediaType, data) -> {
                if (sid == (byte) 3) {
                    unexpectedFromWrongKey.incrementAndGet();
                    return;
                }
                if (sid == (byte) 2 && mediaType == UDPHeader.MEDIA_SCREEN) {
                    receivedSender.set(sid);
                    receivedPayload.set(data);
                    receivedLatch.countDown();
                }
            }, null, mediaKey);
            receiver.setLocalSenderId((byte) 1);
            receiver.start();

            sender = new UDPStreamSender("230.0.0.250", port, (byte) 1, null, mediaKey);
            wrongKeySender = new UDPStreamSender("230.0.0.250", port, (byte) 3, null, wrongKey);
            if (lanIp != null) {
                sender.setUnicastPeers(List.of("127.0.0.1", lanIp));
                wrongKeySender.setUnicastPeers(List.of("127.0.0.1", lanIp));
                check("UDPStreamSender skips loopback and keeps LAN peer", sender.hasUnicastPeers());
                sender.setUseUnicastFallback(true);
                wrongKeySender.setUseUnicastFallback(true);
            }

            // Self-echo packet (senderId=1) must not mark lastRemotePacketAtMs
            sender.sendScreen(new byte[]{1, 2, 3, 4}, false);
            Thread.sleep(150);
            check("UDPStreamReceiver ignores self-echo for lastRemotePacketAtMs",
                    receiver.getLastRemotePacketAtMs() == 0L);

            // Wrong AES key packet (senderId=3) must be dropped cleanly
            wrongKeySender.sendScreen(new byte[]{9, 8, 7, 6}, false);
            Thread.sleep(150);
            check("UDPStreamReceiver drops frame encrypted with wrong AES key",
                    unexpectedFromWrongKey.get() == 0);

            // Encrypted remote packet (senderId=2, fragmented > 10 KB)
            sender.setSenderId((byte) 2);
            sender.sendScreen(expected, true);

            boolean ok = receivedLatch.await(3, TimeUnit.SECONDS);
            check("Encrypted UDP fragmented screen frame delivered via " + (lanIp != null ? "P2P unicast" : "multicast"),
                    ok && receivedSender.get() == 2 && Arrays.equals(expected, receivedPayload.get()));
            check("UDPStreamReceiver updated lastRemotePacketAtMs for remote sender",
                    receiver.getLastRemotePacketAtMs() > 0L);
        } catch (Exception e) {
            System.err.println("FAIL [testUdpUnicastFallbackDelivery]: " + e.getMessage());
            failures.incrementAndGet();
        } finally {
            if (sender != null) {
                sender.close();
            }
            if (wrongKeySender != null) {
                wrongKeySender.close();
            }
            if (receiver != null) {
                receiver.stop();
            }
        }
    }

    private static String findLocalNonLoopbackIpv4() {
        try {
            Enumeration<NetworkInterface> nics = NetworkInterface.getNetworkInterfaces();
            while (nics.hasMoreElements()) {
                NetworkInterface ni = nics.nextElement();
                if (!ni.isUp() || ni.isLoopback() || ni.isVirtual()) {
                    continue;
                }
                Enumeration<InetAddress> addrs = ni.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    InetAddress ia = addrs.nextElement();
                    if (ia instanceof Inet4Address && !ia.isLoopbackAddress() && !ia.isLinkLocalAddress()) {
                        return ia.getHostAddress();
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("[SelfCheck] findLocalNonLoopbackIpv4: " + e.getMessage());
        }
        return null;
    }
}
