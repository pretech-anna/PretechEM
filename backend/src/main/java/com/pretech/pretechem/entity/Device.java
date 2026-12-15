package com.pretech.pretechem.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("t_device")
public class Device {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String serialNumber;
    private String model;
    private String brand;
    private String manufacturer;
    private String osVersion;
    private Integer sdkInt;
    private String securityPatch;
    private String mdmVersion;
    /** PretechDM 最高危漏洞：裸 Entity 返回泄露 deviceToken。必须 @JsonIgnore。 */
    @JsonIgnore
    private String deviceToken;
    private LocalDateTime tokenExpiresAt;
    private Boolean deviceOwner;
    private String ownerPackage;
    private String ownerClass;
    private String status;
    private LocalDateTime lastHeartbeatAt;
    private Long lastPolicyVersion;
    private String lastCommandId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    @TableLogic
    private Integer deleted;
}
