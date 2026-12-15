# PretechEM 部署说明

## 目录结构（参考 T:\PretechDM 分层）

```
PretechEM/
├── backend/     Spring Boot 服务端（pom.xml + src/）
├── frontend/    Vue3 + Vite 管理前端
├── deploy/      部署配置（本目录）
│   ├── docker-compose.yml
│   ├── backend.Dockerfile
│   ├── frontend.Dockerfile
│   ├── nginx/      default.conf（反代 /api/emm/v1）+ nginx.conf（连接数调优）
│   ├── mysql/      init.sql（空基线，表结构由 Flyway 管理）
│   └── .env.example
└── docs/         产品规格文档
```

## 快速启动

```bash
cd PretechEM/deploy
cp .env.example .env        # 编辑 .env，替换所有 CHANGE_ME 值
docker compose up -d --build
docker compose logs -f backend
```

- 前端：<http://服务器IP:8090>
- 后端健康检查：<http://127.0.0.1:8081/api/emm/v1/...>
- Nginx 健康检查：<http://服务器IP:8090/nginx-health>

## 密钥生成（必须）

```bash
openssl rand -base64 48   # JWT_SECRET
openssl rand -base64 48   # DEVICE_TOKEN_SECRET（另一个值）
```

SecretGuard 在启动时校验：缺失 / 含 ChangeMe / Base64 解码后 < 32 字节 / 两者相同 → 拒绝启动。

## 关键约束（避坑清单，见 docs/EMM_PRODUCT_DEV_SPEC.md §13.1.1）

1. **表结构只由 Flyway 管理**：`deploy/mysql/init.sql` 不放建表语句，V2+ 列只写 Flyway 迁移（Duplicate column 坑）。
2. **MySQL/Redis 只绑回环**：`MYSQL_BIND` / `REDIS_BIND` 默认 127.0.0.1，公网访问走 SSH 隧道或反代。
3. **日志轮转**：json-file driver max-size × max-file ≈ 140MB/容器上限，防止撑爆磁盘。
4. **前端反代**：`/api/emm/v1/` 保留完整前缀转发到 `backend:8081`，与后端 context-path 一致。
5. **deviceToken 有效期**：默认 90 天；改 `DEVICE_TOKEN_EXPIRE_DAYS` 后需 `docker compose up -d backend` 重建容器（`restart` 不重读 .env）。

## 常用运维

```bash
docker compose ps                    # 容器状态
docker compose logs -f backend       # 后端日志
docker compose up -d backend         # 仅重建后端（重读 .env）
docker compose down                  # 停止（保留数据卷）
docker compose down -v               # 停止并清空数据（危险）
```

## 初始化顺序

1. mysql 容器用 init.sql 空基线建库（字符集由 command 指定）。
2. backend 启动 → Flyway 执行 V1__baseline.sql 建表 → SecretGuard 校验密钥 → 服务就绪。
3. 用管理端创建客户租户 → 批量导入 SN 白名单 → 生成批次 token → 写入 QR → 客户扫码激活。
