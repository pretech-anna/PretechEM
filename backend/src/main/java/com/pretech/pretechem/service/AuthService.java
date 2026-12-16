package com.pretech.pretechem.service;

import com.pretech.pretechem.common.BusinessException;
import com.pretech.pretechem.common.PasswordPolicy;
import com.pretech.pretechem.common.ResultCode;
import com.pretech.pretechem.entity.Tenant;
import com.pretech.pretechem.entity.User;
import com.pretech.pretechem.mapper.TenantMapper;
import com.pretech.pretechem.mapper.UserMapper;
import com.pretech.pretechem.security.JwtService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/** 管理端登录：统一密码策略、锁定、首次登录标记。 */
@Service
public class AuthService {

    private final UserMapper userMapper;
    private final TenantMapper tenantMapper;
    private final JwtService jwt;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final OperationAuditService audit;

    public AuthService(UserMapper userMapper, TenantMapper tenantMapper, JwtService jwt,
                       OperationAuditService audit) {
        this.userMapper = userMapper;
        this.tenantMapper = tenantMapper;
        this.jwt = jwt;
        this.audit = audit;
    }

    public String login(String username, String password) {
        User user = userMapper.selectByUsername(username);
        if (user == null || !"ACTIVE".equals(user.getStatus())) {
            throw new BusinessException(ResultCode.TOKEN_INVALID, "账号或密码错误");
        }
        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(LocalDateTime.now())) {
            throw new BusinessException(ResultCode.TOKEN_INVALID, "账号已锁定，请稍后再试");
        }
        if (!encoder.matches(password, user.getPasswordHash())) {
            int failed = (user.getFailedAttempts() == null ? 0 : user.getFailedAttempts()) + 1;
            user.setFailedAttempts(failed);
            if (failed >= 5) user.setLockedUntil(LocalDateTime.now().plusMinutes(30));
            userMapper.updateById(user);
            throw new BusinessException(ResultCode.TOKEN_INVALID, "账号或密码错误");
        }
        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        user.setLastLoginAt(LocalDateTime.now());
        userMapper.updateById(user);

        Tenant tenant = tenantMapper.selectById(user.getTenantId());
        if (tenant == null || !"ACTIVE".equals(tenant.getStatus())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "所属客户已停用");
        }
        audit.recordLogin(user.getTenantId(), user.getId(), user.getUsername());
        return jwt.issueAdmin(user.getTenantId(), user.getId(), user.getUsername(),
                user.getRoleCode(), user.getFirstLogin());
    }

    /** M1 仅提供改密能力；前端按 first_login 强制跳转。 */
    public void changePassword(Long userId, String oldPwd, String newPwd) {
        User user = userMapper.selectById(userId);
        if (user == null) throw new BusinessException(ResultCode.DEVICE_NOT_FOUND, "账号不存在");
        if (!encoder.matches(oldPwd, user.getPasswordHash())) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "原密码错误");
        }
        PasswordPolicy.validate(newPwd);
        user.setPasswordHash(encoder.encode(newPwd));
        user.setFirstLogin(0);
        userMapper.updateById(user);
    }
}
