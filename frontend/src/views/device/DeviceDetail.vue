<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { getDevice, type DeviceVO } from '@/api/device'
import { formatTime } from '@/utils/datetime'

const route = useRoute()
const router = useRouter()
const { t } = useI18n()
const device = ref<DeviceVO | null>(null)
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    device.value = await getDevice(Number(route.params.id))
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <div v-loading="loading">
    <el-card>
      <template #header>
        <div class="detail-header">
          <span>{{ t('device.detail') }} — {{ device?.serialNumber || '—' }}</span>
          <el-button @click="router.back()">{{ t('common.close') }}</el-button>
        </div>
      </template>

      <el-descriptions :column="2" border v-if="device">
        <el-descriptions-item :label="t('device.serial')"><span class="cell-mono">{{ device.serialNumber }}</span></el-descriptions-item>
        <el-descriptions-item :label="t('device.tenant')">{{ device.tenantName || device.tenantId }}</el-descriptions-item>
        <el-descriptions-item :label="t('device.model')">{{ device.model || '—' }}</el-descriptions-item>
        <el-descriptions-item :label="t('device.brand')">{{ device.brand || '—' }}</el-descriptions-item>
        <el-descriptions-item :label="t('device.osVersion')">{{ device.osVersion || '—' }} (SDK {{ device.sdkInt || '—' }})</el-descriptions-item>
        <el-descriptions-item label="Security Patch">{{ device.securityPatch || '—' }}</el-descriptions-item>
        <el-descriptions-item :label="t('device.status')">
          <el-tag :type="device.status === 'ACTIVE' ? 'success' : 'warning'">{{ device.status }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item :label="t('device.deviceOwner')">{{ device.deviceOwner ? 'Yes' : 'No' }}</el-descriptions-item>
        <el-descriptions-item :label="'Owner Package'">{{ device.ownerPackage || '—' }}</el-descriptions-item>
        <el-descriptions-item :label="'Owner Class'">{{ device.ownerClass || '—' }}</el-descriptions-item>
        <el-descriptions-item :label="t('device.lastHeartbeat')">{{ formatTime(device.lastHeartbeatAt) }}</el-descriptions-item>
        <el-descriptions-item :label="'Created At'">{{ formatTime(device.createdAt) }}</el-descriptions-item>
      </el-descriptions>
    </el-card>
  </div>
</template>

<style scoped>
.detail-header { display: flex; justify-content: space-between; align-items: center; }
</style>
