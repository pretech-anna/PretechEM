package com.pretech.pretechem.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** 批次凭证创建响应：明文 token 仅此一次返回。 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BatchTokenVO {
    private String enrollmentToken;
    private String batchCode;
    private LocalDateTime expiresAt;
    private int maxActivations;
    /** 自动生成的 QR provisioning JSON，未填字段保留占位符供前端编辑。 */
    private String provisioningJson;
}
