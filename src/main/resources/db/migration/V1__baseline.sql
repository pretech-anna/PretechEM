-- ============================================================
-- PretechEM V1 基线
-- 铁律（源自 PretechDM 踩坑）：
--   1. 本文件是 V1 基线；V2+ 的列/索引一律只写 Flyway 迁移，
--      绝不回写本文件（否则新建库必然 Duplicate column → 容器无限重启）。
--   2. MySQL 8.0 DDL 不进事务；V2+ 加列用 information_schema + PREPARE 幂等写法。
--   3. 新增迁移前先查当前最大版本号，禁止撞车。
-- ============================================================

-- ---------- 租户与客户 ----------
CREATE TABLE t_tenant (
    id           BIGINT NOT NULL AUTO_INCREMENT,
    code         VARCHAR(64)  NOT NULL COMMENT '租户码，QR 中 tenantCode 用此值',
    name         VARCHAR(128) NOT NULL,
    status       VARCHAR(16)  NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE/DISABLED',
    contact      VARCHAR(128) DEFAULT NULL,
    expire_at    DATETIME     DEFAULT NULL,
    remark       VARCHAR(255) DEFAULT NULL,
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted      TINYINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_tenant_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='租户（客户）';

-- ---------- RBAC 三级角色 ----------
CREATE TABLE t_role (
    id          BIGINT NOT NULL AUTO_INCREMENT,
    tenant_id   BIGINT DEFAULT NULL COMMENT 'NULL=平台内置角色',
    code        VARCHAR(64) NOT NULL COMMENT 'SUPER_ADMIN/ADMIN/CUSTOMER',
    name        VARCHAR(64) NOT NULL,
    remark      VARCHAR(255) DEFAULT NULL,
    created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted     TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_role_tenant_code (tenant_id, code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色';

CREATE TABLE t_permission (
    id          BIGINT NOT NULL AUTO_INCREMENT,
    code        VARCHAR(96) NOT NULL COMMENT '如 device:list, sn:import',
    name        VARCHAR(64) NOT NULL,
    description VARCHAR(255) DEFAULT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_permission_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='权限点';

CREATE TABLE t_role_permission (
    id           BIGINT NOT NULL AUTO_INCREMENT,
    role_id      BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_role_permission (role_id, permission_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色-权限';

CREATE TABLE t_user (
    id              BIGINT NOT NULL AUTO_INCREMENT,
    tenant_id       BIGINT NOT NULL COMMENT '客户账号归属租户；管理员归属平台租户',
    username        VARCHAR(64) NOT NULL,
    password_hash   VARCHAR(255) NOT NULL,
    role_code       VARCHAR(64) NOT NULL COMMENT 'SUPER_ADMIN/ADMIN/CUSTOMER',
    display_name    VARCHAR(64) DEFAULT NULL,
    status          VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    first_login     TINYINT NOT NULL DEFAULT 1 COMMENT '首次登录强制改密',
    password_expire_at DATETIME DEFAULT NULL,
    failed_attempts INT NOT NULL DEFAULT 0,
    locked_until    DATETIME DEFAULT NULL,
    last_login_at   DATETIME DEFAULT NULL,
    created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted         TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_username (username),
    KEY idx_user_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='账号';

-- ---------- SN 白名单（设备级准入） ----------
CREATE TABLE t_sn_whitelist (
    id             BIGINT NOT NULL AUTO_INCREMENT,
    tenant_id      BIGINT NOT NULL,
    sn             VARCHAR(128) NOT NULL,
    model          VARCHAR(128) DEFAULT NULL COMMENT '为空=不校验型号；注册强校验、心跳宽松',
    status         VARCHAR(16) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/ACTIVATED',
    device_id      BIGINT DEFAULT NULL,
    activated_at   DATETIME DEFAULT NULL,
    owner_pkg      VARCHAR(255) DEFAULT NULL,
    owner_cls      VARCHAR(255) DEFAULT NULL COMMENT '点分隔全限定类名',
    remark         VARCHAR(255) DEFAULT NULL,
    created_at     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted        TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_tenant_sn (tenant_id, sn),
    KEY idx_sn (sn) COMMENT '跨租户按 SN 查归属，必须有索引（PretechDM V22 教训）'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='SN 白名单';

-- ---------- 批次注册凭证 ----------
CREATE TABLE t_enrollment_batch (
    id               BIGINT NOT NULL AUTO_INCREMENT,
    tenant_id        BIGINT NOT NULL,
    batch_code       VARCHAR(64) NOT NULL,
    token_hash       VARCHAR(128) NOT NULL COMMENT 'SHA-256(token)，明文只在创建时返回一次',
    model            VARCHAR(128) DEFAULT NULL COMMENT '绑定型号；为空=不限型号',
    max_activations  INT NOT NULL COMMENT 'ceil(batchSize × 1.05)',
    activated_count  INT NOT NULL DEFAULT 0,
    expires_at       DATETIME NOT NULL,
    status           VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE/DISABLED/EXHAUSTED',
    created_by       BIGINT DEFAULT NULL,
    created_at       DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted          TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_batch_code (batch_code),
    UNIQUE KEY uk_batch_token_hash (token_hash),
    KEY idx_batch_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='批次注册凭证';

-- ---------- 设备台账 ----------
CREATE TABLE t_device (
    id                  BIGINT NOT NULL AUTO_INCREMENT,
    tenant_id           BIGINT NOT NULL,
    serial_number       VARCHAR(128) NOT NULL COMMENT 'SN',
    model               VARCHAR(128) DEFAULT NULL,
    brand               VARCHAR(128) DEFAULT NULL,
    manufacturer        VARCHAR(128) DEFAULT NULL,
    os_version          VARCHAR(64) DEFAULT NULL,
    sdk_int             INT DEFAULT NULL,
    security_patch      VARCHAR(64) DEFAULT NULL,
    mdm_version         VARCHAR(64) DEFAULT NULL,
    device_token        VARCHAR(512) DEFAULT NULL COMMENT '当前有效 token；对外接口禁止返回裸 Entity',
    token_expires_at    DATETIME DEFAULT NULL,
    device_owner        TINYINT NOT NULL DEFAULT 0,
    owner_package       VARCHAR(255) DEFAULT NULL,
    owner_class         VARCHAR(255) DEFAULT NULL,
    status              VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE/UNMANAGED/DEREGISTERED',
    last_heartbeat_at   DATETIME DEFAULT NULL,
    last_policy_version BIGINT NOT NULL DEFAULT 0,
    last_command_id     VARCHAR(96) DEFAULT NULL,
    created_at          DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted             TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uq_tenant_serial (tenant_id, serial_number),
    KEY idx_device_token (device_token(64))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备台账';

-- ---------- 注册尝试审计（被拒设备也要可见） ----------
CREATE TABLE t_register_attempt (
    id           BIGINT NOT NULL AUTO_INCREMENT,
    tenant_code  VARCHAR(64) DEFAULT NULL,
    sn           VARCHAR(128) DEFAULT NULL,
    model        VARCHAR(128) DEFAULT NULL,
    ip           VARCHAR(64) DEFAULT NULL,
    result       VARCHAR(16) NOT NULL COMMENT 'SUCCESS/REJECTED',
    error_code   INT DEFAULT NULL,
    detail       VARCHAR(512) DEFAULT NULL,
    created_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_attempt_sn (sn),
    KEY idx_attempt_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='注册尝试审计（含被拒）';

-- ---------- 操作审计 ----------
CREATE TABLE t_operation_log (
    id          BIGINT NOT NULL AUTO_INCREMENT,
    tenant_id   BIGINT DEFAULT NULL,
    actor_type  VARCHAR(16) NOT NULL COMMENT 'ADMIN/DEVICE',
    actor_id    BIGINT DEFAULT NULL,
    action      VARCHAR(64) NOT NULL,
    target      VARCHAR(128) DEFAULT NULL,
    detail      VARCHAR(1024) DEFAULT NULL,
    ip          VARCHAR(64) DEFAULT NULL,
    created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_op_tenant_time (tenant_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作审计';
