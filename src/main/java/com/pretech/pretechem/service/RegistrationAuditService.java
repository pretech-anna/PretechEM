package com.pretech.pretechem.service;

import com.pretech.pretechem.common.ResultCode;
import com.pretech.pretechem.entity.RegisterAttempt;
import com.pretech.pretechem.mapper.RegisterAttemptMapper;
import org.springframework.stereotype.Service;

/** 注册尝试审计：被拒设备也落库（PretechDM 踩坑：只记日志 → 管理员完全看不见敲门设备）。 */
@Service
public class RegistrationAuditService {

    private final RegisterAttemptMapper mapper;

    public RegistrationAuditService(RegisterAttemptMapper mapper) {
        this.mapper = mapper;
    }

    public void record(String tenantCode, String sn, String model, String ip,
                       boolean success, ResultCode code, String detail) {
        RegisterAttempt a = new RegisterAttempt();
        a.setTenantCode(tenantCode);
        a.setSn(sn);
        a.setModel(model);
        a.setIp(ip);
        a.setResult(success ? "SUCCESS" : "REJECTED");
        a.setErrorCode(code == null ? 0 : code.getCode());
        a.setDetail(detail);
        mapper.insert(a);
    }
}
