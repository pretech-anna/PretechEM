<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { changePassword } from '@/api/auth'
import { useUserStore } from '@/stores/user'

const { t } = useI18n()
const router = useRouter()
const store = useUserStore()
const loading = ref(false)
const form = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })

async function submit() {
  if (form.newPassword !== form.confirmPassword) {
    ElMessage.warning(t('common.passwordMismatch'))
    return
  }
  loading.value = true
  try {
    await changePassword(form.oldPassword, form.newPassword)
    ElMessage.success(t('common.passwordChanged'))
    store.logout()
    router.push('/login')
  } catch {
    // request 拦截器已提示
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="pwd-container">
    <el-card class="pwd-card" shadow="always">
      <template #header>
        <div class="pwd-header">
          <h2>{{ t('common.changePassword') }}</h2>
          <p>{{ t('common.passwordPolicyHint') }}</p>
        </div>
      </template>
      <el-form :model="form" label-position="top" @submit.prevent="submit">
        <el-form-item :label="t('common.oldPassword')">
          <el-input v-model="form.oldPassword" type="password" show-password @keyup.enter="submit" />
        </el-form-item>
        <el-form-item :label="t('common.newPassword')">
          <el-input v-model="form.newPassword" type="password" show-password @keyup.enter="submit" />
        </el-form-item>
        <el-form-item :label="t('common.confirmPassword')">
          <el-input v-model="form.confirmPassword" type="password" show-password @keyup.enter="submit" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" style="width:100%" :loading="loading" @click="submit">
            {{ t('common.confirm') }}
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<style scoped>
.pwd-container {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--app-ambient);
}
.pwd-card { width: 400px; max-width: calc(100vw - 40px); box-shadow: var(--sh-card) !important; }
.pwd-header { text-align: center; }
.pwd-header h2 { margin: 0; font-family: var(--font-display); font-size: 22px; color: var(--ink-900); }
.pwd-header p { margin: 6px 0 0; font-size: 12px; color: var(--ink-400); }
</style>
