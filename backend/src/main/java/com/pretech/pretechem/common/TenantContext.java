package com.pretech.pretechem.common;

/** 当前请求上下文（ThreadLocal）。设备端请求 device=true，由 service 层手工控制租户。 */
public final class TenantContext {

    private static final ThreadLocal<ContextInfo> HOLDER = new ThreadLocal<>();

    private TenantContext() {}

    public static void set(ContextInfo info) { HOLDER.set(info); }
    public static ContextInfo get() { return HOLDER.get(); }
    public static void clear() { HOLDER.remove(); }

    public static Long tenantId() {
        ContextInfo i = get();
        return i == null ? null : i.tenantId;
    }

    public static String role() {
        ContextInfo i = get();
        return i == null ? null : i.role;
    }

    public static boolean isAdmin() {
        String r = role();
        return "SUPER_ADMIN".equals(r) || "ADMIN".equals(r);
    }

    public static boolean isDevice() {
        ContextInfo i = get();
        return i != null && i.device;
    }

    public static Long deviceId() {
        ContextInfo i = get();
        return i == null ? null : i.deviceId;
    }

    public static final class ContextInfo {
        public Long tenantId;
        public Long userId;
        public String username;
        public String role;
        public boolean device;
        public Long deviceId;
        public String ip;

        public static ContextInfo admin(Long tenantId, Long userId, String username, String role) {
            ContextInfo c = new ContextInfo();
            c.tenantId = tenantId;
            c.userId = userId;
            c.username = username;
            c.role = role;
            return c;
        }

        public static ContextInfo device(Long tenantId, Long deviceId) {
            ContextInfo c = new ContextInfo();
            c.tenantId = tenantId;
            c.deviceId = deviceId;
            c.device = true;
            return c;
        }
    }
}
