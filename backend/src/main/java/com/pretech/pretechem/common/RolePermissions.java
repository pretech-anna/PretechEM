package com.pretech.pretechem.common;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 角色 → 权限静态映射（M1/M2 简化版）。
 * 客户看自己设备（list/view），管理员看全部 + SN/凭证管理。
 * 后续需要细粒度 RBAC 时改为查 t_role_permission 表。
 */
public final class RolePermissions {

    private RolePermissions() {}

    private static final Set<String> CUSTOMER = Collections.unmodifiableSet(new LinkedHashSet<>(Arrays.asList(
            PermissionCodes.DEVICE_LIST, PermissionCodes.DEVICE_VIEW, PermissionCodes.SN_VIEW)));

    private static final Set<String> ADMIN = Collections.unmodifiableSet(new LinkedHashSet<>(Arrays.asList(
            PermissionCodes.DEVICE_LIST, PermissionCodes.DEVICE_VIEW,
            PermissionCodes.SN_VIEW, PermissionCodes.SN_IMPORT, PermissionCodes.SN_RESET,
            PermissionCodes.ENROLLMENT_CREATE)));

    public static Set<String> of(String role) {
        if ("CUSTOMER".equals(role)) return CUSTOMER;
        if ("SUPER_ADMIN".equals(role) || "ADMIN".equals(role)) return ADMIN;
        return Collections.emptySet();
    }
}
