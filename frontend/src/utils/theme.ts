import { ref } from 'vue'

export type ThemeMode = 'auto' | 'light' | 'dark'
export const THEME_STORAGE_KEY = 'emm_theme'

export const themeMode = ref<ThemeMode>('auto')
export const isDark = ref(false)
export const themeVersion = ref(0)

function prefDark(): boolean {
  return typeof window !== 'undefined' && window.matchMedia
    ? window.matchMedia('(prefers-color-scheme: dark)').matches
    : false
}

function resolveDark(mode: ThemeMode): boolean {
  if (mode === 'light') return false
  if (mode === 'dark') return true
  return prefDark()
}

function apply(): void {
  const dark = resolveDark(themeMode.value)
  isDark.value = dark
  document.documentElement.classList.toggle('dark', dark)
  document.documentElement.style.colorScheme = dark ? 'dark' : 'light'
  themeVersion.value += 1
}

export function setThemeMode(mode: ThemeMode): void {
  themeMode.value = mode
  try {
    localStorage.setItem(THEME_STORAGE_KEY, mode)
  } catch {}
  apply()
}

export function setupTheme(): void {
  try {
    const stored = localStorage.getItem(THEME_STORAGE_KEY) as ThemeMode | null
    if (stored === 'auto' || stored === 'light' || stored === 'dark') {
      themeMode.value = stored
    }
  } catch {}
  apply()
  if (window.matchMedia) {
    window.matchMedia('(prefers-color-scheme: dark)').addEventListener('change', () => {
      if (themeMode.value === 'auto') apply()
    })
  }
}
