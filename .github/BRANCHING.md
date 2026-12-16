# PretechEM 分支管理与上线流程

`main` 是**唯一上线分支**，任何时候都代表生产可发布状态。所有开发、集成、预发验证都在其他分支完成，只有经过门禁的代码才能进入 `main`。

## 1. 分支角色

| 分支 | 来源 | 合入目标 | 生命周期 | 允许的操作 |
|---|---|---|---|---|
| `main` | `release/*` / `hotfix/*` | —（终点） | 长期 | 仅接受 PR 合并；禁直推；每次合并打 `vX.Y.Z` tag |
| `develop` | `main` | `release/*` | 长期 | 日常集成；接受 `feat/*`、`fix/*`、`hotfix/*` 回灌 |
| `release/vX.Y.Z` | `develop` | `main` + 回灌 `develop` | 短期 | 只做缺陷修复、版本号、配置；**禁止新功能** |
| `feat/<简短描述>` | `develop` | `develop` | 短期 | 单个功能开发，合并后删除 |
| `fix/<简短描述>` | `develop` 或 `release/*` | 对应父分支 | 短期 | 缺陷修复，合并后删除 |
| `hotfix/vX.Y.Z` | `main` | `main` + `develop` | 短期 | 仅生产紧急修复，合并后打补丁 tag 并删除 |

## 2. 上线路径

```
feat/* ──PR──> develop ──切出──> release/vX.Y.Z ──PR──> main ──> tag vX.Y.Z ──> 生产
                  ▲                    │                   ▲
                  │                    └── 修复回灌 ────────┘
                  └──── hotfix/* ──PR──> main ──回灌──> develop
```

对应流水线阶段（Build → Test → Staging → Approve → Production）：

| 阶段 | 触发 | 执行内容 | 门禁 |
|---|---|---|---|
| Build / Test | PR 到 `develop`/`release/**`/`main`（CI 只在 PR 跑，合并后的 push 不重复跑） | 后端 JUnit、前端 `vue-tsc + vite build`、两个镜像构建、接口冒烟 23 条断言 | CI 全绿 + 分支来源守卫 |
| Staging | `release/*` → `main` 的 PR 中 `api-smoke` job（需要时可在 release 分支 `workflow_dispatch` 手动补跑） | 起完整容器栈、`tests/smoke.sh` 全量回归 | `staging` environment + CI 全绿 |
| Approve | `release/*` → `main` 的 PR | 人工评审 | 单人维护：`required_approving_review_count=0`（PR + 4 个 CI checks 仍强制）；`production` environment 审批 |
| Production | 合并到 `main`（或 `workflow_dispatch` 在 main 手动触发） | 打 `vX.Y.Z` tag、构建推送 `ghcr.io` 镜像、输出部署指令 | `production` environment 审批通过后执行；失败按上一 tag 回滚 |

## 3. 标准流程

**功能开发**

```bash
git switch develop && git pull
git switch -c feat/device-group
# 开发 + 提交
git push -u origin feat/device-group
# GitHub 开 PR → develop，等 CI 全绿后 squash merge，删除分支
```

**发版**

```bash
# 1) 从 develop 切上线候选
git switch develop && git pull
git switch -c release/v1.1.0
git push -u origin release/v1.1.0
# 2) release 分支 push 自动跑预发验证；此阶段只允许 fix/*
# 3) GitHub 开 PR: release/v1.1.0 → main，填发版说明，等审批
# 4) 合并后 main 触发 publish：打 tag v1.1.0 + 推送镜像
# 5) 把 main 回灌 develop（避免修复丢失）
git switch develop && git merge --no-ff main && git push
git branch -d release/v1.1.0 && git push origin --delete release/v1.1.0
```

**生产热修**

```bash
git switch main && git pull
git switch -c hotfix/v1.1.1
# 修复 + 提交 + push
# PR: hotfix/v1.1.1 → main（同样审批）→ 打 tag v1.1.1
# 再 PR / merge 回 develop
```

**回滚**：`main` 不允许 `reset`。用 `git revert` 生成回退提交重新走门禁，或把生产镜像指回上一个 `v*` tag 并重新部署。

## 4. 自动化门禁

| 工作流 | 触发 | 作用 |
|---|---|---|
| `.github/workflows/ci.yml` | PR 到 `develop`/`release/**`/`main`；`workflow_dispatch` | 3 个 job 的质量门禁（镜像构建与接口冒烟合并在 api-smoke 内）；**不监听 push**，避免同一 commit 重复跑 |
| `.github/workflows/branch-guard.yml` | PR 到受保护分支 | 校验来源分支合规：`main` 只收 `release/*`/`hotfix/*`；`develop` 只收 `feat/*`/`fix/*`/`hotfix/*`/`release/*` |
| `.github/workflows/release.yml` | push 到 `main`（忽略 `.github/**`、`*.md`、`docs/**`）；`workflow_dispatch` | `main` 经 `production` environment 审批后打 tag 并推送镜像；预发验证可由 release 分支手动 dispatch 触发 |

## 5. 当前门禁形态：public + 硬门禁（已启用）

仓库已设为 **public**，GitHub 侧已配置硬门禁：

- **`main` 分支保护**：Require PR（单人维护，`required_approving_review_count=0`、dismiss stale reviews、要求会话解决）、Require status checks（`后端单元测试`、`前端类型检查与构建`、`镜像构建与接口自动化测试`、`分支来源守卫`，即工作流的 job `name`）、Require branches up to date、`enforce_admins=true`、禁止 force push / deletion
- **`develop` 分支保护**：Require PR、同样的 4 个 required status checks、strict、禁止 force push / deletion
- **`staging` environment**：部署分支策略仅允许 `release/*`（当前无自动 job 使用，保留给手动预发验证）
- **`production` environment**：Required reviewers（1 名，账号 `bengbengbe`）+ 仅受保护分支可部署（`protected_branches=true`）+ `can_admins_bypass=false`（管理员也不能绕过审批）
- 默认分支仍为 `main`；`release/**` 无独立分支保护规则，靠 `branch-guard.yml` 校验来源分支

`branch-guard.yml` 现在是 required status check 之一，违规来源分支会**直接阻断合并**，不再只是评审依据。

> **前提**：GitHub Actions 能正常运行。账号曾因 Billing & plans / spending limit 限制导致 job 未启动、check 不产生，把仓库设为 public 后已解除。若再次出现该状态，门禁会表现为"检查一直 pending"，此时以本地验证为准：`mvn -f backend/pom.xml test`、`npm ci && npm run build`、`docker compose up -d --build`、`bash tests/smoke.sh`。

配置入口（备查）：Settings → Branches → Branch protection rules；Settings → Environments；Settings → Actions → General（Workflow permissions 需 Read/Write，打 tag 用 `contents: write`、推 ghcr 用 `packages: write`）。

## 6. 初始化（已完成：远端已有 main / develop / feat 分支）

```bash
cd /home/ch/Desktop/L1108/PretechEM
git switch main && git pull
git switch -c develop
git push -u origin develop
```

之后所有功能分支都从 `develop` 切出，不再直接向 `main` 提交。
