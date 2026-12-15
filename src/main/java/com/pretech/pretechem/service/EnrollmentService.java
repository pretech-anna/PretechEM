package com.pretech.pretechem.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.pretech.pretechem.common.BusinessException;
import com.pretech.pretechem.common.ResultCode;
import com.pretech.pretechem.common.TenantContext;
import com.pretech.pretechem.dto.EnrollRequest;
import com.pretech.pretechem.dto.EnrollResponse;
import com.pretech.pretechem.entity.Device;
import com.pretech.pretechem.entity.EnrollmentBatch;
import com.pretech.pretechem.entity.SnWhitelist;
import com.pretech.pretechem.entity.Tenant;
import com.pretech.pretechem.mapper.DeviceMapper;
import com.pretech.pretechem.mapper.EnrollmentBatchMapper;
import com.pretech.pretechem.mapper.SnWhitelistMapper;
import com.pretech.pretechem.mapper.TenantMapper;
import com.pretech.pretechem.security.JwtService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.List;

/**
 * 设备注册：三层校验 + SN 一次性准入 + 并发幂等。
 *
 * 三层校验（缺一不可）：
 *   ① batchToken 有效（hash 命中、归属租户、型号匹配、未过期、激活数未超限）
 *   ② SN 白名单命中且归属该租户、状态 PENDING
 *   ③ batch.tenantId == sn.tenantId == 请求 tenantCode
 */
@Service
public class EnrollmentService {

    private static final Logger log = LoggerFactory.getLogger(EnrollmentService.class);

    private final EnrollmentBatchMapper batchMapper;
    private final SnWhitelistMapper snMapper;
    private final DeviceMapper deviceMapper;
    private final TenantMapper tenantMapper;
    private final JwtService jwt;
    private final RegistrationAuditService audit;
    private final String defaultHeartbeatSec;

    public EnrollmentService(EnrollmentBatchMapper batchMapper,
                             SnWhitelistMapper snMapper,
                             DeviceMapper deviceMapper,
                             TenantMapper tenantMapper,
                             JwtService jwt,
                             RegistrationAuditService audit,
                             @Value("${emm.heartbeat.interval-seconds:300}") String defaultHeartbeatSec) {
        this.batchMapper = batchMapper;
        this.snMapper = snMapper;
        this.deviceMapper = deviceMapper;
        this.tenantMapper = tenantMapper;
        this.jwt = jwt;
        this.audit = audit;
        this.defaultHeartbeatSec = defaultHeartbeatSec;
    }

    @Transactional(rollbackFor = Exception.class)
    public EnrollResponse enroll(EnrollRequest req, String ip) {
        try {
            EnrollResponse resp = doEnroll(req, ip);
            audit.record(req.getTenantCode(), req.getSn(), req.getModel(), ip, true, ResultCode.SUCCESS, "ok");
            return resp;
        } catch (BusinessException e) {
            audit.record(req.getTenantCode(), req.getSn(), req.getModel(), ip, false, e.getResultCode(), e.getMessage());
            throw e;
        }
    }

    private EnrollResponse doEnroll(EnrollRequest req, String ip) {
        // ---- 校验①：租户码 ----
        Tenant tenant = tenantMapper.selectOne(new LambdaQueryWrapper<Tenant>()
                .eq(Tenant::getCode, req.getTenantCode())
                .eq(Tenant::getStatus, "ACTIVE"));
        if (tenant == null || tenant.getId() == null) {
            throw new BusinessException(ResultCode.FORBIDDEN, "客户不存在或已停用");
        }
        Long tenantId = tenant.getId();

        // ---- 校验②：批次 token ----
        EnrollmentBatch batch = batchMapper.selectByTokenHash(sha256(req.getEnrollmentToken()));
        if (batch == null || !"ACTIVE".equals(batch.getStatus())) {
            throw new BusinessException(ResultCode.ENROLLMENT_INVALID);
        }
        if (batch.getExpiresAt() == null || batch.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BusinessException(ResultCode.ENROLLMENT_INVALID, "批次凭证已过期");
        }
        if (batch.getActivatedCount() != null && batch.getActivatedCount() >= batch.getMaxActivations()) {
            throw new BusinessException(ResultCode.ENROLLMENT_INVALID, "批次激活数已达上限");
        }
        // 型号强校验：batch.model 为空=不限
        if (batch.getModel() != null && !batch.getModel().isBlank()
                && req.getModel() != null && !req.getModel().isBlank()
                && !batch.getModel().equalsIgnoreCase(req.getModel())) {
            throw new BusinessException(ResultCode.DEVICE_MODEL_MISMATCH);
        }

        // ---- 校验③：SN 白名单归属 + 状态 ----
        SnWhitelist sn = snMapper.selectByTenantSnRaw(tenantId, req.getSn());
        if (sn == null || !"PENDING".equals(sn.getStatus())) {
            // 跨租户歧义检测：SN 被导入到多个客户
            List<SnWhitelist> cross = snMapper.selectBySnAcrossTenants(req.getSn());
            if (cross.size() > 1) {
                throw new BusinessException(ResultCode.SN_MULTI_TENANT);
            }
            throw new BusinessException(ResultCode.SN_NOT_WHITELISTED);
        }
        // 白名单型号校验（为空=不校验）
        if (sn.getModel() != null && !sn.getModel().isBlank()
                && req.getModel() != null && !req.getModel().isBlank()
                && !sn.getModel().equalsIgnoreCase(req.getModel())) {
            throw new BusinessException(ResultCode.DEVICE_MODEL_MISMATCH);
        }
        // 三层一致：batch.tenantId == sn.tenantId == 请求解析出的 tenantId
        if (!tenantId.equals(batch.getTenantId()) || !tenantId.equals(sn.getTenantId())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "跨租户注册被拒绝");
        }

        // ---- 建档/复用（并发幂等） ----
        Device device = deviceMapper.selectByTenantSnRaw(tenantId, req.getSn());
        boolean created = false;
        if (device == null) {
            device = new Device();
            copyDeviceInfo(device, req, tenantId);
            device.setStatus("ACTIVE");
            device.setDeviceOwner(Boolean.TRUE.equals(req.getDeviceOwner()));
            device.setLastPolicyVersion(0L);
            try {
                deviceMapper.insert(device);
                created = true;
            } catch (DuplicateKeyException e) {
                // PretechDM 踩坑：并发重复注册撞唯一键 → 回退查已存在行
                device = deviceMapper.selectByTenantSnRaw(tenantId, req.getSn());
                if (device == null) throw e;
                log.info("concurrent enroll, reuse existing deviceId={}", device.getId());
            }
        }

        // 更新设备信息（清空字段用 set(null)，不用 updateById——PretechDM 踩坑）
        deviceMapper.update(null, new LambdaUpdateWrapper<Device>()
                .eq(Device::getId, device.getId())
                .set(Device::getModel, req.getModel())
                .set(Device::getBrand, req.getBrand())
                .set(Device::getManufacturer, req.getManufacturer())
                .set(Device::getOsVersion, req.getOsVersion())
                .set(Device::getSdkInt, req.getSdkInt())
                .set(Device::getSecurityPatch, req.getSecurityPatch())
                .set(Device::getMdmVersion, req.getMdmVersion())
                .set(Device::getOwnerPackage, req.getOwnerPackage())
                .set(Device::getOwnerClass, req.getOwnerClass())
                .set(Device::getDeviceOwner, Boolean.TRUE.equals(req.getDeviceOwner()))
                .set(Device::getStatus, "ACTIVE")
                .set(Device::getLastHeartbeatAt, LocalDateTime.now()));

        // SN 状态 PENDING → ACTIVATED（原生，避免软删/逻辑更新陷阱）
        int changed = snMapper.update(null, new LambdaUpdateWrapper<SnWhitelist>()
                .eq(SnWhitelist::getId, sn.getId())
                .eq(SnWhitelist::getStatus, "PENDING")
                .set(SnWhitelist::getStatus, "ACTIVATED")
                .set(SnWhitelist::getDeviceId, device.getId())
                .set(SnWhitelist::getActivatedAt, LocalDateTime.now()));
        if (changed == 0) {
            throw new BusinessException(ResultCode.CONFLICT_RETRY, "设备已被其他请求激活，请重试");
        }

        // 批次激活数 +1（乐观更新；超限则回滚）
        int bumped = batchMapper.update(null, new LambdaUpdateWrapper<EnrollmentBatch>()
                .eq(EnrollmentBatch::getId, batch.getId())
                .lt(EnrollmentBatch::getActivatedCount, batch.getMaxActivations())
                .setSql("activated_count = activated_count + 1"));
        if (bumped == 0) {
            throw new BusinessException(ResultCode.ENROLLMENT_INVALID, "批次激活数已达上限");
        }

        // 签发设备 token（每次注册都签新 token，旧的立即失效）
        String token = jwt.issueDevice(tenantId, device.getId());
        String refresh = jwt.issueDevice(tenantId, device.getId()); // M1 简化：refresh 同机制，后续独立
        deviceMapper.update(null, new LambdaUpdateWrapper<Device>()
                .eq(Device::getId, device.getId())
                .set(Device::getDeviceToken, token)
                .set(Device::getTokenExpiresAt, LocalDateTime.now().plusDays(90)));

        long expiresIn = 90L * 24 * 3600;
        log.info("enroll success deviceId={} tenantId={} sn={} created={}", device.getId(), tenantId, req.getSn(), created);
        return new EnrollResponse(device.getId(), tenantId, token, refresh, expiresIn,
                Long.parseLong(defaultHeartbeatSec), 0L);
    }

    private void copyDeviceInfo(Device d, EnrollRequest req, Long tenantId) {
        d.setTenantId(tenantId);
        d.setSerialNumber(req.getSn());
        d.setModel(req.getModel());
        d.setBrand(req.getBrand());
        d.setManufacturer(req.getManufacturer());
        d.setOsVersion(req.getOsVersion());
        d.setSdkInt(req.getSdkInt());
        d.setSecurityPatch(req.getSecurityPatch());
        d.setMdmVersion(req.getMdmVersion());
    }

    private static String sha256(String s) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
