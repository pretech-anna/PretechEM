<script setup lang="ts">
import { ref, computed } from 'vue'
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { User, Lock, ArrowDown, Sunny, Moon } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { SUPPORTED_LOCALES, i18n, isLocaleCode } from '@/locales'
import { themeMode, setThemeMode } from '@/utils/theme'

const router = useRouter()
const store = useUserStore()
const { t } = useI18n()

const form = ref({ username: '', password: '' })
const loading = ref(false)
const currentLocale = computed(() => i18n.global.locale.value)
const currentLocaleLabel = computed(() =>
  SUPPORTED_LOCALES.find((l) => l.code === currentLocale.value)?.label || currentLocale.value)

function onLocaleChange(code: string) { if (isLocaleCode(code)) i18n.global.locale.value = code }

async function onSubmit() {
  if (!form.value.username || !form.value.password) {
    ElMessage.warning(t('common.username') + ' / ' + t('common.password'))
    return
  }
  loading.value = true
  try {
    await store.login(form.value.username, form.value.password)
    ElMessage.success(t('common.success'))
    router.push('/dashboard')
  } catch {
    // request 拦截器已提示
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="login-container">
    <div class="login-topbar">
      <el-dropdown @command="onLocaleChange">
        <span class="topbar-item">{{ currentLocaleLabel }} <el-icon><ArrowDown /></el-icon></span>
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item v-for="l in SUPPORTED_LOCALES" :key="l.code" :command="l.code"
              :disabled="l.code === currentLocale">{{ l.label }}</el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
      <span class="topbar-item" @click="setThemeMode(themeMode === 'dark' ? 'light' : 'dark')">
        <el-icon><component :is="themeMode === 'dark' ? Sunny : Moon" /></el-icon>
      </span>
    </div>

    <el-card class="login-card" shadow="always">
      <template #header>
        <div class="login-header">
          <h2>{{ t('common.appName') }}</h2>
          <p>Enterprise Device Management</p>
        </div>
      </template>
      <el-form :model="form" label-position="top" @submit.prevent="onSubmit">
        <el-form-item :label="t('common.username')">
          <el-input v-model="form.username" :prefix-icon="User" clearable @keyup.enter="onSubmit" />
        </el-form-item>
        <el-form-item :label="t('common.password')">
          <el-input v-model="form.password" type="password" :prefix-icon="Lock"
            show-password @keyup.enter="onSubmit" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" style="width:100%" :loading="loading" @click="onSubmit">
            {{ t('common.login') }}
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<style scoped>
.login-container {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--app-ambient);
  position: relative;
}
.login-topbar { position: absolute; top: 20px; right: 24px; display: flex; gap: 16px; }
.topbar-item { display: inline-flex; align-items: center; gap: 4px; cursor: pointer; color: var(--ink-500); font-size: 13px; }
.login-card { width: 400px; max-width: calc(100vw - 40px); box-shadow: var(--sh-card) !important; }
.login-header { text-align: center; }
.login-header h2 { margin: 0; font-family: var(--font-display); font-size: 24px; color: var(--ink-900); }
.login-header p { margin: 4px 0 0; font-size: 12px; color: var(--ink-400); }
</style>
