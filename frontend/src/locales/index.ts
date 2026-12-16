import { createI18n } from 'vue-i18n'
import common from './modules/common'
import menu from './modules/menu'
import device from './modules/device'
import sn from './modules/sn'
import enrollment from './modules/enrollment'

const messages = {
  'zh-CN': { common, menu, device, sn, enrollment },
  en: {
    common: {
      appName: 'PretechEM',
      login: 'Sign in',
      logout: 'Sign out',
      username: 'Username',
      password: 'Password',
      oldPassword: 'Current password',
      newPassword: 'New password',
      confirmPassword: 'Confirm new password',
      changePassword: 'Change password',
      passwordChanged: 'Password changed, please sign in again',
      passwordMismatch: 'New passwords do not match',
      passwordPolicyHint: 'At least 8 chars with upper, lower and digit',
      search: 'Search',
      reset: 'Reset',
      cancel: 'Cancel',
      confirm: 'Confirm',
      save: 'Save',
      close: 'Close',
      generateQr: 'Generate QR',
      total: 'Total',
      theme: 'Theme',
      themeAuto: 'Auto',
      themeLight: 'Light',
      themeDark: 'Dark',
      language: 'Language',
      dashboard: 'Dashboard',
      noData: 'No data',
      success: 'Success',
      failed: 'Failed',
    },
    menu: {
      dashboard: 'Dashboard',
      devices: 'Devices',
      snWhitelist: 'SN Whitelist',
      enrollments: 'Enrollment Tokens',
    },
    device: {
      title: 'Devices',
      detail: 'Device Detail',
      serial: 'Serial Number',
      model: 'Model',
      brand: 'Brand',
      osVersion: 'OS Version',
      status: 'Status',
      tenant: 'Customer',
      deviceOwner: 'Device Owner',
      lastHeartbeat: 'Last Heartbeat',
      keyword: 'Keyword',
    },
    sn: {
      title: 'SN Whitelist',
      import: 'Import SN',
      reset: 'Reset',
      status: 'Status',
      importResult: 'Imported {a}, revived {b}, skipped {c}',
    },
    enrollment: {
      title: 'Enrollment Tokens',
      create: 'Create Batch Token',
      model: 'Model',
      batchSize: 'Batch Size',
      token: 'Token (shown once)',
      maxActivations: 'Max Activations',
      expiresAt: 'Expires At',
      provisioning: 'Provisioning JSON (auto-filled, editable)',
      qrHint: 'Replace the <...> placeholders before generating the QR code',
      generateQr: 'Generate QR',
    },
  },
}

export const i18n = createI18n({
  legacy: false,
  locale: 'zh-CN',
  fallbackLocale: 'zh-CN',
  messages,
})

export function setupI18n(app: any) {
  app.use(i18n)
}

export type LocaleCode = 'zh-CN' | 'en'

export const SUPPORTED_LOCALES: { code: LocaleCode; label: string }[] = [
  { code: 'zh-CN', label: '简体中文' },
  { code: 'en', label: 'English' },
]

export function isLocaleCode(code: string): code is LocaleCode {
  return SUPPORTED_LOCALES.some((l) => l.code === code)
}
