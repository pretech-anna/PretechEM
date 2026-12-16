package com.pretech.pretechem.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pretech.pretechem.common.Result;
import com.pretech.pretechem.common.ResultCode;
import com.pretech.pretechem.common.RolePermissions;
import com.pretech.pretechem.common.TenantContext;
import com.pretech.pretechem.common.TraceContext;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** 解析 Bearer JWT / 设备 token，写入 TenantContext。匿名路径直接放行。 */
@Component
public class AuthFilter extends OncePerRequestFilter {

    private static final String DEVICE_API_SUFFIX = "/devices/";

    private final JwtService jwt;
    private final ObjectMapper objectMapper;
    private final DeviceTokenValidator deviceTokenValidator;

    public AuthFilter(JwtService jwt, ObjectMapper objectMapper,
                      DeviceTokenValidator deviceTokenValidator) {
        this.jwt = jwt;
        this.objectMapper = objectMapper;
        this.deviceTokenValidator = deviceTokenValidator;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws ServletException, IOException {
        TraceContext.set(req.getHeader("X-Request-Id"));
        try {
            String auth = req.getHeader("Authorization");
            if (auth != null && auth.startsWith("Bearer ")) {
                String token = auth.substring(7).trim();
                try {
                    Claims claims = isDeviceApi(req)
                            ? jwt.parseDevice(token) : jwt.parseAdmin(token);
                    TenantContext.ContextInfo info;
                    if ("DEVICE".equals(claims.get("typ", String.class))) {
                        info = TenantContext.ContextInfo.device(
                                claims.get("tid", Number.class).longValue(),
                                claims.get("did", Number.class).longValue());
                    } else {
                        info = TenantContext.ContextInfo.admin(
                                claims.get("tid", Number.class).longValue(),
                                claims.get("uid", Number.class).longValue(),
                                claims.get("usr", String.class),
                                claims.get("rol", String.class));
                    }
                    if (info.device && !deviceTokenValidator.isValid(info.tenantId, info.deviceId, token)) {
                        // 重新注册后旧 token 立即失效（AT-03）
                        throw new IllegalArgumentException("device token revoked");
                    }
                    info.ip = req.getRemoteAddr();
                    TenantContext.set(info);

                    // 管理端请求写入 Spring Security 上下文，@PreAuthorize 才能生效。
                    // 设备端不需要细粒度权限，给一个 DEVICE authority 即可。
                    List<SimpleGrantedAuthority> authorities = new ArrayList<>();
                    String principal;
                    if (info.device) {
                        principal = "device:" + info.deviceId;
                        authorities.add(new SimpleGrantedAuthority("ROLE_DEVICE"));
                    } else {
                        principal = info.username;
                        authorities.add(new SimpleGrantedAuthority("ROLE_" + info.role));
                        RolePermissions.of(info.role)
                                .forEach(p -> authorities.add(new SimpleGrantedAuthority(p)));
                    }
                    SecurityContextHolder.getContext().setAuthentication(
                            new UsernamePasswordAuthenticationToken(principal, null, authorities));
                } catch (JwtException | IllegalArgumentException e) {
                    // token 无效：401 + 可读 body（PretechDM 踩坑：403 空 body 前端不跳登录）
                    resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    resp.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    resp.setCharacterEncoding("UTF-8");
                    resp.getWriter().write(objectMapper.writeValueAsString(Result.error(ResultCode.TOKEN_INVALID)));
                    return;
                }
            }
            chain.doFilter(req, resp);
        } finally {
            TenantContext.clear();
            TraceContext.clear();
            SecurityContextHolder.clearContext();
        }
    }

    /** 仅设备端 /devices/ 前缀使用 deviceKey；/admin/devices/... 属管理端。 */
    private static boolean isDeviceApi(HttpServletRequest req) {
        return req.getRequestURI().startsWith(req.getContextPath() + DEVICE_API_SUFFIX);
    }
}
