package com.pretech.pretechem.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CreateBatchRequest {

    /** 客户账号传了也忽略，服务端强制用登录态租户。 */
    private Long tenantId;

    @NotBlank(message = "model 不能为空")
    private String model;

    @Min(value = 1, message = "batchSize 至少为 1")
    private int batchSize;

    /** 小时；不传用配置默认 */
    private Integer ttlHours;
}
