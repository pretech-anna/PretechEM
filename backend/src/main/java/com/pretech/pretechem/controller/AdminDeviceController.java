package com.pretech.pretechem.controller;

import com.pretech.pretechem.common.PageResult;
import com.pretech.pretechem.common.PermissionCodes;
import com.pretech.pretechem.common.Result;
import com.pretech.pretechem.dto.DeviceVO;
import com.pretech.pretechem.service.DeviceService;
import com.pretech.pretechem.service.OperationAuditService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/** 设备查询接口（M2+）。客户看本租户，管理员看全部或按 tenantId 筛选。 */
@RestController
@RequestMapping("/admin/devices")
public class AdminDeviceController {

    private final DeviceService deviceService;
    private final OperationAuditService audit;

    public AdminDeviceController(DeviceService deviceService, OperationAuditService audit) {
        this.deviceService = deviceService;
        this.audit = audit;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('" + PermissionCodes.DEVICE_LIST + "')")
    public Result<PageResult<DeviceVO>> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String model,
            @RequestParam(required = false) String keyword,
            /** 仅管理员传值生效；客户账号传了也会被 Service 忽略 */
            @RequestParam(required = false) Long tenantId) {
        return Result.success(deviceService.page(page, size, status, model, keyword, tenantId));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('" + PermissionCodes.DEVICE_VIEW + "')")
    public Result<DeviceVO> detail(@PathVariable("id") Long id) {
        DeviceVO vo = deviceService.detail(id);
        audit.record("DEVICE_VIEW", String.valueOf(id), null);
        return Result.success(vo);
    }
}
