package com.pretech.pretechem.config;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Base64;

/**
 * 启动强校验：密钥缺失立即拒绝启动（fail-fast）。
 * 铁律（PretechDM 踩坑）：凭据不得有默认值写死在配置里、不得进 Git。
 */
@Component
public class SecretGuard {

    @Value("${emm.jwt.secret}")
    private String jwtSecret;

    @Value("${emm.device-token.secret}")
    private String deviceTokenSecret;

    @Value("${spring.datasource.password}")
    private String dbPassword;

    @PostConstruct
    public void check() {
        require(jwtSecret, "JWT_SECRET");
        require(deviceTokenSecret, "DEVICE_TOKEN_SECRET");
        require(dbPassword, "MYSQL_PASSWORD");

        // jjwt HS256 要求密钥解码后 >= 32 字节；43 字符 base64url ≈ 32 字节
        requireDecodedKeyLength(jwtSecret, "JWT_SECRET");
        requireDecodedKeyLength(deviceTokenSecret, "DEVICE_TOKEN_SECRET");

        if (jwtSecret.equals(deviceTokenSecret)) {
            throw new IllegalStateException("JWT_SECRET 与 DEVICE_TOKEN_SECRET 不得相同");
        }
    }

    private void require(String value, String name) {
        if (value == null || value.isBlank() || value.toLowerCase().contains("changeme")) {
            throw new IllegalStateException("缺少必需环境变量 " + name + "，拒绝启动");
        }
    }

    private void requireDecodedKeyLength(String secret, String name) {
        byte[] decoded;
        try {
            decoded = Base64.getDecoder().decode(secret);
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException(name + " 必须是合法 Base64 字符串", e);
        }
        if (decoded.length < 32) {
            throw new IllegalStateException(name + " Base64 解码后必须 >= 32 字节（当前 " + decoded.length + "）");
        }
    }
}
