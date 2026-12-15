package com.pretech.pretechem.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.pretech.pretechem.entity.EnrollmentBatch;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface EnrollmentBatchMapper extends BaseMapper<EnrollmentBatch> {

    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT * FROM t_enrollment_batch WHERE token_hash = #{hash} AND deleted = 0 LIMIT 1")
    EnrollmentBatch selectByTokenHash(@Param("hash") String hash);
}
