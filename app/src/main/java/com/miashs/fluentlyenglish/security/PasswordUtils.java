package com.miashs.fluentlyenglish.security;

import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Objects;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public final class PasswordUtils {

    private static final int SALT_BYTES = 16;
    private static final int HASH_BYTES = 32;
    private static final int ITERATIONS = 600_000;
    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final char[] HEX = "0123456789abcdef".toCharArray();

    private PasswordUtils() {
    }

    public static String generateSalt() {
        byte[] salt = new byte[SALT_BYTES];
        SECURE_RANDOM.nextBytes(salt);
        try {
            return toHex(salt);
        } finally {
            Arrays.fill(salt, (byte) 0);
        }
    }

    public static String hashPassword(char[] password, String salt)
            throws GeneralSecurityException {
        Objects.requireNonNull(password, "password");
        byte[] saltBytes = fromHex(salt, SALT_BYTES);
        if (saltBytes == null) {
            throw new IllegalArgumentException("Salt must be 16 bytes encoded as hexadecimal.");
        }
        byte[] hash = null;
        try {
            hash = deriveKey(password, saltBytes, ITERATIONS);
            return toHex(hash);
        } finally {
            Arrays.fill(saltBytes, (byte) 0);
            if (hash != null) {
                Arrays.fill(hash, (byte) 0);
            }
        }
    }

    public static boolean verifyPassword(char[] password, String salt, String expectedHash)
            throws GeneralSecurityException {
        if (password == null || password.length == 0) {
            return false;
        }
        byte[] saltBytes = fromHex(salt, SALT_BYTES);
        byte[] expectedHashBytes = fromHex(expectedHash, HASH_BYTES);
        if (saltBytes == null || expectedHashBytes == null) {
            if (saltBytes != null) {
                Arrays.fill(saltBytes, (byte) 0);
            }
            if (expectedHashBytes != null) {
                Arrays.fill(expectedHashBytes, (byte) 0);
            }
            return false;
        }
        byte[] actualHash = null;
        try {
            actualHash = deriveKey(password, saltBytes, ITERATIONS);
            return MessageDigest.isEqual(actualHash, expectedHashBytes);
        } finally {
            Arrays.fill(saltBytes, (byte) 0);
            Arrays.fill(expectedHashBytes, (byte) 0);
            if (actualHash != null) {
                Arrays.fill(actualHash, (byte) 0);
            }
        }
    }

    static byte[] deriveKey(char[] password, byte[] salt, int iterations)
            throws GeneralSecurityException {
        Objects.requireNonNull(password, "password");
        Objects.requireNonNull(salt, "salt");
        if (password.length == 0) {
            throw new IllegalArgumentException("Password must not be empty.");
        }
        if (iterations < 1) {
            throw new IllegalArgumentException("Iterations must be positive.");
        }

        ByteBuffer encodedPassword = StandardCharsets.UTF_8.encode(CharBuffer.wrap(password));
        byte[] passwordBytes = new byte[encodedPassword.remaining()];
        encodedPassword.get(passwordBytes);
        if (encodedPassword.hasArray()) {
            Arrays.fill(encodedPassword.array(), (byte) 0);
        }

        byte[] block = Arrays.copyOf(salt, salt.length + 4);
        block[block.length - 1] = 1;
        byte[] current = null;
        byte[] next = null;
        byte[] derivedKey = null;
        boolean completed = false;
        try {
            // PBKDF2-HMAC-SHA256 via Mac keeps this algorithm available on Android API 23-25.
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(passwordBytes, HMAC_ALGORITHM));
            current = mac.doFinal(block);
            next = new byte[HASH_BYTES];
            derivedKey = current.clone();
            for (int i = 1; i < iterations; i++) {
                mac.update(current);
                mac.doFinal(next, 0);
                for (int j = 0; j < derivedKey.length; j++) {
                    derivedKey[j] ^= next[j];
                }
                byte[] previous = current;
                current = next;
                next = previous;
            }
            completed = true;
            return derivedKey;
        } finally {
            Arrays.fill(passwordBytes, (byte) 0);
            Arrays.fill(block, (byte) 0);
            if (current != null) {
                Arrays.fill(current, (byte) 0);
            }
            if (next != null) {
                Arrays.fill(next, (byte) 0);
            }
            if (!completed && derivedKey != null) {
                Arrays.fill(derivedKey, (byte) 0);
            }
        }
    }

    private static byte[] fromHex(String value, int expectedBytes) {
        if (value == null || value.length() != expectedBytes * 2) {
            return null;
        }
        byte[] bytes = new byte[expectedBytes];
        for (int i = 0; i < bytes.length; i++) {
            int high = hexDigit(value.charAt(i * 2));
            int low = hexDigit(value.charAt(i * 2 + 1));
            if (high < 0 || low < 0) {
                Arrays.fill(bytes, (byte) 0);
                return null;
            }
            bytes[i] = (byte) ((high << 4) | low);
        }
        return bytes;
    }

    private static int hexDigit(char value) {
        if (value >= '0' && value <= '9') {
            return value - '0';
        }
        if (value >= 'a' && value <= 'f') {
            return value - 'a' + 10;
        }
        if (value >= 'A' && value <= 'F') {
            return value - 'A' + 10;
        }
        return -1;
    }

    private static String toHex(byte[] bytes) {
        char[] result = new char[bytes.length * 2];
        for (int i = 0; i < bytes.length; i++) {
            int value = bytes[i] & 0xff;
            result[i * 2] = HEX[value >>> 4];
            result[i * 2 + 1] = HEX[value & 0x0f];
        }
        return new String(result);
    }
}
