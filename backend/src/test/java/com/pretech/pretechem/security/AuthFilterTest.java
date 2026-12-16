package com.pretech.pretechem.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.MalformedJwtException;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthFilterTest {

    private final JwtService jwt = mock(JwtService.class);
    private final DeviceTokenValidator validator = mock(DeviceTokenValidator.class);
    private final AuthFilter filter = new AuthFilter(jwt, new ObjectMapper(), validator);
    private final FilterChain chain = mock(FilterChain.class);

    private MockHttpServletRequest request(String uri) {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", uri);
        req.setContextPath("/api/emm/v1");
        req.addHeader("Authorization", "Bearer token");
        return req;
    }

    private Claims adminClaims() {
        Claims c = mock(Claims.class);
        when(c.get("typ", String.class)).thenReturn("ADMIN");
        when(c.get("tid", Number.class)).thenReturn(1L);
        when(c.get("uid", Number.class)).thenReturn(2L);
        when(c.get("usr", String.class)).thenReturn("Pretech");
        when(c.get("rol", String.class)).thenReturn("SUPER_ADMIN");
        return c;
    }

    private Claims deviceClaims() {
        Claims c = mock(Claims.class);
        when(c.get("typ", String.class)).thenReturn("DEVICE");
        when(c.get("tid", Number.class)).thenReturn(1L);
        when(c.get("did", Number.class)).thenReturn(3L);
        return c;
    }

    @Test
    void adminDeviceDetailUsesAdminKey() throws Exception {
        Claims claims = adminClaims();
        when(jwt.parseAdmin("token")).thenReturn(claims);
        filter.doFilter(request("/api/emm/v1/admin/devices/1"),
                new MockHttpServletResponse(), chain);
        verify(jwt).parseAdmin("token");
        verify(jwt, never()).parseDevice(anyString());
        verify(chain).doFilter(any(), any());
    }

    @Test
    void heartbeatUsesDeviceKey() throws Exception {
        Claims claims = deviceClaims();
        when(jwt.parseDevice("token")).thenReturn(claims);
        when(validator.isValid(1L, 3L, "token")).thenReturn(true);
        filter.doFilter(request("/api/emm/v1/devices/3/heartbeat"),
                new MockHttpServletResponse(), chain);
        verify(jwt).parseDevice("token");
        verify(jwt, never()).parseAdmin(anyString());
        verify(validator).isValid(1L, 3L, "token");
        verify(chain).doFilter(any(), any());
    }

    @Test
    void revokedDeviceTokenReturns401() throws Exception {
        Claims claims = deviceClaims();
        when(jwt.parseDevice("token")).thenReturn(claims);
        when(validator.isValid(1L, 3L, "token")).thenReturn(false);
        MockHttpServletResponse resp = new MockHttpServletResponse();
        filter.doFilter(request("/api/emm/v1/devices/3/heartbeat"), resp, chain);
        assertEquals(401, resp.getStatus());
        assertTrue(resp.getContentAsString().contains("40101"));
        verify(chain, never()).doFilter(any(), any());
    }

    @Test
    void invalidJwtReturns401WithBody() throws Exception {
        when(jwt.parseAdmin("token")).thenThrow(new MalformedJwtException("bad"));
        MockHttpServletResponse resp = new MockHttpServletResponse();
        filter.doFilter(request("/api/emm/v1/admin/devices"), resp, chain);
        assertEquals(401, resp.getStatus());
        assertTrue(resp.getContentAsString().contains("40101"));
        verify(chain, never()).doFilter(any(), any());
    }
}
