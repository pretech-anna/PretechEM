package com.pretech.pretechem.service;

import com.pretech.pretechem.common.BusinessException;
import com.pretech.pretechem.common.ResultCode;
import com.pretech.pretechem.dto.SnImportRequest;
import com.pretech.pretechem.dto.SnImportResult;
import com.pretech.pretechem.entity.SnWhitelist;
import com.pretech.pretechem.mapper.SnWhitelistMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** SN 白名单批量导入 + 软删复活（PretechDM 踩坑：软删行唯一键仍生效，需复活而非重插）。 */
@Service
public class SnWhitelistService {

    private final SnWhitelistMapper mapper;

    public SnWhitelistService(SnWhitelistMapper mapper) {
        this.mapper = mapper;
    }

    @Transactional(rollbackFor = Exception.class)
    public SnImportResult importSns(SnImportRequest req, Long resolvedTenantId) {
        SnImportResult result = new SnImportResult();
        for (SnImportRequest.Item item : req.getItems()) {
            if (item == null || item.getSn() == null || item.getSn().isBlank()) {
                result.setSkipped(result.getSkipped() + 1);
                continue;
            }
            String sn = item.getSn().trim();

            SnWhitelist existing = mapper.selectByTenantSnRaw(resolvedTenantId, sn);
            if (existing != null && existing.getDeleted() != null && existing.getDeleted() == 1) {
                mapper.revive(resolvedTenantId, sn, item.getModel(),
                        item.getOwnerPkg(), item.getOwnerCls(), item.getRemark());
                result.setRevived(result.getRevived() + 1);
                continue;
            }
            if (existing != null) {
                result.setSkipped(result.getSkipped() + 1);
                continue;
            }

            SnWhitelist row = new SnWhitelist();
            row.setTenantId(resolvedTenantId);
            row.setSn(sn);
            row.setModel(blankToNull(item.getModel()));
            row.setStatus("PENDING");
            row.setOwnerPkg(blankToNull(item.getOwnerPkg()));
            row.setOwnerCls(blankToNull(item.getOwnerCls()));
            row.setRemark(blankToNull(item.getRemark()));
            try {
                mapper.insert(row);
                result.setImported(result.getImported() + 1);
            } catch (DuplicateKeyException e) {
                // 并发兜底：再查一次，是软删行则复活
                SnWhitelist raced = mapper.selectByTenantSnRaw(resolvedTenantId, sn);
                if (raced != null && raced.getDeleted() != null && raced.getDeleted() == 1) {
                    mapper.revive(resolvedTenantId, sn, item.getModel(),
                            item.getOwnerPkg(), item.getOwnerCls(), item.getRemark());
                    result.setRevived(result.getRevived() + 1);
                } else {
                    result.getConflicts().add(sn);
                }
            }
        }
        return result;
    }

    /** 返修：把 ACTIVATED 重置为 PENDING，允许重新激活。原生 SQL 绕过 @TableLogic。 */
    @Transactional(rollbackFor = Exception.class)
    public void resetSn(Long tenantId, String sn) {
        int n = mapper.resetStatus(tenantId, sn);
        if (n == 0) throw new BusinessException(ResultCode.DEVICE_NOT_FOUND, "SN 不存在");
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
