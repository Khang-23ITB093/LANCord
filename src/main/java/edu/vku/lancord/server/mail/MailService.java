package edu.vku.lancord.server.mail;

import edu.vku.lancord.server.observe.EventKind;
import edu.vku.lancord.server.observe.ServerEventBus;

import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import java.io.*;
import java.net.ConnectException;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * Lightweight SMTP client using standard Java Sockets (supports SMTPS 465 and STARTTLS 587).
 * Does not require external mail libraries. Supports testing connection & authentication.
 * In dev-mode (when unconfigured), prints OTP to Server Console & stdout.
 */
public class MailService {
    private static final int TIMEOUT_MS = 10_000;
    private static final ExecutorService mailExecutor = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "SMTP-Worker");
        t.setDaemon(true);
        return t;
    });

    private static volatile String smtpHost = "";
    private static volatile int smtpPort = 465;
    private static volatile String smtpUser = "";
    private static volatile String smtpPassword = "";
    private static volatile String fromAddress = "";

    public static synchronized void configureFromEnvOrPrefs() {
        configureFromEnvIfUnset();
        if (isConfigured()) {
            return;
        }
        try {
            java.util.prefs.Preferences prefs = java.util.prefs.Preferences.userNodeForPackage(
                    edu.vku.lancord.server.ui.ServerConsoleController.class);
            String host = prefs.get("smtpHost", "");
            int port = Integer.parseInt(prefs.get("smtpPort", "465"));
            String user = prefs.get("smtpUser", "");
            String pass = prefs.get("smtpPass", "");
            String from = prefs.get("smtpFrom", "");
            if (!host.isBlank() && !user.isBlank() && !pass.isBlank()) {
                configure(host, port, user, pass, from);
            }
        } catch (Exception ignored) {
        }
    }

    public static synchronized void configureFromEnvIfUnset() {
        if (isConfigured()) {
            return;
        }
        String user = System.getenv("LANCORD_SMTP_USER");
        String pass = System.getenv("LANCORD_SMTP_PASS");
        if (user == null || user.isBlank() || pass == null || pass.isBlank()) {
            return;
        }
        String host = System.getenv("LANCORD_SMTP_HOST");
        if (host == null || host.isBlank()) {
            host = "smtp.gmail.com";
        }
        int port = 465;
        String portRaw = System.getenv("LANCORD_SMTP_PORT");
        if (portRaw != null && !portRaw.isBlank()) {
            try {
                port = Integer.parseInt(portRaw.trim());
            } catch (NumberFormatException ignored) {}
        }
        String from = System.getenv("LANCORD_SMTP_FROM");
        configure(host, port, user, pass, from);
    }

    public static synchronized void configure(String host, int port, String user, String password, String from) {
        smtpHost = host != null ? host.trim() : "";
        smtpPort = port > 0 ? port : 465;
        smtpUser = user != null ? user.trim() : "";
        smtpPassword = password != null ? password.trim().replaceAll("\\s+", "") : "";
        fromAddress = (from != null && !from.isBlank()) ? from.trim() : smtpUser;
    }

    public static boolean isConfigured() {
        return !smtpHost.isBlank() && !smtpUser.isBlank() && !smtpPassword.isBlank();
    }

    public static String getSmtpHost() { return smtpHost; }
    public static int getSmtpPort() { return smtpPort; }
    public static String getSmtpUser() { return smtpUser; }
    public static String getFromAddress() { return fromAddress; }

    /**
     * Kiểm tra bắt tay TLS và xác thực tài khoản với máy chủ SMTP (tham khảo mailNP SmtpService).
     * Ném ngoại lệ với mô tả chi tiết nếu kết nối hoặc xác thực thất bại.
     */
    public static void testConnection(String host, int port, String user, String password) throws Exception {
        String cleanHost = host != null ? host.trim() : "";
        String cleanUser = user != null ? user.trim() : "";
        String cleanPass = password != null ? password.trim().replaceAll("\\s+", "") : "";
        int p = port > 0 ? port : 465;

        if (cleanHost.isEmpty() || cleanUser.isEmpty() || cleanPass.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập đầy đủ Host, Username và Mật khẩu ứng dụng (App Password).");
        }

        Socket socket = null;
        try {
            if (p == 465) {
                SSLSocketFactory factory = (SSLSocketFactory) SSLSocketFactory.getDefault();
                SSLSocket ssl = (SSLSocket) factory.createSocket(cleanHost, p);
                ssl.setSoTimeout(TIMEOUT_MS);
                ssl.startHandshake();
                socket = ssl;
            } else {
                // Cổng 587 hoặc cổng thường có STARTTLS
                Socket plain = new Socket(cleanHost, p);
                plain.setSoTimeout(TIMEOUT_MS);
                BufferedReader in = new BufferedReader(new InputStreamReader(plain.getInputStream(), StandardCharsets.UTF_8));
                PrintWriter out = new PrintWriter(new OutputStreamWriter(plain.getOutputStream(), StandardCharsets.UTF_8), true);

                readExpected(in, "220");
                out.println("EHLO localhost");
                readUntilBlankOrCode(in, "250");

                out.println("STARTTLS");
                readExpected(in, "220");

                SSLSocketFactory factory = (SSLSocketFactory) SSLSocketFactory.getDefault();
                SSLSocket ssl = (SSLSocket) factory.createSocket(plain, cleanHost, p, true);
                ssl.startHandshake();
                socket = ssl;
            }

            socket.setSoTimeout(TIMEOUT_MS);
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            PrintWriter out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);

            if (p == 465) {
                readExpected(in, "220");
            }
            out.println("EHLO localhost");
            readUntilBlankOrCode(in, "250");

            out.println("AUTH LOGIN");
            readExpected(in, "334");

            out.println(Base64.getEncoder().encodeToString(cleanUser.getBytes(StandardCharsets.UTF_8)));
            readExpected(in, "334");

            out.println(Base64.getEncoder().encodeToString(cleanPass.getBytes(StandardCharsets.UTF_8)));
            String authResp = in.readLine();
            if (authResp == null || !authResp.startsWith("235")) {
                if (authResp != null && authResp.startsWith("535")) {
                    throw new IllegalStateException("Xác thực thất bại (535)! Mật khẩu ứng dụng (App Password 16 ký tự) hoặc Username không đúng.");
                }
                throw new IllegalStateException("Xác thực thất bại từ máy chủ SMTP: " + authResp);
            }

            out.println("QUIT");
            try { readExpected(in, "221"); } catch (Exception ignored) {}
        } catch (UnknownHostException e) {
            throw new IllegalStateException("Không tìm thấy máy chủ SMTP '" + cleanHost + "'. Vui lòng kiểm tra lại Host!");
        } catch (SocketTimeoutException e) {
            throw new IllegalStateException("Quá thời gian kết nối (Timeout " + (TIMEOUT_MS / 1000) + "s) tới " + cleanHost + ":" + p);
        } catch (ConnectException e) {
            throw new IllegalStateException("Không thể kết nối tới " + cleanHost + ":" + p + " (Từ chối kết nối hoặc sai cổng).");
        } finally {
            if (socket != null) {
                try { socket.close(); } catch (Exception ignored) {}
            }
        }
    }

    public static void sendOtpAsync(String toEmail, String code, String purpose, Consumer<Boolean> callback) {
        mailExecutor.execute(() -> {
            boolean success = false;
            try {
                if (!isConfigured()) {
                    String logMsg = String.format("[DEV-MODE OTP] To: %s | Code: %s | Purpose: %s", toEmail, code, purpose);
                    System.out.println(logMsg);
                    ServerEventBus.publish(EventKind.SERVER_START, "mail-dev", logMsg);
                    success = true;
                } else {
                    String subject = "LANCord Verification Code: " + code;
                    String body = "Hello,\r\n\r\nYour LANCord verification code for " + purpose + " is:\r\n\r\n"
                            + "    " + code + "\r\n\r\n"
                            + "This code will expire in 10 minutes.\r\n"
                            + "If you did not request this, please ignore this email.\r\n";
                    sendEmailSync(toEmail, subject, body);
                    ServerEventBus.publish(EventKind.SERVER_START, "mail-service", "OTP sent to " + toEmail);
                    success = true;
                }
            } catch (Exception e) {
                System.err.println("[MailService] Failed to send email to " + toEmail + ": " + e.getMessage());
                ServerEventBus.publish(EventKind.SERVER_ERROR, "mail-service", "Send fail to " + toEmail + ": " + e.getMessage());
            }
            if (callback != null) {
                final boolean res = success;
                callback.accept(res);
            }
        });
    }

    public static void sendEmailSync(String toEmail, String subject, String body) throws Exception {
        if (smtpHost.isBlank() || smtpUser.isBlank() || smtpPassword.isBlank()) {
            throw new IllegalStateException("SMTP settings are not configured");
        }

        Socket socket = null;
        try {
            if (smtpPort == 465) {
                SSLSocketFactory factory = (SSLSocketFactory) SSLSocketFactory.getDefault();
                SSLSocket ssl = (SSLSocket) factory.createSocket(smtpHost, smtpPort);
                ssl.setSoTimeout(TIMEOUT_MS);
                ssl.startHandshake();
                socket = ssl;
            } else {
                Socket plain = new Socket(smtpHost, smtpPort);
                plain.setSoTimeout(TIMEOUT_MS);
                BufferedReader in = new BufferedReader(new InputStreamReader(plain.getInputStream(), StandardCharsets.UTF_8));
                PrintWriter out = new PrintWriter(new OutputStreamWriter(plain.getOutputStream(), StandardCharsets.UTF_8), true);

                readExpected(in, "220");
                out.println("EHLO localhost");
                readUntilBlankOrCode(in, "250");

                out.println("STARTTLS");
                readExpected(in, "220");

                SSLSocketFactory factory = (SSLSocketFactory) SSLSocketFactory.getDefault();
                SSLSocket ssl = (SSLSocket) factory.createSocket(plain, smtpHost, smtpPort, true);
                ssl.startHandshake();
                socket = ssl;
            }

            socket.setSoTimeout(TIMEOUT_MS);
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            PrintWriter out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);

            if (smtpPort == 465) {
                readExpected(in, "220");
            }
            out.println("EHLO localhost");
            readUntilBlankOrCode(in, "250");

            out.println("AUTH LOGIN");
            readExpected(in, "334");

            out.println(Base64.getEncoder().encodeToString(smtpUser.getBytes(StandardCharsets.UTF_8)));
            readExpected(in, "334");

            out.println(Base64.getEncoder().encodeToString(smtpPassword.getBytes(StandardCharsets.UTF_8)));
            String authResp = in.readLine();
            if (authResp == null || !authResp.startsWith("235")) {
                if (authResp != null && authResp.startsWith("535")) {
                    throw new IllegalStateException("Xác thực thất bại (535)! Mật khẩu ứng dụng hoặc Username không đúng.");
                }
                throw new IllegalStateException("Xác thực thất bại: " + authResp);
            }

            String from = fromAddress.isEmpty() ? smtpUser : fromAddress;
            out.println("MAIL FROM:<" + from + ">");
            readExpected(in, "250");

            out.println("RCPT TO:<" + toEmail + ">");
            readExpected(in, "250");

            out.println("DATA");
            readExpected(in, "354");

            out.println("From: " + from);
            out.println("To: " + toEmail);
            out.println("Subject: " + subject);
            out.println("Content-Type: text/plain; charset=UTF-8");
            out.println();
            out.println(body);
            out.println(".");

            readExpected(in, "250");

            out.println("QUIT");
            try { readExpected(in, "221"); } catch (Exception ignored) {}
        } finally {
            if (socket != null) {
                try { socket.close(); } catch (Exception ignored) {}
            }
        }
    }

    private static String readExpected(BufferedReader in, String expectedCodePrefix) throws Exception {
        String line = in.readLine();
        if (line == null || !line.startsWith(expectedCodePrefix)) {
            throw new IllegalStateException("SMTP Error: expected " + expectedCodePrefix + ", received: " + line);
        }
        return line;
    }

    private static void readUntilBlankOrCode(BufferedReader in, String code) throws Exception {
        String line;
        while ((line = in.readLine()) != null) {
            if (line.startsWith(code + " ")) {
                break;
            }
            if (!line.startsWith(code + "-") && line.isBlank()) {
                break;
            }
        }
    }
}
