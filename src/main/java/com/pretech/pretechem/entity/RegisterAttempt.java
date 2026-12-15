package com.pretech.pretechem.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("t_register_attempt")
public class RegisterAttempt {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String tenantCode;
    private String sn;
    private String model;
    private String ip;
    private String result;      // SUCCESS / REJECTED
    private Integer errorCode;
    private String detail;
    private LocalDateTime createdAt;
}
