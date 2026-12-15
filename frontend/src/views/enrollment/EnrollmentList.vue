<script setup lang="ts">
import { ref, reactive } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { createBatch, type BatchTokenVO } from '@/api/enrollment'
import { formatTime } from '@/utils/datetime'
import { isAdmin } from '@/utils/permission'

const { t } = useI18n()
const dialogVisible = ref(false)
const loading = ref(false)
const form = reactive({ tenantId: undefined as number | undefined, model: '', batchSize: 100, ttlHours: undefined as number | undefined })
const result = ref<BatchTokenVO | null>(null)

async function create() {
  if (!form.model || form.batchSize < 1) {
    ElMessage.warning(t('enrollment.model') + ' / ' + t('enrollment.batchSize'))
    return
  }
  loading.value = true
  try {
    result.value = await createBatch({
      tenantId: form.tenantId,
      model: form.model,
      batchSize: form.batchSize,
      ttlHours: form.ttlHours,
    })
    ElMessage.success(t('common.success'))
  } finally {
    loading.value = false
  }
}

function openDialog() {
  result.value = null
  dialogVisible.value = true
}
</script>

<template>
  <el-card>
    <template #header>
      <div class="enroll-header">
        <span>{{ t('enrollment.title') }}</span>
        <el-button v-if="isAdmin()" type="primary" @click="openDialog">{{ t('enrollment.create') }}</el-button>
      </div>
    </template>

    <el-alert type="info" :closable="false">
      批次凭证按「客户 + 型号」生成，同批设备共用一张 QR。最大激活数 = 设备数量 × 1.05（留返修余量）。
    </el-alert>

    <el-dialog v-model="dialogVisible" :title="t('enrollment.create')" width="560px">
      <template v-if="!result">
        <el-form label-position="top">
          <el-form-item v-if="isAdmin()" label="Tenant ID">
            <el-input v-model.number="form.tenantId" type="number" placeholder="客户租户 ID" />
          </el-form-item>
          <el-form-item :label="t('enrollment.model')">
            <el-input v-model="form.model" placeholder="如 EMM-PDA-01" />
          </el-form-item>
          <el-form-item :label="t('enrollment.batchSize')">
            <el-input-number v-model="form.batchSize" :min="1" :max="100000" />
          </el-form-item>
          <el-form-item label="TTL (hours)">
            <el-input-number v-model="form.ttlHours" :min="1" :max="8760" placeholder="默认 720" />
          </el-form-item>
        </el-form>
      </template>

      <template v-else>
        <el-alert type="warning" :closable="false" style="margin-bottom:16px"
          :title="t('enrollment.token') + ' — 仅显示一次，请立即复制并写入 QR'" />
        <el-descriptions :column="1" border>
          <el-descriptions-item :label="t('enrollment.token')">
            <code class="token-value">{{ result.enrollmentToken }}</code>
          </el-descriptions-item>
          <el-descriptions-item label="Batch Code">{{ result.batchCode }}</el-descriptions-item>
          <el-descriptions-item :label="t('enrollment.maxActivations')">{{ result.maxActivations }}</el-descriptions-item>
          <el-descriptions-item :label="t('enrollment.expiresAt')">{{ formatTime(result.expiresAt) }}</el-descriptions-item>
        </el-descriptions>
      </template>

      <template #footer>
        <template v-if="!result">
          <el-button @click="dialogVisible = false">{{ t('common.cancel') }}</el-button>
          <el-button type="primary" :loading="loading" @click="create">{{ t('common.confirm') }}</el-button>
        </template>
        <el-button v-else type="primary" @click="dialogVisible = false">{{ t('common.close') }}</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<style scoped>
.enroll-header { display: flex; justify-content: space-between; align-items: center; }
.token-value { font-family: var(--font-mono); font-size: 13px; word-break: break-all; user-select: all; }
</style>
