package com.pretech.pretechem.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtServiceTest {

    private static String key(String s) {
        return Base64.getEncoder().encodeToString(s.getBytes(StandardCharsets.UTF_8));
    }

    private final JwtService jwt = new JwtService(
            key("01234567890123456789012345678901"),
            key("abcdefghijklmnopqrstuvwxyz654321"), 120L, 90L);

    @Test
    void adminTokenCarriesFirstLoginFlagAndRole() {
        String token = jwt.issueAdmin(1L, 2L, "Pretech", "SUPER_ADMIN", 1);
        Claims c = jwt.parseAdmin(token);
        assertEquals("ADMIN", c.get("typ", String.class));
        assertEquals("SUPER_ADMIN", c.get("rol", String.class));
        assertEquals(1, ((Number) c.get("flg")).intValue());
        assertEquals(0, ((Number) jwt.parseAdmin(
                jwt.issueAdmin(1L, 2L, "Pretech", "SUPER_ADMIN", 0)).get("flg")).intValue());
    }

    @Test
    void deviceTokensAreUniqueAndUseSeparateKey() {
        String first = jwt.issueDevice(1L, 3L);
        String second = jwt.issueDevice(1L, 3L);
        assertNotEquals(first, second);
        assertEquals("DEVICE", jwt.parseDevice(first).get("typ", String.class));
        assertThrows(JwtException.class, () -> jwt.parseAdmin(first));
        assertThrows(JwtException.class, () -> jwt.parseDevice(
                jwt.issueAdmin(1L, 2L, "Pretech", "ADMIN", 0)));
    }
}
