package edu.vku.lancord.client.network;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.prefs.Preferences;

/**
 * Factory tạo kết nối TCP (mặc định bọc TLS 1.3/1.2 với TOFU Certificate Pinning).
 * <p>
 * Lần đầu kết nối tới một cặp {@code host:port}, client lưu SHA-256 fingerprint của server certificate
 * vào {@link Preferences}. Các lần sau nếu fingerprint thay đổi bất thường (nguy cơ MITM/giả mạo server),
 * bắt tay TLS sẽ bị từ chối. Có thể xoá pin bằng {@code -Dlancord.tls.resetPin=true} hoặc
 * {@code LANCORD_TLS_RESET_PIN=true} nếu đổi máy chủ / tạo lại keystore.
 */
public final class TlsClientFactory {

    private static final String PIN_PREFIX = "pin:";
    private static final Preferences PREFS = Preferences.userNodeForPackage(TlsClientFactory.class);

    private TlsClientFactory() {
    }

    public static boolean isTlsEnabled() {
        String prop = System.getProperty("lancord.tls");
        if (prop != null && !prop.isBlank()) {
            return !"false".equalsIgnoreCase(prop.trim());
        }
        String env = System.getenv("LANCORD_TLS");
        if (env != null && !env.isBlank()) {
            return !"false".equalsIgnoreCase(env.trim());
        }
        return true;
    }

    public static boolean isResetPinEnabled() {
        String prop = System.getProperty("lancord.tls.resetPin");
        if (prop != null && !prop.isBlank()) {
            return "true".equalsIgnoreCase(prop.trim());
        }
        String env = System.getenv("LANCORD_TLS_RESET_PIN");
        return env != null && "true".equalsIgnoreCase(env.trim());
    }

    public static Socket createSocket(String host, int port, int timeoutMs) throws IOException {
        if (!isTlsEnabled()) {
            if (timeoutMs > 0) {
                Socket plain = new Socket();
                plain.connect(new InetSocketAddress(host, port), timeoutMs);
                return plain;
            }
            return new Socket(host, port);
        }

        if (isResetPinEnabled()) {
            clearPin(host, port);
        }

        SSLSocket sslSocket = null;
        try {
            TrustManager[] tms = new TrustManager[]{new TofuTrustManager(host, port)};
            SSLContext ctx = SSLContext.getInstance("TLS");
            ctx.init(null, tms, new SecureRandom());

            sslSocket = (SSLSocket) ctx.getSocketFactory().createSocket();
            String[] protocols = selectSupportedProtocols(sslSocket.getSupportedProtocols());
            if (protocols.length > 0) {
                sslSocket.setEnabledProtocols(protocols);
            }

            if (timeoutMs > 0) {
                sslSocket.connect(new InetSocketAddress(host, port), timeoutMs);
                sslSocket.setSoTimeout(timeoutMs);
            } else {
                sslSocket.connect(new InetSocketAddress(host, port));
            }
            sslSocket.startHandshake();
            if (timeoutMs > 0) {
                // Trả về vô hạn sau khi handshake xong để luồng listen() chờ dữ liệu dài hạn không bị timeout.
                sslSocket.setSoTimeout(0);
            }
            return sslSocket;
        } catch (IOException e) {
            closeQuietly(sslSocket);
            throw e;
        } catch (GeneralSecurityException e) {
            closeQuietly(sslSocket);
            throw new IOException("TLS setup failed: " + e.getMessage(), e);
        }
    }

    public static String sha256Fingerprint(byte[] encodedCert) throws GeneralSecurityException {
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(encodedCert);
        StringBuilder sb = new StringBuilder(digest.length * 3);
        for (int i = 0; i < digest.length; i++) {
            if (i > 0) sb.append(':');
            sb.append(String.format("%02X", digest[i]));
        }
        return sb.toString();
    }

    public static synchronized String getPinnedFingerprint(String host, int port) {
        return PREFS.get(pinKey(host, port), null);
    }

    public static synchronized void pinFingerprint(String host, int port, String fingerprint) {
        if (fingerprint == null || fingerprint.isBlank()) {
            clearPin(host, port);
        } else {
            PREFS.put(pinKey(host, port), fingerprint.trim().toUpperCase(Locale.ROOT));
        }
    }

    public static synchronized void clearPin(String host, int port) {
        PREFS.remove(pinKey(host, port));
    }

    public static synchronized void verifyOrPinFingerprint(String host, int port, String actualFingerprint)
            throws CertificateException {
        if (actualFingerprint == null || actualFingerprint.isBlank()) {
            throw new CertificateException("Empty server certificate fingerprint");
        }
        String key = pinKey(host, port);
        String expected = PREFS.get(key, null);
        if (expected == null) {
            PREFS.put(key, actualFingerprint);
            System.out.println("[TLS] Trusted new server certificate (TOFU) for "
                    + host + ":" + port + " SHA-256=" + actualFingerprint);
        } else if (!expected.equalsIgnoreCase(actualFingerprint)) {
            throw new CertificateException("Server certificate fingerprint changed for "
                    + host + ":" + port + " (possible MITM). Expected=" + expected
                    + ", Actual=" + actualFingerprint);
        }
    }

    private static String pinKey(String host, int port) {
        String normalized = host == null ? "" : host.trim().toLowerCase(Locale.ROOT);
        return PIN_PREFIX + normalized + ":" + port;
    }

    private static String[] selectSupportedProtocols(String[] supported) {
        List<String> chosen = new ArrayList<>(2);
        if (supported != null) {
            for (String p : supported) {
                if ("TLSv1.3".equals(p) || "TLSv1.2".equals(p)) {
                    chosen.add(p);
                }
            }
        }
        return chosen.toArray(new String[0]);
    }

    private static void closeQuietly(Socket s) {
        if (s != null) {
            try {
                s.close();
            } catch (IOException ignored) {
                // ignore cleanup failure on failed TLS connect
            }
        }
    }

    private static final class TofuTrustManager implements X509TrustManager {
        private final String host;
        private final int port;

        private TofuTrustManager(String host, int port) {
            this.host = host;
            this.port = port;
        }

        @Override
        public void checkClientTrusted(X509Certificate[] chain, String authType) throws CertificateException {
            throw new CertificateException("Client authentication is not supported");
        }

        @Override
        public void checkServerTrusted(X509Certificate[] chain, String authType) throws CertificateException {
            if (chain == null || chain.length == 0) {
                throw new CertificateException("Empty server certificate chain");
            }
            String actual;
            try {
                actual = sha256Fingerprint(chain[0].getEncoded());
            } catch (GeneralSecurityException e) {
                throw new CertificateException("Cannot compute server certificate fingerprint", e);
            }
            verifyOrPinFingerprint(host, port, actual);
        }

        @Override
        public X509Certificate[] getAcceptedIssuers() {
            return new X509Certificate[0];
        }
    }
}
