package com.pretech.pretechem.service;

import com.pretech.pretechem.common.ResultCode;
import com.pretech.pretechem.entity.RegisterAttempt;
import com.pretech.pretechem.mapper.RegisterAttemptMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** 注册尝试审计：被拒设备也落库（PretechDM 踩坑：只记日志 → 管理员完全看不见敲门设备）。 */
@Service
public class RegistrationAuditService {

    private static final Logger log = LoggerFactory.getLogger(RegistrationAuditService.class);

    private final RegisterAttemptMapper mapper;

    public RegistrationAuditService(RegisterAttemptMapper mapper) {
        this.mapper = mapper;
    }

    /** 独立事务：注册失败时外层事务回滚，被拒审计仍须落库。 */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(String tenantCode, String sn, String model, String ip,
                       boolean success, ResultCode code, String detail) {
        try {
            RegisterAttempt a = new RegisterAttempt();
            a.setTenantCode(tenantCode);
            a.setSn(sn);
            a.setModel(model);
            a.setIp(ip);
            a.setResult(success ? "SUCCESS" : "REJECTED");
            a.setErrorCode(code == null ? 0 : code.getCode());
            a.setDetail(detail);
            mapper.insert(a);
        } catch (RuntimeException e) {
            log.warn("注册审计写入失败: sn={}, result={}", sn, success ? "SUCCESS" : "REJECTED", e);
        }
    }
}
