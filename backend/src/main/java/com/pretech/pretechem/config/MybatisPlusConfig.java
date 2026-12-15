package com.pretech.pretechem.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.handler.TenantLineHandler;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.TenantLineInnerInterceptor;
import com.pretech.pretechem.common.TenantContext;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.LongValue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Arrays;
import java.util.List;

/**
 * MyBatis-Plus：分页 + 多租户隔离。
 *
 * 铁律（PretechDM 踩坑）：
 * - 匿名接口（登录、设备注册）TenantContext 为空 → 不注入 tenant_id，
 *   否则生成 "tenant_id = NULL"（SQL 中永假）导致查不到任何行。
 * - 设备端请求由 service 层手工按 deviceId/tenantId 控制，拦截器忽略。
 * - 平台/全局表列 IGNORE_TABLES，避免跨租户查询被拦截。
 */
@Configuration
public class MybatisPlusConfig {

    private static final List<String> IGNORE_TABLES = Arrays.asList(
            "t_tenant",           // 租户表本身
            "t_role",             // 内置角色 tenant_id 为 NULL
            "t_permission",
            "t_role_permission",
            "t_device",           // 设备注册/心跳在匿名或设备态，service 手工带 tenantId
            "t_register_attempt", // 审计表：被拒注册无 tenantId 也要写入
            "t_operation_log"     // 审计统一手工写入
    );

    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();

        TenantLineInnerInterceptor tenant = new TenantLineInnerInterceptor(new TenantLineHandler() {
            @Override
            public Expression getTenantId() {
                Long tid = TenantContext.tenantId();
                return tid == null ? null : new LongValue(tid);
            }

            @Override
            public boolean ignoreTable(String tableName) {
                if (IGNORE_TABLES.contains(tableName)) return true;
                if (TenantContext.get() == null) return true;  // 匿名
                if (TenantContext.isDevice()) return true;     // 设备端手工控制
                if (TenantContext.isAdmin()) return true;      // 管理员跨租户
                return false;
            }

            @Override
            public String getTenantIdColumn() {
                return "tenant_id";
            }
        });
        interceptor.addInnerInterceptor(tenant);

        PaginationInnerInterceptor page = new PaginationInnerInterceptor(DbType.MYSQL);
        page.setMaxLimit(500L);
        interceptor.addInnerInterceptor(page);

        return interceptor;
    }
}
