package com.pretech.pretechem.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("t_sn_whitelist")
public class SnWhitelist {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String sn;
    private String model;
    private String status;          // PENDING / ACTIVATED
    private Long deviceId;
    private LocalDateTime activatedAt;
    private String ownerPkg;
    private String ownerCls;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    @TableLogic
    private Integer deleted;
}
