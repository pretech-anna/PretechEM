import type { Directive } from 'vue'
import { getUserInfo } from './auth'

/** 菜单/按钮级角色可见性（与后端 @PreAuthorize 口径一致） */
export const permission: Directive<HTMLElement, string[]> = {
  mounted(el, binding) {
    const roles = binding.value
    if (!roles || roles.length === 0) return
    const user = getUserInfo()
    if (!user || !roles.includes(user.role)) {
      el.style.display = 'none'
    }
  },
}

export function hasRole(role: string): boolean {
  const user = getUserInfo()
  return !!user && user.role === role
}

export function isAdmin(): boolean {
  const user = getUserInfo()
  return !!user && (user.role === 'SUPER_ADMIN' || user.role === 'ADMIN')
}
