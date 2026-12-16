package com.pretech.pretechem.controller;

import com.pretech.pretechem.common.PermissionCodes;
import com.pretech.pretechem.common.Result;
import com.pretech.pretechem.common.TenantContext;
import com.pretech.pretechem.dto.BatchTokenVO;
import com.pretech.pretechem.dto.CreateBatchRequest;
import com.pretech.pretechem.service.EnrollmentBatchService;
import com.pretech.pretechem.service.OperationAuditService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin/enrollments")
public class AdminEnrollmentController {

    private final EnrollmentBatchService service;
    private final OperationAuditService audit;

    public AdminEnrollmentController(EnrollmentBatchService service, OperationAuditService audit) {
        this.service = service;
        this.audit = audit;
    }

    @PostMapping
    @PreAuthorize("hasAuthority('" + PermissionCodes.ENROLLMENT_CREATE + "')")
    public Result<BatchTokenVO> create(@Valid @RequestBody CreateBatchRequest req) {
        Long tenantId = TenantContext.isAdmin() && req.getTenantId() != null
                ? req.getTenantId() : TenantContext.tenantId();
        BatchTokenVO vo = service.create(tenantId, TenantContext.get().userId, req);
        audit.record("ENROLLMENT_CREATE", vo.getBatchCode(), "maxActivations=" + vo.getMaxActivations());
        return Result.success(vo);
    }
}
