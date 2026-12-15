package com.pretech.pretechem.service;

import com.pretech.pretechem.dto.BatchTokenVO;
import com.pretech.pretechem.dto.CreateBatchRequest;
import com.pretech.pretechem.entity.EnrollmentBatch;
import com.pretech.pretechem.mapper.EnrollmentBatchMapper;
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

    private final EnrollmentBatchMapper mapper;
    private final double overProvisionRatio;
    private final int defaultTtlHours;

    public EnrollmentBatchService(EnrollmentBatchMapper mapper,
                                  @Value("${emm.enrollment.over-provision-ratio:1.05}") double overProvisionRatio,
                                  @Value("${emm.enrollment.token-ttl-hours:720}") int defaultTtlHours) {
        this.mapper = mapper;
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

        return new BatchTokenVO(token, batch.getBatchCode(), batch.getExpiresAt(), max);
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
