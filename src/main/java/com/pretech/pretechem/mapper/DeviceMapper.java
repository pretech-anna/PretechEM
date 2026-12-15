package com.pretech.pretechem.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.pretech.pretechem.entity.Device;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface DeviceMapper extends BaseMapper<Device> {

    /** 忽略逻辑删除按租户+SN 查，供注册幂等回退使用。 */
    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT * FROM t_device WHERE tenant_id = #{tenantId} AND serial_number = #{sn} LIMIT 1")
    Device selectByTenantSnRaw(@Param("tenantId") Long tenantId, @Param("sn") String sn);
}
