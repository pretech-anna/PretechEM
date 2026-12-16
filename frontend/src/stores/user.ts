import { defineStore } from 'pinia'
import { ref } from 'vue'
import { login as apiLogin } from '@/api/auth'
import { getToken, getUserInfo, setToken, setUserInfo, removeToken, removeUserInfo, type CurrentUser } from '@/utils/auth'

export const useUserStore = defineStore('user', () => {
  const token = ref<string | null>(getToken())
  const user = ref<CurrentUser | null>(getUserInfo())

  async function login(username: string, password: string) {
    const t = await apiLogin(username, password)
    token.value = t
    setToken(t)
    // JWT 解析出基本信息（无需额外接口）；role/tenantId 从 payload 取
    try {
      const payload = JSON.parse(atob(t.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')))
      const u: CurrentUser = {
        id: Number(payload.uid || 0),
        tenantId: Number(payload.tid || 0),
        username: payload.usr || username,
        role: payload.rol || 'CUSTOMER',
        firstLogin: Number(payload.flg || 0),
      }
      user.value = u
      setUserInfo(u)
    } catch {
      // token 解析失败不影响登录，菜单按最小权限显示
    }
  }

  function logout() {
    token.value = null
    user.value = null
    removeToken()
    removeUserInfo()
  }

  return { token, user, login, logout }
})
