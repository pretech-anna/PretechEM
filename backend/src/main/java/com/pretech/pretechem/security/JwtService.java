package com.pretech.pretechem.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/** 管理员 JWT 与设备 token 签发/解析。两个密钥独立。 */
@Component
public class JwtService {

    private final SecretKey adminKey;
    private final SecretKey deviceKey;
    private final long accessMinutes;
    private final long deviceExpireDays;

    public JwtService(
            @Value("${emm.jwt.secret}") String adminSecret,
            @Value("${emm.device-token.secret}") String deviceSecret,
            @Value("${emm.jwt.access-expire-minutes}") long accessMinutes,
            @Value("${emm.device-token.expire-days}") long deviceExpireDays) {
        this.adminKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(adminSecret));
        this.deviceKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(deviceSecret));
        this.accessMinutes = accessMinutes;
        this.deviceExpireDays = deviceExpireDays;
    }

    public String issueAdmin(Long tenantId, Long userId, String username, String role,
                             Integer firstLogin) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("typ", "ADMIN");
        claims.put("tid", tenantId);
        claims.put("uid", userId);
        claims.put("usr", username);
        claims.put("rol", role);
        claims.put("flg", firstLogin != null && firstLogin == 1 ? 1 : 0);
        return Jwts.builder()
                .claims(claims)
                .subject(username)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + accessMinutes * 60_000L))
                .signWith(adminKey)
                .compact();
    }

    /**
     * 签发设备 token。
     * 注意（PretechDM 踩坑）：JWT iat 秒级，1 秒内两次注册可能签发相同 token；
     * 这里加毫秒级 jti 保证每次注册 token 唯一，旧 token 立即失效可测。
     */
    public String issueDevice(Long tenantId, Long deviceId) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("typ", "DEVICE");
        claims.put("tid", tenantId);
        claims.put("did", deviceId);
        claims.put("jti", System.nanoTime() + "-" + deviceId);
        return Jwts.builder()
                .claims(claims)
                .subject(String.valueOf(deviceId))
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + deviceExpireDays * 86_400_000L))
                .signWith(deviceKey)
                .compact();
    }

    public Claims parseAdmin(String token) {
        return Jwts.parser().verifyWith(adminKey).build().parseSignedClaims(token).getPayload();
    }

    public Claims parseDevice(String token) {
        return Jwts.parser().verifyWith(deviceKey).build().parseSignedClaims(token).getPayload();
    }
}
