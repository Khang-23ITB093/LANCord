package edu.vku.lancord.server.core;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Giới hạn tần suất (sliding window) cho các thao tác xác thực nhạy cảm trên server:
 * đăng nhập sai, đăng ký hàng loạt và yêu cầu đặt lại mật khẩu.
 */
public final class AuthRateLimiter {

    public static final int LOGIN_MAX_ATTEMPTS = 5;
    public static final long LOGIN_WINDOW_MS = 5 * 60_000L;

    public static final int REGISTER_MAX_ATTEMPTS = 5;
    public static final long REGISTER_WINDOW_MS = 10 * 60_000L;

    public static final int FORGOT_MAX_ATTEMPTS = 5;
    public static final long FORGOT_WINDOW_MS = 10 * 60_000L;

    private static final Map<String, Deque<Long>> loginFailures = new ConcurrentHashMap<>();
    private static final Map<String, Deque<Long>> registerAttempts = new ConcurrentHashMap<>();
    private static final Map<String, Deque<Long>> forgotAttempts = new ConcurrentHashMap<>();

    private AuthRateLimiter() {
    }

    public static long checkLoginRetryAfterSec(String ip, String username) {
        String key = loginKey(ip, username);
        long now = System.currentTimeMillis();
        Deque<Long> q = loginFailures.get(key);
        if (q == null) {
            return 0L;
        }
        synchronized (q) {
            prune(q, now - LOGIN_WINDOW_MS);
            if (q.size() < LOGIN_MAX_ATTEMPTS) {
                return 0L;
            }
            Long oldest = q.peekFirst();
            if (oldest == null) {
                return 0L;
            }
            long remainingMs = (oldest + LOGIN_WINDOW_MS) - now;
            return Math.max(1L, (remainingMs + 999L) / 1000L);
        }
    }

    public static void recordLoginFailure(String ip, String username) {
        String key = loginKey(ip, username);
        long now = System.currentTimeMillis();
        Deque<Long> q = loginFailures.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (q) {
            prune(q, now - LOGIN_WINDOW_MS);
            q.addLast(now);
        }
    }

    public static void resetLogin(String ip, String username) {
        loginFailures.remove(loginKey(ip, username));
    }

    public static long checkAndRecordRegister(String ip) {
        return checkAndRecord(registerAttempts, "REG:" + normalizeIp(ip),
                REGISTER_MAX_ATTEMPTS, REGISTER_WINDOW_MS);
    }

    public static long checkAndRecordForgotPassword(String ip) {
        return checkAndRecord(forgotAttempts, "FP:" + normalizeIp(ip),
                FORGOT_MAX_ATTEMPTS, FORGOT_WINDOW_MS);
    }

    public static void resetAll() {
        loginFailures.clear();
        registerAttempts.clear();
        forgotAttempts.clear();
    }

    private static long checkAndRecord(Map<String, Deque<Long>> map, String key, int maxAttempts, long windowMs) {
        long now = System.currentTimeMillis();
        Deque<Long> q = map.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (q) {
            prune(q, now - windowMs);
            if (q.size() >= maxAttempts) {
                Long oldest = q.peekFirst();
                long remainingMs = oldest == null ? windowMs : (oldest + windowMs) - now;
                return Math.max(1L, (remainingMs + 999L) / 1000L);
            }
            q.addLast(now);
            return 0L;
        }
    }

    private static void prune(Deque<Long> q, long cutoff) {
        while (!q.isEmpty() && q.peekFirst() <= cutoff) {
            q.pollFirst();
        }
    }

    private static String loginKey(String ip, String username) {
        String normUser = username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
        return normalizeIp(ip) + "|" + normUser;
    }

    static String normalizeIp(String rawIp) {
        if (rawIp == null || rawIp.isBlank()) {
            return "?";
        }
        String s = rawIp.trim();
        if (s.startsWith("[")) {
            int endBracket = s.indexOf(']');
            if (endBracket > 0) {
                return s.substring(1, endBracket);
            }
        }
        int firstColon = s.indexOf(':');
        int lastColon = s.lastIndexOf(':');
        if (firstColon > 0 && firstColon == lastColon) {
            return s.substring(0, firstColon);
        }
        return s;
    }
}
