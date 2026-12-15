package com.pretech.pretechem.service;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.pretech.pretechem.common.BusinessException;
import com.pretech.pretechem.common.ResultCode;
import com.pretech.pretechem.common.TenantContext;
import com.pretech.pretechem.entity.Device;
import com.pretech.pretechem.mapper.DeviceMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/** 心跳：设备态按 deviceId 手工校验租户（拦截器对设备端忽略）。 */
@Service
public class HeartbeatService {

    private final DeviceMapper deviceMapper;

    public HeartbeatService(DeviceMapper deviceMapper) {
        this.deviceMapper = deviceMapper;
    }

    @Transactional(rollbackFor = Exception.class)
    public void heartbeat(Long deviceId, String ownerPackage, String ownerClass) {
        Long tenantId = TenantContext.tenantId();
        Device device = deviceMapper.selectById(deviceId);
        if (device == null || !device.getTenantId().equals(tenantId)) {
            throw new BusinessException(ResultCode.DEVICE_NOT_FOUND);
        }

        LambdaUpdateWrapper<Device> w = new LambdaUpdateWrapper<Device>()
                .eq(Device::getId, deviceId)
                .set(Device::getLastHeartbeatAt, LocalDateTime.now())
                .set(Device::getStatus, "ACTIVE");
        if (ownerPackage != null && !ownerPackage.isBlank()) w.set(Device::getOwnerPackage, ownerPackage);
        if (ownerClass != null && !ownerClass.isBlank()) w.set(Device::getOwnerClass, ownerClass);
        deviceMapper.update(null, w);
    }
}
