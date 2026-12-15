-- ============================================================
-- PretechEM MySQL 初始化（docker-entrypoint-initdb.d）
--
-- ⚠️ 铁律（PretechDM V14 踩坑）：
--   本文件只在全新库初始化时执行一次，只放最小基线。
--   所有表结构由 backend Flyway V1__baseline.sql 管理（V2+ 也只写 Flyway）。
--   绝不在这里重复建表或提前写 V2+ 的列 —— 否则新建库 Flyway 必然
--   Duplicate column → migrate 失败 → 后端容器无限 Restarting。
--
-- 数据库本身由 docker-compose 的 MYSQL_DATABASE 创建（默认 pretechem），
-- 字符集由 mysql 容器 command 的 --character-set-server=utf8mb4 决定。
-- 因此这里无需执行任何 DDL，保留空文件作为占位与说明。
-- ============================================================

SELECT 'PretechEM: schema is managed by Flyway (backend/src/main/resources/db/migration)' AS info;
