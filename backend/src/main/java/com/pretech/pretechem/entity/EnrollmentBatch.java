package com.pretech.pretechem.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("t_enrollment_batch")
public class EnrollmentBatch {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String batchCode;
    @JsonIgnore
    private String tokenHash;       // 只存哈希，明文不落库、不对返回
    private String model;
    private Integer maxActivations;
    private Integer activatedCount;
    private LocalDateTime expiresAt;
    private String status;          // ACTIVE / DISABLED / EXHAUSTED
    private Long createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    @TableLogic
    private Integer deleted;
}
