#!/usr/bin/env bash
# 接口级自动化验收：对应 docs/EMM_PRODUCT_DEV_SPEC.md §11 与 M1 手工测试清单。
# 前置：deploy 容器栈已启动，且已写入 SMOKE_USER / SMOKE_PASS 管理员账号。
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
BASE="${BASE:-http://127.0.0.1:8090/api/emm/v1}"
USER_NAME="${SMOKE_USER:-Pretech}"
PASS="${SMOKE_PASS:-Pretech@016}"
# 数据库密码只取 deploy/.env 的密码行（不 source 整个文件：JAVA_OPTS 含空格）
DB_PASS=""
if [ -f "$ROOT/deploy/.env" ]; then
  DB_PASS="$(sed -n 's/^MYSQL_ROOT_PASSWORD=//p' "$ROOT/deploy/.env" | head -1)"
fi
PASS_COUNT=0
FAIL_COUNT=0
HTTP=""
BODY=""

pass() { printf 'PASS  %s\n' "$1"; PASS_COUNT=$((PASS_COUNT + 1)); }
fail() { printf 'FAIL  %s\n' "$1"; FAIL_COUNT=$((FAIL_COUNT + 1)); }
jcode() { python3 -c "import json,sys;print(json.load(sys.stdin).get('code'))" 2>/dev/null || echo PARSE_ERROR; }
jval() { python3 -c "
import json,sys
v=json.load(sys.stdin)
for k in sys.argv[1].split('.'):
    v=v[int(k)] if k.isdigit() else v[k]
print(v)
" "$1" 2>/dev/null || echo PARSE_ERROR; }
req() { curl -sS -w '\n%{http_code}' "$@"; }
split() { local r="$1"; HTTP="${r##*$'\n'}"; BODY="${r%$'\n'*}"; }
check_code() {
  local name="$1" expected="$2" body="$3" actual
  actual=$(printf '%s' "$body" | jcode)
  if [ "$actual" = "$expected" ]; then pass "$name (code=$actual)"; else fail "$name: expected=$expected actual=$actual body=$body"; fi
}
auth_get() { req -H "Authorization: Bearer $TOKEN" "$@"; }
auth_post() { req -X POST -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' "$@"; }
anon_post() { req -X POST -H 'Content-Type: application/json' "$@"; }

echo "=== 等待登录可用 (BASE=$BASE) ==="
TOKEN=""
for i in $(seq 1 30); do
  split "$(anon_post -d "{\"username\":\"$USER_NAME\",\"password\":\"$PASS\"}" "$BASE/auth/login")"
  C=$(printf '%s' "$BODY" | jcode)
  if [ "$C" = "0" ]; then
    TOKEN=$(printf '%s' "$BODY" | jval "data")
    echo "登录就绪（第 $i 次）"
    break
  fi
  # 40101 是凭据/账号锁定问题，重试不会自愈；PARSE_ERROR 才是服务尚未就绪
  [ "$C" = "40101" ] && break
  sleep 2
done
if [ -z "$TOKEN" ]; then fail "登录一直不可用: $BODY"; echo "RESULT FAIL ($PASS_COUNT pass / $FAIL_COUNT fail)"; exit 1; fi
pass "管理员登录 (code=0)"

echo "=== 认证与鉴权 ==="
split "$(req http://127.0.0.1:8090/nginx-health)"
[ "$(printf '%s' "$BODY" | tr -d '\r\n ')" = "OK" ] && pass "nginx-health" || fail "nginx-health: $BODY"
split "$(req "$BASE/admin/devices")"
[ "$HTTP" = "401" ] && pass "未认证访问 HTTP 401" || fail "未认证访问期望 401，实际 $HTTP"
split "$(req -H 'Authorization: Bearer fake.jwt.token' "$BASE/admin/devices")"
[ "$HTTP" = "401" ] && [ "$(printf '%s' "$BODY" | jcode)" = "40101" ] \
  && pass "伪造 JWT → 401 + 40101" || fail "伪造 JWT: HTTP=$HTTP BODY=$BODY"
split "$(auth_post -d "{\"oldPassword\":\"$PASS\",\"newPassword\":\"123456\"}" "$BASE/auth/password")"
check_code "弱口令改密 → 40001" 40001 "$BODY"

echo "=== 权限矩阵（未创建 CUSTOMER 账号时跳过） ==="
CUST=$(cd "$ROOT/deploy" && printf '%s\n' "SELECT COUNT(*) FROM t_user WHERE role_code='CUSTOMER' AND status='ACTIVE';" \
  | docker compose exec -T mysql mysql -N -uroot -p"$DB_PASS" pretechem 2>/dev/null | tail -1 || echo 0)
if [ "$CUST" -gt 0 ]; then
  CTOKEN=""
  split "$(anon_post -d '{"username":"customer1","password":"Customer@016"}' "$BASE/auth/login")"
  [ "$(printf '%s' "$BODY" | jcode)" = "0" ] && CTOKEN=$(printf '%s' "$BODY" | jval "data")
  if [ -n "$CTOKEN" ]; then
    split "$(req -X POST -H "Authorization: Bearer $CTOKEN" -H 'Content-Type: application/json' -d '{"items":[{"sn":"X1"}]}' "$BASE/admin/sn-whitelist/import")"
    [ "$HTTP" = "401" ] && [ "$(printf '%s' "$BODY" | jcode)" = "40301" ] \
      && pass "CUSTOMER sn:import → 401 + 40301" || fail "CUSTOMER sn:import: HTTP=$HTTP BODY=$BODY"
    split "$(req -H "Authorization: Bearer $CTOKEN" "$BASE/admin/devices?page=1&size=5")"
    check_code "CUSTOMER device:list → 0" 0 "$BODY"
  else
    fail "CUSTOMER 账号存在但登录失败"
  fi
else
  echo "SKIP  权限矩阵（无 CUSTOMER 账号）"
fi

echo "=== 管理端与注册凭证 ==="
split "$(auth_get "$BASE/admin/devices?page=1&size=20")"
check_code "设备列表" 0 "$BODY"
split "$(auth_get "$BASE/admin/devices/999999")"
check_code "不存在的设备详情 → 40401" 40401 "$BODY"
split "$(auth_post -d '{"items":[{"sn":"CI-SN-001","model":"L1108"}]}' "$BASE/admin/sn-whitelist/import")"
check_code "SN 导入" 0 "$BODY"
split "$(auth_post -d '{"model":"L1108","batchSize":2}' "$BASE/admin/enrollments")"
check_code "创建批次凭证" 0 "$BODY"
ETOKEN=$(printf '%s' "$BODY" | jval "data.enrollmentToken")
PROV=$(printf '%s' "$BODY" | python3 -c "
import json,sys
d=json.load(sys.stdin)['data']
j=json.loads(d['provisioningJson'])
assert j['android.app.extra.PROVISIONING_LEAVE_ALL_SYSTEM_APPS_ENABLED'] is True
assert j['android.app.extra.PROVISIONING_ADMIN_EXTRAS_BUNDLE']['tenantCode']=='PLATFORM'
assert j['android.app.extra.PROVISIONING_ADMIN_EXTRAS_BUNDLE']['enrollmentToken']==d['enrollmentToken']
assert '<外部 APK 下载地址>' in j['android.app.extra.PROVISIONING_DEVICE_ADMIN_PACKAGE_DOWNLOAD_LOCATION']
print('ok')
" 2>/dev/null || echo INVALID)
[ "$PROV" = "ok" ] && pass "provisioningJson 自动字段与占位符" || fail "provisioningJson 校验失败"
MAX=$(printf '%s' "$BODY" | jval "data.maxActivations")
[ "$MAX" = "3" ] && pass "maxActivations=ceil(2×1.05)=3" || fail "maxActivations=$MAX"

echo "=== 注册三层校验 ==="
check_code "错误 tenantCode → 40301" 40301 "$(anon_post -d "{\"enrollmentToken\":\"$ETOKEN\",\"tenantCode\":\"NOSUCH\",\"sn\":\"CI-SN-001\",\"model\":\"L1108\"}" "$BASE/auth/enroll" | sed '$d')"
split "$(anon_post -d '{"enrollmentToken":"bad","tenantCode":"PLATFORM","sn":"CI-SN-001","model":"L1108"}' "$BASE/auth/enroll")"
check_code "错误 token → 40103" 40103 "$BODY"
split "$(anon_post -d "{\"enrollmentToken\":\"$ETOKEN\",\"tenantCode\":\"PLATFORM\",\"sn\":\"CI-SN-001\",\"model\":\"WRONGMODEL\"}" "$BASE/auth/enroll")"
check_code "型号不符 → 40405" 40405 "$BODY"
split "$(anon_post -d "{\"enrollmentToken\":\"$ETOKEN\",\"tenantCode\":\"PLATFORM\",\"sn\":\"NOSN\",\"model\":\"L1108\"}" "$BASE/auth/enroll")"
check_code "SN 未导入 → 40404" 40404 "$BODY"

echo "=== 注册成功、脱敏、心跳、幂等 ==="
split "$(anon_post -d "{\"enrollmentToken\":\"$ETOKEN\",\"tenantCode\":\"PLATFORM\",\"sn\":\"CI-SN-001\",\"model\":\"L1108\"}" "$BASE/auth/enroll")"
check_code "设备注册成功" 0 "$BODY"
DID=$(printf '%s' "$BODY" | jval "data.deviceId")
DT=$(printf '%s' "$BODY" | jval "data.deviceToken")
split "$(auth_get "$BASE/admin/devices?page=1&size=50")"
LIST_BODY="$BODY"
split "$(auth_get "$BASE/admin/devices/$DID")"
DETAIL_BODY="$BODY"
SENSITIVE=$(printf '%s\n%s\n' "$LIST_BODY" "$DETAIL_BODY" | grep -oE 'deviceToken|tokenExpiresAt|lastPolicyVersion|lastCommandId' | sort -u | tr '\n' ' ' || true)
[ -z "$SENSITIVE" ] && pass "VO 脱敏" || fail "VO 泄露字段: $SENSITIVE"
split "$(req -X POST -H "Authorization: Bearer $DT" "$BASE/devices/$DID/heartbeat")"
check_code "心跳不传 body" 0 "$BODY"
split "$(req -X POST -H "Authorization: Bearer $TOKEN" "$BASE/devices/$DID/heartbeat")"
[ "$HTTP" = "401" ] && [ "$(printf '%s' "$BODY" | jcode)" = "40101" ] \
  && pass "管理 JWT 调心跳 → 401 + 40101" || fail "管理 JWT 心跳: HTTP=$HTTP BODY=$BODY"
split "$(anon_post -d "{\"enrollmentToken\":\"$ETOKEN\",\"tenantCode\":\"PLATFORM\",\"sn\":\"CI-SN-001\",\"model\":\"L1108\"}" "$BASE/auth/enroll")"
check_code "同 SN 重复注册 → 40404" 40404 "$BODY"
split "$(req -X POST -H "Authorization: Bearer $TOKEN" "$BASE/admin/sn-whitelist/CI-SN-001/reset")"
check_code "SN reset" 0 "$BODY"

echo "=== 审计落库 ==="
AUDIT=$(cd "$ROOT/deploy" && printf '%s\n' \
  "SELECT COUNT(*) FROM t_register_attempt WHERE result='REJECTED';" \
  "SELECT COUNT(*) FROM t_operation_log WHERE action='LOGIN';" \
  | docker compose exec -T mysql mysql -N -uroot -p"$DB_PASS" pretechem 2>/dev/null || echo -e '0\n0')
REJ=$(printf '%s\n' "$AUDIT" | sed -n '1p')
LOGINS=$(printf '%s\n' "$AUDIT" | sed -n '2p')
[ "${REJ:-0}" -gt 0 ] && pass "被拒注册审计 ($REJ 条)" || fail "无 REJECTED 审计"
[ "${LOGINS:-0}" -gt 0 ] && pass "登录操作审计 ($LOGINS 条)" || fail "无 LOGIN 审计"

echo "=== 汇总 ==="
echo "RESULT $([ "$FAIL_COUNT" -eq 0 ] && echo PASS || echo FAIL) ($PASS_COUNT pass / $FAIL_COUNT fail)"
[ "$FAIL_COUNT" -eq 0 ]
