package com.pretech.pretechem.service;

import com.pretech.pretechem.common.TenantContext;
import com.pretech.pretechem.entity.OperationLog;
import com.pretech.pretechem.mapper.OperationLogMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** 管理操作审计：独立事务写入 t_operation_log，审计失败不阻断业务。 */
@Service
public class OperationAuditService {

    private static final Logger log = LoggerFactory.getLogger(OperationAuditService.class);

    private final OperationLogMapper mapper;

    public OperationAuditService(OperationLogMapper mapper) {
        this.mapper = mapper;
    }

    /** 从当前请求上下文取操作者与租户。 */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(String action, String target, String detail) {
        TenantContext.ContextInfo info = TenantContext.get();
        Long tenantId = info == null ? null : info.tenantId;
        Long actorId = info == null ? null : (info.device ? info.deviceId : info.userId);
        String actorType = info != null && info.device ? "DEVICE" : "ADMIN";
        String ip = info == null ? null : info.ip;
        write(actorType, actorId, tenantId, action, target, detail, ip);
    }

    /** 登录时 AuthFilter 尚未建立上下文，由 AuthService 显式传入。 */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordLogin(Long tenantId, Long userId, String username) {
        write("ADMIN", userId, tenantId, "LOGIN", username, null, null);
    }

    private void write(String actorType, Long actorId, Long tenantId, String action,
                       String target, String detail, String ip) {
        try {
            OperationLog o = new OperationLog();
            o.setActorType(actorType);
            o.setActorId(actorId);
            o.setTenantId(tenantId);
            o.setAction(action);
            o.setTarget(target);
            o.setDetail(detail);
            o.setIp(ip);
            mapper.insert(o);
        } catch (RuntimeException e) {
            log.warn("操作审计写入失败: action={}, target={}", action, target, e);
        }
    }
}
