package com.pretech.pretechem.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pretech.pretechem.common.Result;
import com.pretech.pretechem.common.ResultCode;
import com.pretech.pretechem.common.TenantContext;
import com.pretech.pretechem.common.TraceContext;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/** 解析 Bearer JWT / 设备 token，写入 TenantContext。匿名路径直接放行。 */
@Component
public class AuthFilter extends OncePerRequestFilter {

    private static final String DEVICE_PREFIX = "/devices/";

    private final JwtService jwt;
    private final ObjectMapper objectMapper;

    public AuthFilter(JwtService jwt, ObjectMapper objectMapper) {
        this.jwt = jwt;
        this.objectMapper = objectMapper;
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
                    Claims claims = req.getRequestURI().contains(DEVICE_PREFIX)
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
                    info.ip = req.getRemoteAddr();
                    TenantContext.set(info);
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
        }
    }
}
