package com.pretech.pretechem.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class SnImportRequest {

    /** 平台管理员可指定租户；客户账号传了也忽略，服务端强制改写为登录态租户。 */
    private Long tenantId;

    @Valid
    @NotEmpty(message = "items 不能为空")
    private List<Item> items;

    @Data
    public static class Item {
        private String sn;
        private String model;
        private String ownerPkg;
        private String ownerCls;
        private String remark;
    }
}
