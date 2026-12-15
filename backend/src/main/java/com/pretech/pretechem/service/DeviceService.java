package com.pretech.pretechem.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.pretech.pretechem.common.BusinessException;
import com.pretech.pretechem.common.PageResult;
import com.pretech.pretechem.common.ResultCode;
import com.pretech.pretechem.common.TenantContext;
import com.pretech.pretechem.dto.DeviceVO;
import com.pretech.pretechem.entity.Device;
import com.pretech.pretechem.entity.Tenant;
import com.pretech.pretechem.mapper.DeviceMapper;
import com.pretech.pretechem.mapper.TenantMapper;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 设备查询（M2+）。
 *
 * 铁律（PretechDM 踩坑）：
 * - t_device 在 MybatisPlusConfig.IGNORE_TABLES，拦截器不注入租户条件，
 *   必须在 Service 层 applyTenantScope 手工带 tenant_id。
 * - 客户账号即使传了 tenantId 也忽略，强制用登录态租户，防越权挂靠。
 * - 详情必须 crossTenantCheck，防跨租户读取。
 * - 返回 VO，绝不返回裸 Entity（deviceToken 泄露）。
 */
@Service
public class DeviceService {

    private final DeviceMapper deviceMapper;
    private final TenantMapper tenantMapper;

    public DeviceService(DeviceMapper deviceMapper, TenantMapper tenantMapper) {
        this.deviceMapper = deviceMapper;
        this.tenantMapper = tenantMapper;
    }

    public PageResult<DeviceVO> page(int page, int size, String status, String model,
                                     String keyword, Long requestedTenantId) {
        Page<Device> p = new Page<>(page, size);
        LambdaQueryWrapper<Device> w = new LambdaQueryWrapper<Device>()
                .orderByDesc(Device::getCreatedAt);
        applyTenantScope(w, requestedTenantId);
        if (status != null && !status.isBlank()) w.eq(Device::getStatus, status);
        if (model != null && !model.isBlank()) w.like(Device::getModel, model);
        if (keyword != null && !keyword.isBlank()) {
            w.and(q -> q.like(Device::getSerialNumber, keyword)
                    .or().like(Device::getOwnerPackage, keyword)
                    .or().like(Device::getOwnerClass, keyword));
        }
        Page<Device> result = deviceMapper.selectPage(p, w);
        List<DeviceVO> vos = result.getRecords().stream().map(this::toVO).collect(Collectors.toList());
        fillTenantName(vos);
        return new PageResult<>(vos, result.getTotal(), page, size);
    }

    public DeviceVO detail(Long id) {
        Device d = deviceMapper.selectById(id);
        if (d == null || d.getDeleted() != null && d.getDeleted() == 1) {
            throw new BusinessException(ResultCode.DEVICE_NOT_FOUND);
        }
        crossTenantCheck(d.getTenantId());
        DeviceVO vo = toVO(d);
        fillTenantName(java.util.Collections.singletonList(vo));
        return vo;
    }

    private void applyTenantScope(LambdaQueryWrapper<Device> wrapper, Long requestedTenantId) {
        if (TenantContext.isAdmin()) {
            // 管理员可按 tenantId 筛选；不传则看全部
            if (requestedTenantId != null) wrapper.eq(Device::getTenantId, requestedTenantId);
            return;
        }
        // 客户账号：强制登录态租户，传什么都忽略
        Long tid = TenantContext.tenantId();
        wrapper.eq(Device::getTenantId, tid == null ? -1L : tid);
    }

    private void crossTenantCheck(Long targetTenantId) {
        if (TenantContext.isAdmin()) return;
        Long current = TenantContext.tenantId();
        if (current == null || !current.equals(targetTenantId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "跨租户访问被拒绝");
        }
    }

    private void fillTenantName(List<DeviceVO> vos) {
        if (vos == null || vos.isEmpty()) return;
        Map<Long, String> names = new HashMap<>();
        for (DeviceVO vo : vos) {
            if (vo.getTenantId() == null || names.containsKey(vo.getTenantId())) continue;
            Tenant t = tenantMapper.selectById(vo.getTenantId());
            names.put(vo.getTenantId(), t == null ? "" : t.getName());
        }
        for (DeviceVO vo : vos) vo.setTenantName(names.get(vo.getTenantId()));
    }

    private DeviceVO toVO(Device d) {
        DeviceVO v = new DeviceVO();
        v.setId(d.getId());
        v.setTenantId(d.getTenantId());
        v.setSerialNumber(d.getSerialNumber());
        v.setModel(d.getModel());
        v.setBrand(d.getBrand());
        v.setManufacturer(d.getManufacturer());
        v.setOsVersion(d.getOsVersion());
        v.setSdkInt(d.getSdkInt());
        v.setSecurityPatch(d.getSecurityPatch());
        v.setMdmVersion(d.getMdmVersion());
        v.setDeviceOwner(d.getDeviceOwner());
        v.setOwnerPackage(d.getOwnerPackage());
        v.setOwnerClass(d.getOwnerClass());
        v.setStatus(d.getStatus());
        v.setLastHeartbeatAt(d.getLastHeartbeatAt());
        v.setCreatedAt(d.getCreatedAt());
        return v;
    }
}
