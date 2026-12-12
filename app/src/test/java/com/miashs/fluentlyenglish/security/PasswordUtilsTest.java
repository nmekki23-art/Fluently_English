package com.miashs.fluentlyenglish.security;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

public class PasswordUtilsTest {

    @Test
    public void deriveKeyMatchesPbkdf2HmacSha256Vector() throws GeneralSecurityException {
        byte[] actual = PasswordUtils.deriveKey(
                "password".toCharArray(),
                "salt".getBytes(StandardCharsets.UTF_8),
                1
        );
        byte[] expected = hexToBytes(
                "120fb6cffcf8b32c43e7225256c4f837a86548c92ccc35480805987cb70be17b"
        );

        assertArrayEquals(expected, actual);
    }

    @Test
    public void verifiesOnlyThePasswordUsedToCreateHash() throws GeneralSecurityException {
        char[] password = "learner-password".toCharArray();
        String salt = PasswordUtils.generateSalt();
        String hash = PasswordUtils.hashPassword(password, salt);

        assertTrue(PasswordUtils.verifyPassword(password, salt, hash));
        assertFalse(PasswordUtils.verifyPassword("different-password".toCharArray(), salt, hash));
        assertFalse(PasswordUtils.verifyPassword(password, "invalid", hash));
        assertNotEquals(hash, new String(password));
    }

    private static byte[] hexToBytes(String value) {
        byte[] result = new byte[value.length() / 2];
        for (int i = 0; i < result.length; i++) {
            result[i] = (byte) Integer.parseInt(value.substring(i * 2, i * 2 + 2), 16);
        }
        return result;
    }
}
