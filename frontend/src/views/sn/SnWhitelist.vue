<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import { pageSns, importSns, resetSn, type SnItem } from '@/api/sn'
import { formatTime } from '@/utils/datetime'
import { isAdmin } from '@/utils/permission'

const { t } = useI18n()
const loading = ref(false)
const list = ref<SnItem[]>([])
const total = ref(0)
const query = reactive({ page: 1, size: 20, status: '', tenantId: undefined as number | undefined })

const importVisible = ref(false)
const importText = ref('')
const importTenantId = ref<number | undefined>(undefined)
const importing = ref(false)

async function load() {
  loading.value = true
  try {
    const res = await pageSns({
      page: query.page, size: query.size,
      status: query.status || undefined,
      tenantId: query.tenantId,
    })
    list.value = res.list || []
    total.value = res.total || 0
  } finally {
    loading.value = false
  }
}

function search() { query.page = 1; load() }

async function doImport() {
  // 每行一个 SN，或 "SN,型号" 格式
  const items = importText.value.split('\n')
    .map(line => line.trim())
    .filter(line => line.length > 0)
    .map(line => {
      const [sn, model] = line.split(/[,\t]/).map(x => x?.trim())
      return { sn, model: model || undefined }
    })
  if (items.length === 0) { ElMessage.warning('请输入 SN'); return }
  importing.value = true
  try {
    const res = await importSns({
      tenantId: importTenantId.value,
      items,
    })
    ElMessage.success(t('sn.importResult', { a: res.imported, b: res.revived, c: res.skipped }))
    if (res.conflicts.length) ElMessage.warning('冲突: ' + res.conflicts.join(', '))
    importVisible.value = false
    importText.value = ''
    load()
  } finally {
    importing.value = false
  }
}

async function doReset(row: SnItem) {
  await ElMessageBox.confirm(`${t('sn.reset')} ${row.sn}?`, t('common.confirm'))
  await resetSn(row.sn, row.tenantId)
  ElMessage.success(t('common.success'))
  load()
}

onMounted(load)
</script>

<template>
  <el-card>
    <template #header>
      <div class="sn-header">
        <span>{{ t('sn.title') }}</span>
        <el-button v-if="isAdmin()" type="primary" @click="importVisible = true">{{ t('sn.import') }}</el-button>
      </div>
    </template>

    <el-form :inline="true" class="filter-bar">
      <el-form-item :label="t('sn.status')">
        <el-select v-model="query.status" clearable style="width:140px">
          <el-option label="PENDING" value="PENDING" />
          <el-option label="ACTIVATED" value="ACTIVATED" />
        </el-select>
      </el-form-item>
      <el-form-item v-if="isAdmin()" label="Tenant ID">
        <el-input v-model.number="query.tenantId" type="number" clearable style="width:120px" />
      </el-form-item>
      <el-form-item><el-button type="primary" @click="search">{{ t('common.search') }}</el-button></el-form-item>
    </el-form>

    <el-table :data="list" v-loading="loading" stripe style="width:100%">
      <el-table-column prop="sn" :label="'SN'" min-width="180">
        <template #default="{ row }"><span class="cell-key cell-mono">{{ row.sn }}</span></template>
      </el-table-column>
      <el-table-column prop="model" :label="t('device.model')" width="140" />
      <el-table-column prop="status" :label="t('sn.status')" width="120">
        <template #default="{ row }">
          <el-tag :type="row.status === 'ACTIVATED' ? 'success' : 'warning'">{{ row.status }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="deviceId" label="Device ID" width="100" />
      <el-table-column prop="activatedAt" :label="'Activated At'" width="170">
        <template #default="{ row }"><span class="cell-dim">{{ formatTime(row.activatedAt) }}</span></template>
      </el-table-column>
      <el-table-column :label="'Actions'" width="90" fixed="right" v-if="isAdmin()">
        <template #default="{ row }">
          <el-button link type="primary" :disabled="row.status !== 'ACTIVATED'"
            @click="doReset(row)">{{ t('sn.reset') }}</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pagination">
      <el-pagination v-model:current-page="query.page" :page-size="query.size" :total="total"
        layout="total, prev, pager, next" background @current-change="load" />
    </div>

    <el-dialog v-model="importVisible" :title="t('sn.import')" width="520px">
      <el-alert type="info" :closable="false" style="margin-bottom:12px"
        title="每行一个 SN，支持 'SN,型号' 格式" />
      <el-form label-position="top">
        <el-form-item v-if="isAdmin()" label="Tenant ID">
          <el-input v-model.number="importTenantId" type="number" placeholder="留空使用当前租户" />
        </el-form-item>
        <el-form-item :label="'SN List'">
          <el-input v-model="importText" type="textarea" :rows="10" placeholder="PDA2026120001,EMM-PDA-01" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="importVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" :loading="importing" @click="doImport">{{ t('sn.import') }}</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<style scoped>
.sn-header { display: flex; justify-content: space-between; align-items: center; }
.filter-bar { margin-bottom: 4px; }
.pagination { display: flex; justify-content: flex-end; margin-top: 16px; }
</style>
