package edu.vku.lancord.server.core;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLServerSocket;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.security.cert.Certificate;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.prefs.Preferences;

/**
 * Cấu hình TLS 1.3/1.2 cho TCP control-plane của LANCord Server.
 * <p>
 * Tự sinh keystore PKCS12 self-signed (RSA 2048) bằng {@code keytool} của JDK nếu chưa tồn tại,
 * không hard-code mật khẩu trong mã nguồn (lấy từ {@code LANCORD_TLS_PASSWORD} hoặc sinh ngẫu nhiên
 * lưu qua {@link Preferences}).
 */
public final class TlsConfig {

    private static final String DEFAULT_KEYSTORE = "server_keystore.p12";
    private static final String KEY_ALIAS = "lancord";
    private static final String PREF_KEYSTORE_PASS = "keystorePass";
    private static final Preferences PREFS = Preferences.userNodeForPackage(TlsConfig.class);

    private static volatile String lastFingerprintSha256 = "";

    private TlsConfig() {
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

    public static String getLastFingerprintSha256() {
        return lastFingerprintSha256;
    }

    public static ServerSocket createServerSocket(int port) throws IOException {
        if (!isTlsEnabled()) {
            lastFingerprintSha256 = "";
            return new ServerSocket(port);
        }
        Path keystorePath = resolveKeystorePath();
        char[] password = resolveOrCreatePassword();
        if (!Files.exists(keystorePath)) {
            generateSelfSignedKeystore(keystorePath, password);
        }
        try {
            KeyStore ks = KeyStore.getInstance("PKCS12");
            try (InputStream in = Files.newInputStream(keystorePath)) {
                ks.load(in, password);
            }
            lastFingerprintSha256 = extractFingerprint(ks);

            KeyManagerFactory kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
            kmf.init(ks, password);

            SSLContext ctx = SSLContext.getInstance("TLS");
            ctx.init(kmf.getKeyManagers(), null, new SecureRandom());

            SSLServerSocket serverSocket = (SSLServerSocket) ctx.getServerSocketFactory().createServerSocket(port);
            String[] protocols = selectSupportedProtocols(serverSocket.getSupportedProtocols());
            if (protocols.length > 0) {
                serverSocket.setEnabledProtocols(protocols);
            }
            return serverSocket;
        } catch (GeneralSecurityException e) {
            throw new IOException("Không thể khởi tạo TLS ServerSocket: " + e.getMessage(), e);
        }
    }

    private static Path resolveKeystorePath() {
        String envPath = System.getenv("LANCORD_TLS_KEYSTORE");
        if (envPath != null && !envPath.isBlank()) {
            return Path.of(envPath.trim());
        }
        return Path.of(DEFAULT_KEYSTORE);
    }

    private static synchronized char[] resolveOrCreatePassword() {
        String envPass = System.getenv("LANCORD_TLS_PASSWORD");
        if (envPass != null && !envPass.isBlank()) {
            return envPass.toCharArray();
        }
        String stored = PREFS.get(PREF_KEYSTORE_PASS, null);
        if (stored == null || stored.length() < 16) {
            byte[] randomBytes = new byte[18];
            new SecureRandom().nextBytes(randomBytes);
            stored = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
            PREFS.put(PREF_KEYSTORE_PASS, stored);
        }
        return stored.toCharArray();
    }

    private static void generateSelfSignedKeystore(Path keystorePath, char[] password) throws IOException {
        Path parent = keystorePath.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        boolean isWin = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
        Path keytool = Path.of(System.getProperty("java.home"), "bin", isWin ? "keytool.exe" : "keytool");
        if (!Files.exists(keytool)) {
            throw new IOException("Không tìm thấy keytool tại " + keytool);
        }
        String passStr = new String(password);
        List<String> cmd = List.of(
                keytool.toString(),
                "-genkeypair",
                "-alias", KEY_ALIAS,
                "-keyalg", "RSA",
                "-keysize", "2048",
                "-storetype", "PKCS12",
                "-keystore", keystorePath.toAbsolutePath().toString(),
                "-validity", "365",
                "-storepass", passStr,
                "-keypass", passStr,
                "-dname", "CN=LANCord LAN Server, OU=Network Programming, O=VKU, C=VN",
                "-ext", "SAN=DNS:localhost,IP:127.0.0.1"
        );
        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.redirectErrorStream(true);
        Process proc = pb.start();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (InputStream is = proc.getInputStream()) {
            is.transferTo(out);
        }
        try {
            int exit = proc.waitFor();
            if (exit != 0) {
                throw new IOException("keytool thất bại (exit=" + exit + "): "
                        + out.toString(StandardCharsets.UTF_8).trim());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Bị gián đoạn khi tạo TLS keystore", e);
        }
    }

    private static String extractFingerprint(KeyStore ks) throws GeneralSecurityException {
        Certificate cert = ks.getCertificate(KEY_ALIAS);
        if (cert == null) {
            Enumeration<String> aliases = ks.aliases();
            if (aliases.hasMoreElements()) {
                cert = ks.getCertificate(aliases.nextElement());
            }
        }
        if (cert == null) {
            return "";
        }
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(cert.getEncoded());
        StringBuilder sb = new StringBuilder(digest.length * 3);
        for (int i = 0; i < digest.length; i++) {
            if (i > 0) sb.append(':');
            sb.append(String.format("%02X", digest[i]));
        }
        return sb.toString();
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
}
