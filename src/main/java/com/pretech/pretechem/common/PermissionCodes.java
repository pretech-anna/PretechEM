package com.pretech.pretechem.common;

/** 权限点常量。与 @PreAuthorize("hasAuthority('...')") 配套。 */
public final class PermissionCodes {

    private PermissionCodes() {}

    public static final String DEVICE_LIST = "device:list";
    public static final String DEVICE_VIEW = "device:view";
    public static final String SN_IMPORT = "sn:import";
    public static final String SN_VIEW = "sn:view";
    public static final String SN_RESET = "sn:reset";
    public static final String ENROLLMENT_CREATE = "enrollment:create";
}
