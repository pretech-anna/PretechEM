<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { pageDevices, type DeviceVO } from '@/api/device'
import { formatTime } from '@/utils/datetime'
import { isAdmin } from '@/utils/permission'

const router = useRouter()
const { t } = useI18n()

const loading = ref(false)
const list = ref<DeviceVO[]>([])
const total = ref(0)
const query = reactive({ page: 1, size: 20, status: '', model: '', keyword: '', tenantId: undefined as number | undefined })

async function load() {
  loading.value = true
  try {
    const res = await pageDevices({
      page: query.page, size: query.size,
      status: query.status || undefined,
      model: query.model || undefined,
      keyword: query.keyword || undefined,
      tenantId: query.tenantId,
    })
    list.value = res.list || []
    total.value = res.total || 0
  } finally {
    loading.value = false
  }
}

function search() { query.page = 1; load() }
function resetQuery() {
  query.status = ''; query.model = ''; query.keyword = ''; query.tenantId = undefined
  search()
}
function detail(id: number) { router.push(`/devices/${id}`) }

onMounted(load)
</script>

<template>
  <div>
    <el-card>
      <template #header><span>{{ t('device.title') }}</span></template>

      <el-form :inline="true" class="filter-bar">
        <el-form-item :label="t('device.keyword')">
          <el-input v-model="query.keyword" clearable :placeholder="t('device.serial')" @keyup.enter="search" />
        </el-form-item>
        <el-form-item :label="t('device.model')">
          <el-input v-model="query.model" clearable style="width:140px" />
        </el-form-item>
        <el-form-item :label="t('device.status')">
          <el-select v-model="query.status" clearable style="width:120px">
            <el-option label="ACTIVE" value="ACTIVE" />
            <el-option label="UNMANAGED" value="UNMANAGED" />
            <el-option label="DEREGISTERED" value="DEREGISTERED" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="isAdmin()" :label="t('device.tenant')">
          <el-input v-model.number="query.tenantId" type="number" clearable style="width:120px" placeholder="Tenant ID" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="search">{{ t('common.search') }}</el-button>
          <el-button @click="resetQuery">{{ t('common.reset') }}</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="list" v-loading="loading" stripe style="width:100%">
        <el-table-column prop="serialNumber" :label="t('device.serial')" min-width="160">
          <template #default="{ row }"><span class="cell-key cell-mono">{{ row.serialNumber }}</span></template>
        </el-table-column>
        <el-table-column prop="model" :label="t('device.model')" min-width="120" />
        <el-table-column prop="brand" :label="t('device.brand')" width="100" />
        <el-table-column prop="osVersion" :label="t('device.osVersion')" width="100" />
        <el-table-column prop="status" :label="t('device.status')" width="110">
          <template #default="{ row }">
            <el-tag :type="row.status === 'ACTIVE' ? 'success' : row.status === 'UNMANAGED' ? 'warning' : 'info'">
              {{ row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column v-if="isAdmin()" prop="tenantName" :label="t('device.tenant')" width="120" />
        <el-table-column prop="deviceOwner" :label="t('device.deviceOwner')" width="100">
          <template #default="{ row }">
            <el-tag :type="row.deviceOwner ? 'primary' : 'info'">{{ row.deviceOwner ? 'Yes' : 'No' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="lastHeartbeatAt" :label="t('device.lastHeartbeat')" width="170">
          <template #default="{ row }"><span class="cell-dim">{{ formatTime(row.lastHeartbeatAt) }}</span></template>
        </el-table-column>
        <el-table-column label="操作" width="80" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="detail(row.id)">{{ t('device.detail') }}</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination">
        <el-pagination
          v-model:current-page="query.page" :page-size="query.size" :total="total"
          layout="total, prev, pager, next" background @current-change="load" />
      </div>
    </el-card>
  </div>
</template>

<style scoped>
.filter-bar { margin-bottom: 4px; }
.pagination { display: flex; justify-content: flex-end; margin-top: 16px; }
</style>
