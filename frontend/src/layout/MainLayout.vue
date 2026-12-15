<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { ElMessageBox } from 'element-plus'
import {
  Odometer, Monitor, Ticket, Key, Fold, Expand, ArrowDown,
  SwitchButton, User, Sunny, Moon, Refresh,
} from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { themeMode, setThemeMode, type ThemeMode } from '@/utils/theme'
import { SUPPORTED_LOCALES, i18n, isLocaleCode } from '@/locales'
import { isAdmin } from '@/utils/permission'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const { t } = useI18n()

const collapsed = ref(false)
const activeMenu = computed(() => route.path)
const currentLocale = computed(() => i18n.global.locale.value)
const currentLocaleLabel = computed(() =>
  SUPPORTED_LOCALES.find((l) => l.code === currentLocale.value)?.label || currentLocale.value)

function toggleSidebar() { collapsed.value = !collapsed.value }

function onLocaleChange(code: string) { if (isLocaleCode(code)) i18n.global.locale.value = code }
function onThemeChange(v: ThemeMode) { setThemeMode(v) }
function onUserCommand(cmd: string) { if (cmd === 'logout') logout() }

async function logout() {
  await ElMessageBox.confirm(t('common.confirm') + ' ' + t('common.logout') + '?', t('common.confirm'))
  userStore.logout()
  router.push('/login')
}

const menus = computed(() => [
  { index: '/dashboard', icon: Odometer, title: t('menu.dashboard'), cls: 'ic-blue', show: true },
  { index: '/devices', icon: Monitor, title: t('menu.devices'), cls: 'ic-indigo', show: true },
  { index: '/sn-whitelist', icon: Ticket, title: t('menu.snWhitelist'), cls: 'ic-cyan', show: isAdmin() },
  { index: '/enrollments', icon: Key, title: t('menu.enrollments'), cls: 'ic-amber', show: isAdmin() },
])
</script>

<template>
  <el-container class="main-layout">
    <el-aside :width="collapsed ? '64px' : '220px'" class="sidebar">
      <div class="logo">
        <template v-if="!collapsed">
          <div class="logo-text">{{ t('common.appName') }}</div>
          <div class="logo-sub">Device Management</div>
        </template>
        <span v-else class="logo-text">EM</span>
      </div>

      <el-menu
        :default-active="activeMenu"
        :collapse="collapsed"
        :router="true"
        background-color="transparent"
      >
        <el-menu-item v-for="m in menus.filter(x => x.show)" :key="m.index" :index="m.index" :class="m.cls">
          <el-icon><component :is="m.icon" /></el-icon>
          <template #title>{{ m.title }}</template>
        </el-menu-item>
      </el-menu>

      <div class="sidebar-footer">
        <div v-if="!collapsed" class="theme-block">
          <span class="theme-label">{{ t('common.theme') }}</span>
          <el-radio-group :model-value="themeMode" size="small" class="theme-group" @change="onThemeChange">
            <el-radio-button value="auto">{{ t('common.themeAuto') }}</el-radio-button>
            <el-radio-button value="light">{{ t('common.themeLight') }}</el-radio-button>
            <el-radio-button value="dark">{{ t('common.themeDark') }}</el-radio-button>
          </el-radio-group>
        </div>
        <el-tooltip v-else :content="t('common.theme')" placement="right">
          <span class="theme-mini" @click="setThemeMode(themeMode === 'dark' ? 'light' : 'dark')">
            <el-icon><component :is="themeMode === 'dark' ? Sunny : Moon" /></el-icon>
          </span>
        </el-tooltip>
      </div>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div class="header-left">
          <el-icon class="collapse-btn" @click="toggleSidebar">
            <Fold v-if="!collapsed" /><Expand v-else />
          </el-icon>
        </div>
        <div class="header-right">
          <el-dropdown class="lang-switch" @command="onLocaleChange">
            <span class="lang-info">
              <span>{{ currentLocaleLabel }}</span>
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item v-for="item in SUPPORTED_LOCALES" :key="item.code"
                  :command="item.code" :disabled="item.code === currentLocale">
                  {{ item.label }}
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
          <el-dropdown @command="onUserCommand">
            <span class="user-info">
              <el-icon><User /></el-icon>
              <span>{{ userStore.user?.username || '—' }}</span>
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="logout">
                  <el-icon><SwitchButton /></el-icon>{{ t('common.logout') }}
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <el-main class="content">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<style scoped>
.main-layout { height: 100vh; }
.sidebar {
  background: var(--side-grad);
  border-right: 1px solid var(--side-line);
  display: flex;
  flex-direction: column;
  transition: width .28s var(--ease);
  overflow: hidden;
}
.logo {
  height: 64px;
  flex-shrink: 0;
  padding: 14px 18px;
  border-bottom: 1px solid var(--side-line);
}
.logo-text { font-family: var(--font-display); font-size: 18px; font-weight: 700; color: var(--ink-900); }
.logo-sub { font-size: 11px; color: var(--ink-400); margin-top: 2px; }
.sidebar .el-menu { border-right: none; background: transparent; padding: 8px 6px; }
.sidebar .el-menu-item { height: 46px; line-height: 46px; margin-bottom: 6px; border-radius: 10px; font-weight: 600; }
.sidebar-footer { margin-top: auto; padding: 12px; border-top: 1px solid var(--side-line); }
.theme-block { display: flex; flex-direction: column; gap: 6px; }
.theme-label { font-size: 11px; color: var(--ink-400); }
.theme-group :deep(.el-radio-button__inner) { padding: 5px 8px; font-size: 11px; }
.theme-mini { display: inline-flex; align-items: center; justify-content: center; width: 36px; height: 36px; border-radius: 10px; cursor: pointer; color: var(--ink-500); }
.theme-mini:hover { background: var(--side-hover); }
.header {
  height: 64px;
  background: var(--surface);
  border-bottom: 1px solid var(--border);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
}
.collapse-btn { font-size: 20px; cursor: pointer; color: var(--ink-500); }
.header-right { display: flex; align-items: center; gap: 18px; }
.lang-info, .user-info { display: inline-flex; align-items: center; gap: 6px; cursor: pointer; color: var(--ink-700); font-size: 13px; }
.content { background: var(--app-bg); background-image: var(--app-ambient); background-attachment: fixed; padding: 20px; overflow-y: auto; }
</style>
