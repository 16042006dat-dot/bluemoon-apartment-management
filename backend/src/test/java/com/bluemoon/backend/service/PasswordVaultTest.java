package com.bluemoon.backend.service;

import com.bluemoon.backend.exception.BadRequestException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PasswordVaultTest {

    private final PasswordVault vault = new PasswordVault("a".repeat(32));

    @Test
    void encryptThenDecrypt() {
        String stored = vault.encrypt("Mật khẩu 123");
        assertNotEquals(stored, vault.encrypt("Mật khẩu 123"), "mỗi lần mã hóa phải khác nhau");
        assertEquals("Mật khẩu 123", vault.decrypt(stored));
    }

    @Test
    void wrongKeyOrMissingData_giveClearError() {
        String stored = vault.encrypt("abc12345");
        assertThrows(BadRequestException.class, () -> new PasswordVault("b".repeat(32)).decrypt(stored));
        assertThrows(BadRequestException.class, () -> vault.decrypt(null));
    }

    @Test
    void blankKey_turnsFeatureOff() {
        PasswordVault off = new PasswordVault("");
        assertNull(off.encrypt("abc12345"));
        assertThrows(BadRequestException.class, () -> off.decrypt("x"));
        assertThrows(IllegalStateException.class, () -> new PasswordVault("short"));
    }
}
