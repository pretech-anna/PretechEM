package com.pretech.pretechem.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.pretech.pretechem.common.PageResult;
import com.pretech.pretechem.common.PermissionCodes;
import com.pretech.pretechem.common.Result;
import com.pretech.pretechem.common.TenantContext;
import com.pretech.pretechem.dto.SnImportRequest;
import com.pretech.pretechem.dto.SnImportResult;
import com.pretech.pretechem.entity.SnWhitelist;
import com.pretech.pretechem.mapper.SnWhitelistMapper;
import com.pretech.pretechem.service.OperationAuditService;
import com.pretech.pretechem.service.SnWhitelistService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/** SN 白名单管理。租户解析铁律：客户账号传入的 tenantId 一律忽略（PretechDM 越权坑）。 */
@RestController
@RequestMapping("/admin/sn-whitelist")
public class AdminSnWhitelistController {

    private final SnWhitelistService service;
    private final SnWhitelistMapper mapper;
    private final OperationAuditService audit;

    public AdminSnWhitelistController(SnWhitelistService service, SnWhitelistMapper mapper,
                                      OperationAuditService audit) {
        this.service = service;
        this.mapper = mapper;
        this.audit = audit;
    }

    @PostMapping("/import")
    @PreAuthorize("hasAuthority('" + PermissionCodes.SN_IMPORT + "')")
    public Result<SnImportResult> importSns(@Valid @RequestBody SnImportRequest req) {
        SnImportResult result = service.importSns(req, resolveTenantId(req.getTenantId()));
        audit.record("SN_IMPORT", null, "imported=" + result.getImported()
                + ",revived=" + result.getRevived() + ",skipped=" + result.getSkipped());
        return Result.success(result);
    }

    @GetMapping
    @PreAuthorize("hasAuthority('" + PermissionCodes.SN_VIEW + "')")
    public Result<PageResult<SnWhitelist>> list(@RequestParam(defaultValue = "1") int page,
                                                @RequestParam(defaultValue = "20") int size,
                                                @RequestParam(required = false) Long tenantId,
                                                @RequestParam(required = false) String status) {
        Long tid = resolveTenantId(tenantId);
        LambdaQueryWrapper<SnWhitelist> w = new LambdaQueryWrapper<>();
        if (tid != null) w.eq(SnWhitelist::getTenantId, tid);
        if (status != null && !status.isBlank()) w.eq(SnWhitelist::getStatus, status);
        w.orderByDesc(SnWhitelist::getCreatedAt);
        Page<SnWhitelist> p = mapper.selectPage(new Page<>(page, size), w);
        return Result.success(new PageResult<>(p.getRecords(), p.getTotal(), page, size));
    }

    @PostMapping("/{sn}/reset")
    @PreAuthorize("hasAuthority('" + PermissionCodes.SN_RESET + "')")
    public Result<Void> reset(@PathVariable("sn") String sn,
                              @RequestParam(required = false) Long tenantId) {
        Long tid = resolveTenantId(tenantId);
        service.resetSn(tid, sn);
        audit.record("SN_RESET", sn, null);
        return Result.success();
    }

    /**
     * 平台角色可用显式 tenantId；客户账号强制用登录态租户，传什么都不信。
     * 严禁二次覆盖已解析结果（PretechDM 踩坑：setTenantId 被原始入参覆盖导致 500 + 越权）。
     */
    private Long resolveTenantId(Long requested) {
        if (TenantContext.isAdmin()) {
            return requested != null ? requested : TenantContext.tenantId();
        }
        return TenantContext.tenantId();
    }
}
