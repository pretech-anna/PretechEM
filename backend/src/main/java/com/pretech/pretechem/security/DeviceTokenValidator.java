package com.pretech.pretechem.security;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pretech.pretechem.entity.Device;
import com.pretech.pretechem.mapper.DeviceMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 设备 token 撤销校验：JWT 签名有效不代表仍是当前有效 token。
 * t_device 在 MybatisPlusConfig.IGNORE_TABLES 中，必须手工带 tenant_id。
 */
@Service
public class DeviceTokenValidator {

    private final DeviceMapper deviceMapper;

    public DeviceTokenValidator(DeviceMapper deviceMapper) {
        this.deviceMapper = deviceMapper;
    }

    public boolean isValid(Long tenantId, Long deviceId, String token) {
        if (tenantId == null || deviceId == null || token == null) return false;
        Device d = deviceMapper.selectOne(new LambdaQueryWrapper<Device>()
                .eq(Device::getId, deviceId)
                .eq(Device::getTenantId, tenantId)
                .last("LIMIT 1"));
        if (d == null || !token.equals(d.getDeviceToken())) return false;
        LocalDateTime expires = d.getTokenExpiresAt();
        return expires == null || expires.isAfter(LocalDateTime.now());
    }
}
