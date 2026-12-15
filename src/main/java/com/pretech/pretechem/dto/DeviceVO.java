package com.pretech.pretechem.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 设备列表/详情视图对象。
 * 铁律（PretechDM 最高危漏洞）：绝不返回裸 Device Entity，
 * 否则 deviceToken 会随响应泄露。此处只列出可公开字段。
 */
@Data
public class DeviceVO {
    private Long id;
    private Long tenantId;
    private String tenantName;
    private String serialNumber;
    private String model;
    private String brand;
    private String manufacturer;
    private String osVersion;
    private Integer sdkInt;
    private String securityPatch;
    private String mdmVersion;
    private Boolean deviceOwner;
    private String ownerPackage;
    private String ownerClass;
    private String status;
    private LocalDateTime lastHeartbeatAt;
    private LocalDateTime createdAt;
}
