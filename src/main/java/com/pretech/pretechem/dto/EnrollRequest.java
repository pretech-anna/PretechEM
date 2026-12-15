package com.pretech.pretechem.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/** 设备注册请求。字段与 Android 客户端 EmmSyncManager / DeviceInfoCollector 对齐。 */
@Data
public class EnrollRequest {

    @NotBlank(message = "batchToken 不能为空")
    private String enrollmentToken;   // 客户端字段名，语义为批次 token

    @NotBlank(message = "tenantCode 不能为空")
    private String tenantCode;

    @NotBlank(message = "sn 不能为空")
    private String sn;

    private String snSource;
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
    private String signatureChecksum;
    private String imei;
}
