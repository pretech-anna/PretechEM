package com.pretech.pretechem.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.pretech.pretechem.dto.BatchTokenVO;
import com.pretech.pretechem.dto.CreateBatchRequest;
import com.pretech.pretechem.entity.EnrollmentBatch;
import com.pretech.pretechem.entity.Tenant;
import com.pretech.pretechem.mapper.EnrollmentBatchMapper;
import com.pretech.pretechem.mapper.TenantMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;

/** 批次凭证生成：明文 token 只返回一次，库里只存 SHA-256。 */
@Service
public class EnrollmentBatchService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String COMPONENT_NAME =
            "com.pretech.pretechemm/com.pretech.pretechemm.PretechAdminReceiver";

    private final EnrollmentBatchMapper mapper;
    private final TenantMapper tenantMapper;
    private final double overProvisionRatio;
    private final int defaultTtlHours;

    public EnrollmentBatchService(EnrollmentBatchMapper mapper, TenantMapper tenantMapper,
                                  @Value("${emm.enrollment.over-provision-ratio:1.05}") double overProvisionRatio,
                                  @Value("${emm.enrollment.token-ttl-hours:720}") int defaultTtlHours) {
        this.mapper = mapper;
        this.tenantMapper = tenantMapper;
        this.overProvisionRatio = overProvisionRatio;
        this.defaultTtlHours = defaultTtlHours;
    }

    @Transactional(rollbackFor = Exception.class)
    public BatchTokenVO create(Long tenantId, Long createdBy, CreateBatchRequest req) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        int max = (int) Math.ceil(req.getBatchSize() * overProvisionRatio);
        int ttl = req.getTtlHours() == null ? defaultTtlHours : req.getTtlHours();

        EnrollmentBatch batch = new EnrollmentBatch();
        batch.setTenantId(tenantId);
        batch.setBatchCode("BAT-" + System.currentTimeMillis() + "-" + randomSuffix());
        batch.setTokenHash(sha256(token));
        batch.setModel(req.getModel());
        batch.setMaxActivations(max);
        batch.setActivatedCount(0);
        batch.setExpiresAt(LocalDateTime.now().plusHours(ttl));
        batch.setStatus("ACTIVE");
        batch.setCreatedBy(createdBy);
        mapper.insert(batch);

        return new BatchTokenVO(token, batch.getBatchCode(), batch.getExpiresAt(), max,
                provisioningJson(token, tenantId));
    }

    /** 生成 QR provisioning JSON：自动项直接填好，需人工确认的项保留占位符。 */
    private String provisioningJson(String token, Long tenantId) {
        Tenant tenant = tenantMapper.selectById(tenantId);
        String tenantCode = tenant == null ? "" : tenant.getCode();
        ObjectNode root = JSON.createObjectNode();
        root.put("android.app.extra.PROVISIONING_DEVICE_ADMIN_COMPONENT_NAME", COMPONENT_NAME);
        root.put("android.app.extra.PROVISIONING_DEVICE_ADMIN_SIGNATURE_CHECKSUM", "<签名证书 SHA256 base64url>");
        root.put("android.app.extra.PROVISIONING_DEVICE_ADMIN_PACKAGE_DOWNLOAD_LOCATION", "https://<host>/dl/app-release.apk");
        root.put("android.app.extra.PROVISIONING_DEVICE_ADMIN_PACKAGE_CHECKSUM", "<APK SHA256 base64url>");
        root.put("android.app.extra.PROVISIONING_LEAVE_ALL_SYSTEM_APPS_ENABLED", true);
        ObjectNode extras = root.putObject("android.app.extra.PROVISIONING_ADMIN_EXTRAS_BUNDLE");
        extras.put("enrollmentToken", token);
        extras.put("tenantCode", tenantCode);
        try {
            return JSON.writerWithDefaultPrettyPrinter().writeValueAsString(root);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String randomSuffix() {
        byte[] b = new byte[4];
        RANDOM.nextBytes(b);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }

    private static String sha256(String s) {
        try {
            byte[] digest = java.security.MessageDigest.getInstance("SHA-256")
                    .digest(s.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(digest);
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
