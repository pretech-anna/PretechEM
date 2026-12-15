<script setup lang="ts">
import { useI18n } from 'vue-i18n'
import { useRouter } from 'vue-router'
import { Monitor, Ticket, Key } from '@element-plus/icons-vue'

const { t } = useI18n()
const router = useRouter()

const cards = [
  { title: t('menu.devices'), desc: '查看设备台账、状态与详情', icon: Monitor, cls: 'ic-indigo', to: '/devices' },
  { title: t('menu.snWhitelist'), desc: '导入 SN 白名单、重置激活状态', icon: Ticket, cls: 'ic-cyan', to: '/sn-whitelist' },
  { title: t('menu.enrollments'), desc: '按客户与型号生成批次注册凭证', icon: Key, cls: 'ic-amber', to: '/enrollments' },
]
</script>

<template>
  <div>
    <el-card>
      <template #header><span>{{ t('common.dashboard') }}</span></template>
      <el-alert type="info" :closable="false" style="margin-bottom:20px"
        title="PretechEM 设备管理平台 · M1/M2+ 功能已就绪，统计看板将在后续版本提供" />
      <div class="card-grid">
        <div v-for="c in cards" :key="c.to" class="nav-card" :class="c.cls" @click="router.push(c.to)">
          <div class="nav-icon"><el-icon><component :is="c.icon" /></el-icon></div>
          <div class="nav-title">{{ c.title }}</div>
          <div class="nav-desc">{{ c.desc }}</div>
        </div>
      </div>
    </el-card>
  </div>
</template>

<style scoped>
.card-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(220px, 1fr)); gap: 16px; }
.nav-card {
  padding: 20px; border: 1px solid var(--border); border-radius: var(--r-lg);
  background: var(--surface); cursor: pointer; transition: transform .2s var(--ease), box-shadow .2s var(--ease);
}
.nav-card:hover { transform: translateY(-3px); box-shadow: var(--sh-2); }
.nav-icon {
  width: 40px; height: 40px; border-radius: 12px; display: grid; place-items: center;
  background: var(--cb-blue); color: var(--c-blue); font-size: 20px; margin-bottom: 12px;
}
.ic-indigo .nav-icon { background: var(--cb-indigo); color: var(--c-indigo); }
.ic-cyan .nav-icon { background: var(--cb-cyan); color: var(--c-cyan); }
.ic-amber .nav-icon { background: var(--cb-amber); color: var(--c-amber); }
.nav-title { font-weight: 700; color: var(--ink-900); font-size: 15px; }
.nav-desc { font-size: 12px; color: var(--ink-400); margin-top: 6px; }
</style>
