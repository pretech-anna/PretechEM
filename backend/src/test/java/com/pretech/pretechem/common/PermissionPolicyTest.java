package com.pretech.pretechem.common;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RolePermissionsTest {

    @Test
    void customerHasReadOnlyPermissions() {
        var p = RolePermissions.of("CUSTOMER");
        assertTrue(p.contains(PermissionCodes.DEVICE_LIST));
        assertTrue(p.contains(PermissionCodes.DEVICE_VIEW));
        assertTrue(p.contains(PermissionCodes.SN_VIEW));
        assertFalse(p.contains(PermissionCodes.SN_IMPORT));
        assertFalse(p.contains(PermissionCodes.ENROLLMENT_CREATE));
    }

    @Test
    void adminHasAllPermissions() {
        var p = RolePermissions.of("ADMIN");
        assertTrue(p.containsAll(RolePermissions.of("CUSTOMER")));
        assertTrue(p.contains(PermissionCodes.SN_IMPORT));
        assertTrue(p.contains(PermissionCodes.SN_RESET));
        assertTrue(p.contains(PermissionCodes.ENROLLMENT_CREATE));
        assertTrue(RolePermissions.of("SUPER_ADMIN").containsAll(p));
    }

    @Test
    void unknownRoleHasNoPermissions() {
        assertTrue(RolePermissions.of("UNKNOWN").isEmpty());
    }
}

class PasswordPolicyTest {

    @Test
    void acceptsStrongPassword() {
        assertDoesNotThrow(() -> PasswordPolicy.validate("Abcdef12"));
    }

    @Test
    void rejectsShortOrMissingCharacterClasses() {
        assertThrows(BusinessException.class, () -> PasswordPolicy.validate("Ab1"));
        assertThrows(BusinessException.class, () -> PasswordPolicy.validate("abcdef12"));
        assertThrows(BusinessException.class, () -> PasswordPolicy.validate("ABCDEF12"));
        assertThrows(BusinessException.class, () -> PasswordPolicy.validate("Abcdefgh"));
    }
}
