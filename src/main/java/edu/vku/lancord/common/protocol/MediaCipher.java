package edu.vku.lancord.common.protocol;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

/**
 * Mã hoá đối xứng AES-128-GCM cho luồng media UDP (multicast và P2P unicast fallback).
 * <p>
 * Mã hoá ở mức frame (trước khi phân mảnh UDP) với định dạng
 * {@code [IV 12 byte || Ciphertext || GCM Tag 16 byte]}, giữ nguyên hoàn toàn
 * 12-byte {@code UDPHeader} và kích thước {@code MAX_PAYLOAD = 1388}.
 */
public final class MediaCipher {

    public static final String ALGORITHM = "AES";
    public static final String TRANSFORMATION = "AES/GCM/NoPadding";
    public static final int KEY_BYTES = 16;
    public static final int IV_BYTES = 12;
    public static final int TAG_BITS = 128;
    private static final int TAG_BYTES = TAG_BITS / 8;

    private static final SecureRandom RANDOM = new SecureRandom();

    private MediaCipher() {
    }

    public static String generateKeyBase64() {
        byte[] key = new byte[KEY_BYTES];
        RANDOM.nextBytes(key);
        return Base64.getEncoder().encodeToString(key);
    }

    public static SecretKey decodeKey(String base64) {
        if (base64 == null || base64.isBlank()) {
            return null;
        }
        byte[] raw = Base64.getDecoder().decode(base64.trim());
        if (raw.length != KEY_BYTES) {
            throw new IllegalArgumentException("Invalid AES-128 key length: " + raw.length + " bytes");
        }
        return new SecretKeySpec(raw, ALGORITHM);
    }

    public static byte[] encrypt(byte[] plaintext, SecretKey key) throws GeneralSecurityException {
        if (plaintext == null) {
            throw new IllegalArgumentException("Plaintext cannot be null");
        }
        if (key == null) {
            throw new IllegalArgumentException("SecretKey cannot be null");
        }
        byte[] iv = new byte[IV_BYTES];
        RANDOM.nextBytes(iv);

        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
        byte[] ciphertext = cipher.doFinal(plaintext);

        byte[] out = new byte[IV_BYTES + ciphertext.length];
        System.arraycopy(iv, 0, out, 0, IV_BYTES);
        System.arraycopy(ciphertext, 0, out, IV_BYTES, ciphertext.length);
        return out;
    }

    public static byte[] decrypt(byte[] encrypted, SecretKey key) throws GeneralSecurityException {
        if (key == null) {
            throw new IllegalArgumentException("SecretKey cannot be null");
        }
        if (encrypted == null || encrypted.length < IV_BYTES + TAG_BYTES) {
            throw new GeneralSecurityException("Encrypted UDP frame too short");
        }
        byte[] iv = Arrays.copyOfRange(encrypted, 0, IV_BYTES);
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
        return cipher.doFinal(encrypted, IV_BYTES, encrypted.length - IV_BYTES);
    }
}
