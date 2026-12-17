package edu.vku.lancord.server.core;

import edu.vku.lancord.common.model.RoomParticipant;
import edu.vku.lancord.common.model.RoomState;
import edu.vku.lancord.common.protocol.JsonUtil;
import edu.vku.lancord.common.protocol.MediaCipher;
import edu.vku.lancord.common.protocol.Message;
import edu.vku.lancord.common.protocol.MessageType;

import javax.crypto.SecretKey;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLServerSocket;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Pure server-side logic & security invariant checks (no client imports).
 */
public class ServerLogicSelfCheck {

    private static final AtomicInteger failures = new AtomicInteger(0);

    public static void main(String[] args) {
        testFilenameSanitization();
        testServerManagerInvariants();
        testResolvePeerLanIp();
        testMediaCipherAesGcm();
        testServerManagerMediaKeyLifecycle();
        testAuthRateLimiter();
        testTlsServerHandshake();
        System.out.println("== ServerLogicSelfCheck failures: " + failures.get() + " ==");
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

    private static void testFilenameSanitization() {
        check("sanitize unix traversal", "passwd".equals(ClientHandler.sanitizeFilename("../../etc/passwd")));
        check("sanitize windows traversal", "secret.txt".equals(ClientHandler.sanitizeFilename("..\\..\\secret.txt")));
        check("sanitize dotdot rejected", "".equals(ClientHandler.sanitizeFilename("..")));
        check("sanitize trailing dotdot rejected", "".equals(ClientHandler.sanitizeFilename("dir/..")));
        check("sanitize blank rejected", "".equals(ClientHandler.sanitizeFilename("   ")));
        check("sanitize valid filename", "report-2026_final.pdf".equals(ClientHandler.sanitizeFilename("report-2026_final.pdf")));
    }

    private static void testServerManagerInvariants() {
        ServerManager.resetForRestart();

        RoomParticipant p1 = new RoomParticipant(101, "u1", "U1", 0, false, false, false);
        RoomParticipant p2 = new RoomParticipant(102, "u2", "U2", 0, false, false, false);
        RoomParticipant p3 = new RoomParticipant(103, "u3", "U3", 0, false, false, false);

        RoomState s1 = ServerManager.joinRoom(55, 10, p1);
        RoomState s2 = ServerManager.joinRoom(55, 10, p2);
        int id2 = p2.getSenderId();
        ServerManager.leaveRoom(55, 101);
        RoomState s3 = ServerManager.joinRoom(55, 10, p3);
        check("senderId no collision after leave+join", p3.getSenderId() != id2 && p3.getSenderId() > 0);
        check("joinRoom returns defensive snapshot", s1.getParticipants().size() == 1 && s2.getParticipants().size() == 2 && s3.getParticipants().size() == 2);

        RoomState hijack = ServerManager.updateParticipantMedia(55, 999, true, true, true);
        check("non-participant rejected in updateParticipantMedia", hijack == null);
        RoomState validMedia = ServerManager.updateParticipantMedia(55, 102, true, false, true);
        check("participant can update media & sharing", validMedia != null && validMedia.getSharingUserId() == 102);

        check("cannot accept unrequested DM call", !ServerManager.consumePendingDmCall(1, 2, true));
        ServerManager.registerPendingDmCall(1, 2);
        check("pending DM call accepted once", ServerManager.consumePendingDmCall(1, 2, true));
        check("pending DM call cannot be replayed", !ServerManager.consumePendingDmCall(1, 2, true));
        check("active DM call tracked", ServerManager.isActiveDmCall(1, 2));
        check("DM namespace symmetric", "DM:1_2".equals(ServerManager.dmNamespaceKey(2, 1)));
        ServerManager.endActiveDmCall(1, 2);
        check("ended DM call cleared", !ServerManager.isActiveDmCall(1, 2));

        // Caller cancel outgoing DM call (actor == caller)
        ServerManager.registerPendingDmCall(1, 2);
        check("caller can cancel pending DM call", ServerManager.consumePendingDmCallForReject(1, 2));
        check("cancelled DM call cannot be accepted afterwards", !ServerManager.consumePendingDmCall(1, 2, true));

        ServerManager.resetForRestart();
    }

    private static void testResolvePeerLanIp() {
        try (ServerSocket ss = new ServerSocket(0, 2, InetAddress.getByName("127.0.0.1"));
             Socket c1 = new Socket("127.0.0.1", ss.getLocalPort());
             Socket s1 = ss.accept();
             Socket c2 = new Socket("127.0.0.1", ss.getLocalPort());
             Socket s2 = ss.accept()) {
            ClientHandler lanPeer = new ClientHandler(s1) {
                @Override public String getRemoteAddress() { return "10.205.185.99"; }
                @Override public String getLocalAddress() { return "10.205.185.42"; }
            };
            ClientHandler localPeer = new ClientHandler(s2) {
                @Override public String getRemoteAddress() { return "127.0.0.1"; }
                @Override public String getLocalAddress() { return "127.0.0.1"; }
            };
            ClientHandler lanRecipient = new ClientHandler(s1) {
                @Override public String getRemoteAddress() { return "10.205.185.99"; }
                @Override public String getLocalAddress() { return "10.205.185.42"; }
            };

            check("resolvePeerLanIp keeps remote LAN IP",
                    "10.205.185.99".equals(ClientHandler.resolvePeerLanIp(lanPeer, localPeer)));
            check("resolvePeerLanIp substitutes server LAN IP for loopback peer",
                    "10.205.185.42".equals(ClientHandler.resolvePeerLanIp(localPeer, lanRecipient)));
            check("resolvePeerLanIp returns null when both peers loopback",
                    ClientHandler.resolvePeerLanIp(localPeer, localPeer) == null);
        } catch (Exception e) {
            System.err.println("FAIL [resolvePeerLanIp exception]: " + e.getMessage());
            failures.incrementAndGet();
        }
    }

    private static void testMediaCipherAesGcm() {
        try {
            String keyB64 = MediaCipher.generateKeyBase64();
            SecretKey key = MediaCipher.decodeKey(keyB64);
            SecretKey wrongKey = MediaCipher.decodeKey(MediaCipher.generateKeyBase64());

            byte[] smallAudio = new byte[640];
            new SecureRandom().nextBytes(smallAudio);
            byte[] encSmall = MediaCipher.encrypt(smallAudio, key);
            check("MediaCipher encrypts audio frame (ciphertext != plaintext)", !Arrays.equals(smallAudio, encSmall));
            byte[] decSmall = MediaCipher.decrypt(encSmall, key);
            check("MediaCipher roundtrip small PCM frame", Arrays.equals(smallAudio, decSmall));

            byte[] largeJpeg = new byte[12_500];
            new SecureRandom().nextBytes(largeJpeg);
            byte[] encLarge = MediaCipher.encrypt(largeJpeg, key);
            byte[] decLarge = MediaCipher.decrypt(encLarge, key);
            check("MediaCipher roundtrip large JPEG frame (>10KB)", Arrays.equals(largeJpeg, decLarge));

            byte[] tampered = Arrays.copyOf(encSmall, encSmall.length);
            tampered[tampered.length - 1] ^= 0x01;
            boolean tamperRejected = false;
            try {
                MediaCipher.decrypt(tampered, key);
            } catch (GeneralSecurityException expected) {
                tamperRejected = true;
            }
            check("MediaCipher rejects 1-byte tampered frame", tamperRejected);

            boolean wrongKeyRejected = false;
            try {
                MediaCipher.decrypt(encSmall, wrongKey);
            } catch (GeneralSecurityException expected) {
                wrongKeyRejected = true;
            }
            check("MediaCipher rejects wrong AES key", wrongKeyRejected);
        } catch (Exception e) {
            e.printStackTrace();
            check("MediaCipher unexpected exception", false);
        }
    }

    private static void testServerManagerMediaKeyLifecycle() {
        ServerManager.resetForRestart();
        String ns = "CH:77";
        String ip1 = ServerManager.allocateMulticastIp(ns);
        String k1 = ServerManager.getMediaKey(ns);
        String k2 = ServerManager.getMediaKey(ns);
        check("ServerManager generates non-blank 128-bit mediaKey",
                k1 != null && !k1.isBlank() && MediaCipher.decodeKey(k1) != null);
        check("ServerManager reuses same mediaKey for active namespace", k1.equals(k2));

        ServerManager.releaseMulticastIp(ns);
        String ip2 = ServerManager.allocateMulticastIp(ns);
        String k3 = ServerManager.getMediaKey(ns);
        check("ServerManager rotates mediaKey after release", ip1.startsWith("230.0.0.") && ip2.startsWith("230.0.0.") && !k1.equals(k3));
        ServerManager.resetForRestart();
    }

    private static void testAuthRateLimiter() {
        AuthRateLimiter.resetAll();
        String user = "bruteUser";
        for (int i = 0; i < AuthRateLimiter.LOGIN_MAX_ATTEMPTS; i++) {
            check("AuthRateLimiter allows login before lock #" + i,
                    AuthRateLimiter.checkLoginRetryAfterSec("10.0.0.5:" + (12000 + i), user) == 0);
            AuthRateLimiter.recordLoginFailure("10.0.0.5:" + (12000 + i), user);
        }
        check("AuthRateLimiter locks 6th login attempt across ephemeral ports",
                AuthRateLimiter.checkLoginRetryAfterSec("10.0.0.5:54321", user) > 0);
        AuthRateLimiter.resetLogin("10.0.0.5:9999", user);
        check("AuthRateLimiter unlocks after resetLogin",
                AuthRateLimiter.checkLoginRetryAfterSec("10.0.0.5", user) == 0);

        for (int i = 0; i < AuthRateLimiter.REGISTER_MAX_ATTEMPTS; i++) {
            check("AuthRateLimiter allows register #" + i,
                    AuthRateLimiter.checkAndRecordRegister("10.0.0.8:" + (20000 + i)) == 0);
        }
        check("AuthRateLimiter blocks 6th register from same IP",
                AuthRateLimiter.checkAndRecordRegister("10.0.0.8:29999") > 0);

        for (int i = 0; i < AuthRateLimiter.FORGOT_MAX_ATTEMPTS; i++) {
            check("AuthRateLimiter allows forgot-password #" + i,
                    AuthRateLimiter.checkAndRecordForgotPassword("10.0.0.9:" + (30000 + i)) == 0);
        }
        check("AuthRateLimiter blocks 6th forgot-password from same IP",
                AuthRateLimiter.checkAndRecordForgotPassword("10.0.0.9:39999") > 0);
        AuthRateLimiter.resetAll();
    }

    private static void testTlsServerHandshake() {
        if (!TlsConfig.isTlsEnabled()) {
            check("TlsConfig skipped because lancord.tls=false", true);
            return;
        }
        try (ServerSocket ss = TlsConfig.createServerSocket(0)) {
            check("TlsConfig creates SSLServerSocket", ss instanceof SSLServerSocket);
            String fp = TlsConfig.getLastFingerprintSha256();
            check("TlsConfig computes SHA-256 cert fingerprint", fp != null && fp.contains(":"));

            int port = ss.getLocalPort();
            AtomicReference<String> serverSeen = new AtomicReference<>("");
            Thread serverThread = new Thread(() -> {
                try (Socket client = ss.accept();
                     BufferedReader in = new BufferedReader(new InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8));
                     PrintWriter out = new PrintWriter(new OutputStreamWriter(client.getOutputStream(), StandardCharsets.UTF_8), true)) {
                    serverSeen.set(in.readLine());
                    out.println(JsonUtil.serialize(new Message(MessageType.ERROR, JsonUtil.valueToTree("tls-ok"))));
                } catch (Exception ignored) {
                }
            }, "TlsSelfCheck-Server");
            serverThread.setDaemon(true);
            serverThread.start();

            SSLContext ctx = SSLContext.getInstance("TLS");
            ctx.init(null, new TrustManager[]{new X509TrustManager() {
                @Override public void checkClientTrusted(X509Certificate[] c, String a) {}
                @Override public void checkServerTrusted(X509Certificate[] c, String a) {}
                @Override public X509Certificate[] getAcceptedIssuers() { return new X509Certificate[0]; }
            }}, new SecureRandom());

            try (SSLSocket sock = (SSLSocket) ctx.getSocketFactory().createSocket("127.0.0.1", port)) {
                sock.setSoTimeout(3000);
                sock.startHandshake();
                String proto = sock.getSession().getProtocol();
                check("TLS negotiated TLSv1.3 or TLSv1.2 (" + proto + ")",
                        "TLSv1.3".equals(proto) || "TLSv1.2".equals(proto));
                PrintWriter out = new PrintWriter(new OutputStreamWriter(sock.getOutputStream(), StandardCharsets.UTF_8), true);
                BufferedReader in = new BufferedReader(new InputStreamReader(sock.getInputStream(), StandardCharsets.UTF_8));
                String ping = JsonUtil.serialize(new Message(MessageType.LOGIN, JsonUtil.createObjectNode()));
                out.println(ping);
                String resp = in.readLine();
                check("TLS JSON roundtrip succeeds", resp != null && resp.contains("tls-ok") && ping.equals(serverSeen.get()));
            }
            serverThread.join(2000);
        } catch (Exception e) {
            e.printStackTrace();
            check("TlsConfig TLS handshake unexpected exception", false);
        }
    }
}
