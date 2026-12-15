package com.pretech.pretechem.common;

import lombok.Getter;

@Getter
public enum ResultCode {

    SUCCESS(0, "success"),
    PARAM_ERROR(40001, "参数错误"),
    TOKEN_INVALID(40101, "token 无效"),
    TOKEN_EXPIRED(40102, "token 过期"),
    ENROLLMENT_INVALID(40103, "批次凭证无效/过期/激活数超限"),
    FORBIDDEN(40301, "权限或租户不匹配"),
    DEVICE_NOT_FOUND(40401, "设备不存在"),
    SN_NOT_WHITELISTED(40404, "设备未登记，请联系供应商"),
    DEVICE_MODEL_MISMATCH(40405, "设备型号与登记信息不符"),
    SN_MULTI_TENANT(40406, "SN 被登记到多个客户，请联系管理员"),
    VERSION_CONFLICT(40901, "版本冲突"),
    IDEMPOTENT_REPLAY(40902, "重复请求已成功"),
    CONFLICT_RETRY(40903, "并发冲突，请重试"),
    ATTESTATION_FAILED(41201, "设备校验失败"),
    RATE_LIMITED(42901, "请求过于频繁"),
    INTERNAL_ERROR(50001, "服务端内部错误"),
    DEPENDENCY_UNAVAILABLE(50301, "依赖服务不可用");

    private final int code;
    private final String message;

    ResultCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
