package com.pretech.pretechem.common;

import java.util.UUID;

/** 轻量链路 ID，供响应 traceId 与日志关联。 */
public final class TraceContext {

    private static final ThreadLocal<String> HOLDER = new ThreadLocal<>();

    private TraceContext() {}

    public static void set(String id) {
        if (id == null || id.isBlank()) {
            HOLDER.set(UUID.randomUUID().toString().replace("-", "").substring(0, 16));
        } else {
            HOLDER.set(id);
        }
    }

    public static String currentId() {
        String id = HOLDER.get();
        if (id == null) {
            id = UUID.randomUUID().toString().replace("-", "").substring(0, 16);
            HOLDER.set(id);
        }
        return id;
    }

    public static void clear() {
        HOLDER.remove();
    }
}
