package com.pretech.pretechem.common;

import lombok.Data;

import java.io.Serializable;

@Data
public class Result<T> implements Serializable {

    private int code;
    private String message;
    private T data;
    private String traceId;
    private boolean retryable;
    private long timestamp = System.currentTimeMillis();

    public static <T> Result<T> success() {
        return success(null);
    }

    public static <T> Result<T> success(T data) {
        Result<T> r = new Result<>();
        r.setCode(ResultCode.SUCCESS.getCode());
        r.setMessage(ResultCode.SUCCESS.getMessage());
        r.setData(data);
        r.setTraceId(TraceContext.currentId());
        return r;
    }

    public static <T> Result<T> error(ResultCode rc) {
        return error(rc, rc.getMessage());
    }

    public static <T> Result<T> error(ResultCode rc, String message) {
        Result<T> r = new Result<>();
        r.setCode(rc.getCode());
        r.setMessage(message);
        r.setRetryable(rc == ResultCode.INTERNAL_ERROR || rc == ResultCode.DEPENDENCY_UNAVAILABLE || rc == ResultCode.RATE_LIMITED);
        r.setTraceId(TraceContext.currentId());
        return r;
    }
}
