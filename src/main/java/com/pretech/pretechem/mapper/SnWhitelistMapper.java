package com.pretech.pretechem.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.pretech.pretechem.entity.SnWhitelist;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface SnWhitelistMapper extends BaseMapper<SnWhitelist> {

    /**
     * 忽略逻辑删除按 tenant+sn 原生查。
     * PretechDM 踩坑：MP 逻辑删除过滤掉 deleted=1，导入前查不到软删行 → insert 撞唯一键。
     */
    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT * FROM t_sn_whitelist WHERE tenant_id = #{tenantId} AND sn = #{sn} LIMIT 1")
    SnWhitelist selectByTenantSnRaw(@Param("tenantId") Long tenantId, @Param("sn") String sn);

    /** 跨租户按 SN 查（必须走 idx_sn）。0 行=未登记，1 行=命中，>1 行=歧义。 */
    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT * FROM t_sn_whitelist WHERE sn = #{sn} AND deleted = 0")
    List<SnWhitelist> selectBySnAcrossTenants(@Param("sn") String sn);

    /**
     * 原生 SQL 复活软删行。
     * PretechDM 踩坑：MP 对 @TableLogic 实体的 update 自动追加 deleted=0，
     * 软删行用 LambdaUpdateWrapper 也改不到，必须原生 UPDATE。
     */
    @Update("UPDATE t_sn_whitelist SET deleted = 0, status = 'PENDING', device_id = NULL, " +
            "activated_at = NULL, model = #{model}, owner_pkg = #{ownerPkg}, owner_cls = #{ownerCls}, " +
            "remark = #{remark}, updated_at = NOW() " +
            "WHERE tenant_id = #{tenantId} AND sn = #{sn}")
    int revive(@Param("tenantId") Long tenantId, @Param("sn") String sn,
               @Param("model") String model, @Param("ownerPkg") String ownerPkg,
               @Param("ownerCls") String ownerCls, @Param("remark") String remark);

    /** 返修重置：原生 UPDATE，绕过 MP 逻辑删除过滤。 */
    @Update("UPDATE t_sn_whitelist SET status = 'PENDING', device_id = NULL, activated_at = NULL, " +
            "updated_at = NOW() WHERE tenant_id = #{tenantId} AND sn = #{sn} AND deleted = 0")
    int resetStatus(@Param("tenantId") Long tenantId, @Param("sn") String sn);
}
