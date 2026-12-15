package com.pretech.pretechem.common;

/** 统一密码强度校验：所有建号/改密入口必须调用（PretechDM 踩坑：POST /users 绕过导致弱口令）。 */
public final class PasswordPolicy {

    private PasswordPolicy() {}

    public static void validate(String password) {
        if (password == null || password.length() < 8) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "密码长度不能少于 8 位");
        }
        boolean upper = false, lower = false, digit = false;
        for (char c : password.toCharArray()) {
            if (Character.isUpperCase(c)) upper = true;
            else if (Character.isLowerCase(c)) lower = true;
            else if (Character.isDigit(c)) digit = true;
        }
        if (!upper || !lower || !digit) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "密码必须包含大写字母、小写字母和数字");
        }
    }
}
