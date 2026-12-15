package com.pretech.pretechem.controller;

import com.pretech.pretechem.common.Result;
import com.pretech.pretechem.common.TenantContext;
import com.pretech.pretechem.dto.ChangePasswordRequest;
import com.pretech.pretechem.dto.LoginRequest;
import com.pretech.pretechem.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public Result<String> login(@Valid @RequestBody LoginRequest req) {
        return Result.success(authService.login(req.getUsername(), req.getPassword()));
    }

    @PostMapping("/password")
    public Result<Void> changePassword(@Valid @RequestBody ChangePasswordRequest req) {
        Long userId = TenantContext.get() == null ? null : TenantContext.get().userId;
        if (userId == null) throw new com.pretech.pretechem.common.BusinessException(
                com.pretech.pretechem.common.ResultCode.TOKEN_INVALID);
        authService.changePassword(userId, req.getOldPassword(), req.getNewPassword());
        return Result.success();
    }
}
